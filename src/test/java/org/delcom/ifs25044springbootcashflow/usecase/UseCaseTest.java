package org.delcom.ifs25044springbootcashflow.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.delcom.ifs25044springbootcashflow.adapter.ai.InMemoryFinanceAiService;
import org.delcom.ifs25044springbootcashflow.adapter.repository.TransactionRepository;
import org.delcom.ifs25044springbootcashflow.adapter.repository.UserRepository;
import org.delcom.ifs25044springbootcashflow.domain.PasswordHasher;
import org.delcom.ifs25044springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.FinanceSummary;
import org.delcom.ifs25044springbootcashflow.domain.entity.Role;
import org.delcom.ifs25044springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25044springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25044springbootcashflow.domain.entity.User;
import org.delcom.ifs25044springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25044springbootcashflow.domain.exception.ValidationException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UseCaseTest {

    private UserRepository users;
    private TransactionRepository transactions;
    private AuthUseCase auth;
    private UserUseCase userUseCase;
    private FinanceUseCase finance;
    private FinanceAiUseCase ai;

    @BeforeEach
    void setUp() {
        users = new UserRepository();
        transactions = new TransactionRepository();
        auth = new AuthUseCase(users);
        userUseCase = new UserUseCase(users);
        finance = new FinanceUseCase(transactions);
        ai = new FinanceAiUseCase(new InMemoryFinanceAiService(), finance);
    }

    // ---------------- AuthUseCase ----------------
    @Test
    void registerAndLogin() throws Exception {
        User u = auth.register("  Budi ", "rahasia", " Budi Santoso ");
        assertThat(u.getId()).isNotNull();
        assertThat(u.getUsername()).isEqualTo("budi");
        assertThat(u.getFullName()).isEqualTo("Budi Santoso");
        assertThat(u.getRole()).isEqualTo(Role.USER);
        assertThat(u.getPasswordHash()).isEqualTo(PasswordHasher.hash("rahasia"));
        assertThat(auth.login("BUDI", "rahasia").getId()).isEqualTo(u.getId());
    }

    @Test
    void registerValidation() throws Exception {
        assertThatThrownBy(() -> auth.register(null, "abcd", "N")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.register("  ", "abcd", "N")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.register("ab", "abcd", "N")).hasMessageContaining("minimal 3");
        assertThatThrownBy(() -> auth.register("budi", "abcd", " ")).hasMessageContaining("Nama lengkap");
        assertThatThrownBy(() -> auth.register("budi", null, "N")).hasMessageContaining("Password");
        assertThatThrownBy(() -> auth.register("budi", "abc", "N")).hasMessageContaining("Password");
        auth.register("budi", "abcd", "Budi");
        assertThatThrownBy(() -> auth.register("BUDI", "abcd", "Budi 2")).hasMessageContaining("sudah digunakan");
    }

    @Test
    void loginValidation() throws Exception {
        auth.register("budi", "abcd", "Budi");
        assertThatThrownBy(() -> auth.login(null, "abcd")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.login("budi", null)).hasMessageContaining("Password wajib");
        assertThatThrownBy(() -> auth.login("budi", "")).hasMessageContaining("Password wajib");
        assertThatThrownBy(() -> auth.login("budi", "salah")).hasMessageContaining("salah");
        assertThatThrownBy(() -> auth.login("tidakada", "abcd")).hasMessageContaining("salah");
    }

    @Test
    void ensureRootAdminCreatesOnlyOnce() {
        User first = auth.ensureRootAdmin(" Admin ", "pw");
        assertThat(first.getRole()).isEqualTo(Role.ADMIN);
        assertThat(first.getUsername()).isEqualTo("admin");
        User second = auth.ensureRootAdmin("admin", "lain");
        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(users.findAll()).hasSize(1);
    }

    // ---------------- UserUseCase ----------------
    @Test
    void userUseCase() throws Exception {
        User u = auth.register("budi", "abcd", "Budi");
        assertThat(userUseCase.listUsers()).hasSize(1);
        assertThat(userUseCase.getUser(u.getId())).isSameAs(u);
        assertThatThrownBy(() -> userUseCase.getUser(99)).isInstanceOf(EntityNotFoundException.class);

        userUseCase.updateProfile(u.getId(), "Budi Baru", null);
        assertThat(u.getFullName()).isEqualTo("Budi Baru");
        assertThat(u.getPasswordHash()).isEqualTo(PasswordHasher.hash("abcd"));
        userUseCase.updateProfile(u.getId(), "Budi Baru", "");
        assertThat(u.getPasswordHash()).isEqualTo(PasswordHasher.hash("abcd"));
        userUseCase.updateProfile(u.getId(), "Budi Baru", "passbaru");
        assertThat(u.getPasswordHash()).isEqualTo(PasswordHasher.hash("passbaru"));

        assertThatThrownBy(() -> userUseCase.updateProfile(u.getId(), " ", null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> userUseCase.updateProfile(u.getId(), "X", "abc"))
                .hasMessageContaining("Password minimal");
        assertThatThrownBy(() -> userUseCase.updateProfile(99, "X", null))
                .isInstanceOf(EntityNotFoundException.class);

        assertThat(userUseCase.updatePhoto(u.getId(), "foto.png").getPhotoPath()).isEqualTo("foto.png");
        assertThatThrownBy(() -> userUseCase.updatePhoto(99, "f.png")).isInstanceOf(EntityNotFoundException.class);
    }

    // ---------------- FinanceUseCase ----------------
    @Test
    void addTransactionFromFormText() throws Exception {
        Transaction t = finance.addTransaction(1, "  Gaji  ", " 1000000 ", TransactionType.INCOME, "b.png");
        assertThat(t.getId()).isNotNull();
        assertThat(t.getDescription()).isEqualTo("Gaji");
        assertThat(t.getAmount()).isEqualTo(1_000_000);
        assertThat(t.getProofPath()).isEqualTo("b.png");

        assertThatThrownBy(() -> finance.addTransaction(1, "x", (String) null, TransactionType.INCOME, null))
                .hasMessageContaining("Jumlah wajib");
        assertThatThrownBy(() -> finance.addTransaction(1, "x", " ", TransactionType.INCOME, null))
                .hasMessageContaining("Jumlah wajib");
        assertThatThrownBy(() -> finance.addTransaction(1, "x", "12abc", TransactionType.INCOME, null))
                .hasMessageContaining("angka");
        assertThatThrownBy(() -> finance.addTransaction(1, "x", "-5", TransactionType.INCOME, null))
                .hasMessageContaining("lebih besar");
    }

    @Test
    void addTransactionValidation() {
        assertThatThrownBy(() -> finance.addTransaction(1, null, 10L, TransactionType.INCOME, null))
                .hasMessageContaining("Keterangan");
        assertThatThrownBy(() -> finance.addTransaction(1, " ", 10L, TransactionType.INCOME, null))
                .hasMessageContaining("Keterangan");
        assertThatThrownBy(() -> finance.addTransaction(1, "x", 0L, TransactionType.INCOME, null))
                .hasMessageContaining("lebih besar");
        assertThatThrownBy(() -> finance.addTransaction(1, "x", 10L, null, null))
                .hasMessageContaining("Tipe");
    }

    @Test
    void getAndDeleteTransaction() throws Exception {
        Transaction t = finance.addTransaction(1, "Makan", 20_000L, TransactionType.EXPENSE, null);
        assertThat(finance.getTransaction(t.getId())).isSameAs(t);
        assertThat(finance.getOwnedTransaction(1, t.getId())).isSameAs(t);

        assertThatThrownBy(() -> finance.getTransaction(null)).hasMessageContaining("ID tidak valid");
        assertThatThrownBy(() -> finance.getTransaction(0)).hasMessageContaining("ID tidak valid");
        assertThatThrownBy(() -> finance.getTransaction(99)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> finance.getOwnedTransaction(2, t.getId()))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> finance.deleteTransaction(2, t.getId()))
                .isInstanceOf(EntityNotFoundException.class);

        finance.deleteTransaction(1, t.getId());
        assertThat(transactions.findAll()).isEmpty();
    }

    @Test
    void listFilterSortAndSummary() throws Exception {
        finance.addTransaction(1, "Gaji bulanan", 5_000_000L, TransactionType.INCOME, null);
        finance.addTransaction(1, "Makan siang", 25_000L, TransactionType.EXPENSE, null);
        finance.addTransaction(1, "Bayar kos", 1_000_000L, TransactionType.EXPENSE, null);
        finance.addTransaction(2, "Milik orang lain", 1L, TransactionType.INCOME, null);

        assertThat(finance.listTransactions(1)).hasSize(3);
        assertThat(finance.listTransactions(1).get(0).getDescription()).isEqualTo("Bayar kos");
        assertThat(finance.listTransactions(1, null, null, null)).hasSize(3);
        assertThat(finance.listTransactions(1, " MAKAN ", TransactionTypeFilter.ALL, SortOption.NEWEST_FIRST))
                .extracting(Transaction::getDescription).containsExactly("Makan siang");
        assertThat(finance.listTransactions(1, "", TransactionTypeFilter.EXPENSE, SortOption.AMOUNT_HIGH))
                .extracting(Transaction::getDescription).containsExactly("Bayar kos", "Makan siang");
        assertThat(finance.listTransactions(1, "", TransactionTypeFilter.INCOME, SortOption.OLDEST_FIRST))
                .hasSize(1);

        FinanceSummary s = finance.getSummary(1);
        assertThat(s.count()).isEqualTo(3);
        assertThat(s.totalIncome()).isEqualTo(5_000_000);
        assertThat(s.totalExpense()).isEqualTo(1_025_000);
        assertThat(finance.getBalance(1)).isEqualTo(3_975_000);
        assertThat(finance.getBalance(3)).isZero();
    }

    // ---------------- FinanceAiUseCase ----------------
    @Test
    void aiGenerateAndSave() throws Exception {
        assertThatThrownBy(() -> ai.generateTransactions(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ai.generateTransactions("  ")).isInstanceOf(ValidationException.class);

        List<AiGeneratedTransaction> items = ai.generateTransactions(" gaji 5 juta, makan 25 ribu ");
        assertThat(items).hasSize(2);

        List<Transaction> saved = ai.saveGeneratedTransactions(1, items);
        assertThat(saved).hasSize(2);
        assertThat(finance.getBalance(1)).isEqualTo(4_975_000);

        assertThatThrownBy(() -> ai.saveGeneratedTransactions(1, null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ai.saveGeneratedTransactions(1, List.of())).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ai.saveGeneratedTransactions(1,
                List.of(new AiGeneratedTransaction("x", 0, TransactionType.INCOME))))
                .isInstanceOf(ValidationException.class);
    }
}
