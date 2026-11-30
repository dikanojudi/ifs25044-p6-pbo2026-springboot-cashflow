package org.delcom.ifs25044springbootcashflow.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.delcom.ifs25044springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25044springbootcashflow.domain.entity.Role;
import org.delcom.ifs25044springbootcashflow.domain.repository.IFinanceAiService;
import org.delcom.ifs25044springbootcashflow.domain.repository.ITransactionRepository;
import org.delcom.ifs25044springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25044springbootcashflow.usecase.AuthUseCase;
import org.delcom.ifs25044springbootcashflow.usecase.FinanceAiUseCase;
import org.delcom.ifs25044springbootcashflow.usecase.FinanceUseCase;
import org.delcom.ifs25044springbootcashflow.usecase.UserUseCase;
import java.nio.file.Path;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Menguji wiring Composition Root tanpa menyalakan Spring/Vaadin. */
class AppConfigTest {

    @Test
    void wiresAllBeansAndSeedsAdmin(@TempDir Path dir) throws Exception {
        DataSource ds = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        AppConfig config = new AppConfig();

        IUserRepository users = config.userRepository(ds);
        ITransactionRepository transactions = config.transactionRepository(ds);
        IFinanceAiService aiService = config.financeAiService("http://localhost:1/v1", "k", "m");
        AuthUseCase auth = config.authUseCase(users);
        UserUseCase userUseCase = config.userUseCase(users);
        FinanceUseCase finance = config.financeUseCase(transactions);
        FinanceAiUseCase ai = config.financeAiUseCase(aiService, finance);
        FileStorage storage = config.fileStorage(dir.toString());

        assertThat(aiService).isNotNull();
        assertThat(userUseCase).isNotNull();
        assertThat(ai).isNotNull();
        assertThat(config.financePresenter()).isNotNull();
        assertThat(storage.root()).isEqualTo(dir.toAbsolutePath().normalize());

        config.seedRootAdmin(auth, "root", "rahasia").run(null);
        config.seedRootAdmin(auth, "root", "rahasia").run(null); // idempotent
        assertThat(users.findByUsername("root").orElseThrow().getRole()).isEqualTo(Role.ADMIN);
        assertThat(users.findAll()).hasSize(1);
        assertThat(finance.getBalance(1)).isZero();
    }
}
