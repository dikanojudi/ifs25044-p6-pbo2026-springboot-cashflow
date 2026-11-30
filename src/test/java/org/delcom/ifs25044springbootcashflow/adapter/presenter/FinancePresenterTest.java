package org.delcom.ifs25044springbootcashflow.adapter.presenter;

import static org.assertj.core.api.Assertions.assertThat;

import org.delcom.ifs25044springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionType;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class FinancePresenterTest {

    private final FinancePresenter presenter = new FinancePresenter();
    private final Transaction tx = new Transaction(7, 1, "Gaji", 1_000_000, TransactionType.INCOME, null,
            LocalDateTime.of(2026, 3, 5, 9, 7));

    @Test
    void formatsMoneyWithThousandsSeparatorAndTwoDecimals() {
        assertThat(presenter.formatMoney(1_000_000)).isEqualTo("Rp 1,000,000.00");
        assertThat(presenter.formatMoney(0)).isEqualTo("Rp 0.00");
        assertThat(presenter.formatMoney(-5_000)).isEqualTo("-Rp 5,000.00");
    }

    @Test
    void formatsBalanceAndTransactionLine() {
        assertThat(presenter.formatBalance(4_975_000)).isEqualTo("Saldo: Rp 4,975,000.00");
        assertThat(presenter.formatTransaction(tx)).isEqualTo("[7] Gaji | Rp 1,000,000.00 | [Pemasukan]");
    }

    @Test
    void formatsDateAndMessages() {
        assertThat(presenter.formatDateTime(tx.getCreatedAt())).isEqualTo("05-03-2026 09:07");
        assertThat(presenter.addedMessage(tx)).isEqualTo("Pemasukan Rp 1,000,000.00 berhasil dicatat");
        assertThat(presenter.deletedMessage(7)).isEqualTo("Transaksi [7] berhasil dihapus");
        assertThat(presenter.aiSavedMessage(3)).isEqualTo("3 transaksi dari AI berhasil ditambahkan");
    }
}
