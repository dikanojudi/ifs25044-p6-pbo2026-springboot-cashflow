package org.delcom.ifs25044springbootcashflow.adapter.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.delcom.ifs25044springbootcashflow.domain.entity.Role;
import org.delcom.ifs25044springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25044springbootcashflow.domain.entity.User;
import org.delcom.ifs25044springbootcashflow.domain.repository.ITransactionRepository;
import org.delcom.ifs25044springbootcashflow.domain.repository.IUserRepository;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Menguji implementasi InMemory dan JDBC (H2) dengan kontrak yang sama. */
class RepositoryTest {

    private static DataSource h2() {
        DataSource ds = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        SchemaInitializer.initialize(ds);
        SchemaInitializer.initialize(ds); // aman dipanggil berulang
        return ds;
    }

    private static void verifyUserContract(IUserRepository repo) {
        User a = repo.add(new User(null, "Budi", "h", "Budi", Role.USER, null));
        repo.add(new User(null, "admin", "h", "Admin", Role.ADMIN, null));
        assertThat(a.getId()).isNotNull();
        assertThat(repo.findAll()).hasSize(2);
        assertThat(repo.findById(a.getId())).isPresent();
        assertThat(repo.findById(999)).isEmpty();
        assertThat(repo.findByUsername("BUDI")).isPresent();
        assertThat(repo.findByUsername("nope")).isEmpty();
        assertThat(repo.findBy(u -> u.getRole() == Role.ADMIN)).hasSize(1);

        a.setFullName("Budi Baru");
        a.setPhotoPath("f.png");
        a.setPasswordHash("h2");
        repo.update(a);
        User reloaded = repo.findById(a.getId()).orElseThrow();
        assertThat(reloaded.getFullName()).isEqualTo("Budi Baru");
        assertThat(reloaded.getPhotoPath()).isEqualTo("f.png");
        assertThat(reloaded.getPasswordHash()).isEqualTo("h2");
        assertThat(reloaded.getRole()).isEqualTo(Role.USER);

        assertThat(repo.deleteById(a.getId())).isTrue();
        assertThat(repo.deleteById(a.getId())).isFalse();
    }

    private static void verifyTransactionContract(ITransactionRepository repo, int userA, int userB) {
        Transaction first = repo.save(userA, "Gaji", 1_000_000, TransactionType.INCOME, "b.png");
        Transaction second = repo.save(userA, "Makan", 25_000, TransactionType.EXPENSE, null);
        repo.save(userB, "Lain", 5, TransactionType.INCOME, null);

        assertThat(first.getId()).isNotNull();
        assertThat(repo.findAll()).hasSize(3);
        assertThat(repo.findByUserId(userA)).extracting(Transaction::getId)
                .containsExactly(second.getId(), first.getId()); // terbaru di atas

        Transaction loaded = repo.findById(first.getId()).orElseThrow();
        assertThat(loaded.getDescription()).isEqualTo("Gaji");
        assertThat(loaded.getAmount()).isEqualTo(1_000_000);
        assertThat(loaded.getType()).isEqualTo(TransactionType.INCOME);
        assertThat(loaded.getProofPath()).isEqualTo("b.png");
        assertThat(loaded.getCreatedAt()).isNotNull();
        assertThat(repo.findById(999)).isEmpty();
        assertThat(repo.findBy(t -> t.getAmount() > 100)).hasSize(2);

        assertThat(repo.deleteById(first.getId())).isTrue();
        assertThat(repo.deleteById(first.getId())).isFalse();
        assertThat(repo.findAll()).hasSize(2);
    }

    @Test
    void inMemoryUserRepository() {
        verifyUserContract(new UserRepository());
    }

    @Test
    void inMemoryTransactionRepository() {
        verifyTransactionContract(new TransactionRepository(), 1, 2);
    }

    @Test
    void jdbcUserRepository() {
        verifyUserContract(new JdbcUserRepository(h2()));
    }

    @Test
    void jdbcTransactionRepository() {
        DataSource ds = h2();
        JdbcUserRepository users = new JdbcUserRepository(ds);
        int a = users.add(new User(null, "a", "h", "A", Role.USER, null)).getId();
        int b = users.add(new User(null, "b", "h", "B", Role.USER, null)).getId();
        verifyTransactionContract(new JdbcTransactionRepository(ds), a, b);
    }
}
