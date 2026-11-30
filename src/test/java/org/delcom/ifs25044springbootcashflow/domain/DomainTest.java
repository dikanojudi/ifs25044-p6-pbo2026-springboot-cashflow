package org.delcom.ifs25044springbootcashflow.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.delcom.ifs25044springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.FinanceSummary;
import org.delcom.ifs25044springbootcashflow.domain.entity.Role;
import org.delcom.ifs25044springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25044springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25044springbootcashflow.domain.entity.User;
import org.delcom.ifs25044springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25044springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25044springbootcashflow.domain.exception.ValidationException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DomainTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 1, 1, 10, 0);

    private static Transaction tx(int id, String desc, long amount, TransactionType type, int minute) {
        return new Transaction(id, 1, desc, amount, type, null, T0.plusMinutes(minute));
    }

    private static List<Integer> ids(SortOption option, List<Transaction> source) {
        List<Transaction> copy = new ArrayList<>(source);
        copy.sort(option.comparator());
        return copy.stream().map(Transaction::getId).toList();
    }

    @Test
    void passwordHasherUsesSha256Hex() {
        assertThat(PasswordHasher.hash("admin"))
                .isEqualTo("8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918");
        assertThat(PasswordHasher.matches("admin", PasswordHasher.hash("admin"))).isTrue();
        assertThat(PasswordHasher.matches("salah", PasswordHasher.hash("admin"))).isFalse();
    }

    @Test
    void exceptionsAreCheckedDomainExceptions() {
        assertThat(new ValidationException("x")).isInstanceOf(DomainException.class).hasMessage("x");
        assertThat(new EntityNotFoundException("Transaksi", 7))
                .isInstanceOf(DomainException.class)
                .hasMessage("Transaksi dengan ID 7 tidak ditemukan");
        assertThat(new DomainException("a", new RuntimeException("b")).getCause()).hasMessage("b");
    }

    @Test
    void transactionTypeParse() throws Exception {
        assertThat(TransactionType.parse("income")).isEqualTo(TransactionType.INCOME);
        assertThat(TransactionType.parse(" Pengeluaran ")).isEqualTo(TransactionType.EXPENSE);
        assertThat(TransactionType.INCOME.label()).isEqualTo("Pemasukan");
        assertThatThrownBy(() -> TransactionType.parse("lain")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TransactionType.parse(null)).isInstanceOf(ValidationException.class);
    }

    @Test
    void transactionAndSignedAmount() {
        Transaction in = new Transaction(null, 1, "Gaji", 100, TransactionType.INCOME, "a.png", T0);
        in.setId(5);
        assertThat(in.getId()).isEqualTo(5);
        assertThat(in.getUserId()).isEqualTo(1);
        assertThat(in.getDescription()).isEqualTo("Gaji");
        assertThat(in.getAmount()).isEqualTo(100);
        assertThat(in.getType()).isEqualTo(TransactionType.INCOME);
        assertThat(in.getProofPath()).isEqualTo("a.png");
        assertThat(in.getCreatedAt()).isEqualTo(T0);
        assertThat(in.signedAmount()).isEqualTo(100);
        assertThat(tx(1, "x", 40, TransactionType.EXPENSE, 0).signedAmount()).isEqualTo(-40);
    }

    @Test
    void userGettersSettersAndRole() {
        User u = new User(null, "budi", "h", "Budi", Role.USER, null);
        u.setId(3);
        u.setPasswordHash("h2");
        u.setFullName("Budi S");
        u.setPhotoPath("p.png");
        assertThat(u.getId()).isEqualTo(3);
        assertThat(u.getUsername()).isEqualTo("budi");
        assertThat(u.getPasswordHash()).isEqualTo("h2");
        assertThat(u.getFullName()).isEqualTo("Budi S");
        assertThat(u.getPhotoPath()).isEqualTo("p.png");
        assertThat(u.getRole()).isEqualTo(Role.USER);
        assertThat(u.isAdmin()).isFalse();
        assertThat(new User(1, "a", "h", "A", Role.ADMIN, null).isAdmin()).isTrue();
    }

    @Test
    void sortOptions() {
        List<Transaction> list = List.of(
                tx(1, "beta", 300, TransactionType.EXPENSE, 0),
                tx(2, "Alpha", 100, TransactionType.INCOME, 5),
                tx(3, "gamma", 200, TransactionType.EXPENSE, 5));

        assertThat(ids(SortOption.NEWEST_FIRST, list)).containsExactly(3, 2, 1);
        assertThat(ids(SortOption.OLDEST_FIRST, list)).containsExactly(1, 2, 3);
        assertThat(ids(SortOption.AMOUNT_HIGH, list)).containsExactly(1, 3, 2);
        assertThat(ids(SortOption.AMOUNT_LOW, list)).containsExactly(2, 3, 1);
        assertThat(ids(SortOption.DESCRIPTION_AZ, list)).containsExactly(2, 1, 3);
        assertThat(ids(SortOption.TYPE, list).get(0)).isEqualTo(2);
        assertThat(SortOption.NEWEST_FIRST.label()).isEqualTo("Terbaru");
    }

    @Test
    void typeFilter() {
        Transaction in = tx(1, "a", 1, TransactionType.INCOME, 0);
        Transaction out = tx(2, "b", 1, TransactionType.EXPENSE, 0);
        assertThat(TransactionTypeFilter.ALL.matches(in)).isTrue();
        assertThat(TransactionTypeFilter.ALL.matches(out)).isTrue();
        assertThat(TransactionTypeFilter.INCOME.matches(in)).isTrue();
        assertThat(TransactionTypeFilter.INCOME.matches(out)).isFalse();
        assertThat(TransactionTypeFilter.EXPENSE.matches(out)).isTrue();
        assertThat(TransactionTypeFilter.EXPENSE.matches(in)).isFalse();
        assertThat(TransactionTypeFilter.EXPENSE.label()).isEqualTo("Pengeluaran");
    }

    @Test
    void summaryAndAiRecord() {
        assertThat(new FinanceSummary(2, 500, 120).balance()).isEqualTo(380);
        AiGeneratedTransaction ai = new AiGeneratedTransaction("Kopi", 20_000, TransactionType.EXPENSE);
        assertThat(ai.description()).isEqualTo("Kopi");
        assertThat(ai.amount()).isEqualTo(20_000);
        assertThat(ai.type()).isEqualTo(TransactionType.EXPENSE);
        assertThat(Role.valueOf("ADMIN")).isEqualTo(Role.ADMIN);
    }
}
