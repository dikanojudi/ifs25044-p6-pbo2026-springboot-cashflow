package org.delcom.ifs25044springbootcashflow.adapter.presenter;

import org.delcom.ifs25044springbootcashflow.domain.entity.Transaction;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Format teks/uang untuk tampilan. Entity tidak bertanggung jawab atas format. */
public class FinancePresenter {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    /** 1000000 -> "Rp 1,000,000.00" (negatif: "-Rp 5,000.00"). */
    public String formatMoney(long amount) {
        String sign = amount < 0 ? "-" : "";
        return sign + "Rp " + String.format(Locale.US, "%,d", Math.abs(amount)) + ".00";
    }

    public String formatBalance(long balance) {
        return "Saldo: " + formatMoney(balance);
    }

    /** "[1] Gaji | Rp 1,000,000.00 | [Pemasukan]" */
    public String formatTransaction(Transaction t) {
        return "[" + t.getId() + "] " + t.getDescription() + " | " + formatMoney(t.getAmount())
                + " | [" + t.getType().label() + "]";
    }

    public String formatDateTime(LocalDateTime time) {
        return DATE_TIME.format(time);
    }

    public String addedMessage(Transaction t) {
        return t.getType().label() + " " + formatMoney(t.getAmount()) + " berhasil dicatat";
    }

    public String deletedMessage(Integer id) {
        return "Transaksi [" + id + "] berhasil dihapus";
    }

    public String aiSavedMessage(int count) {
        return count + " transaksi dari AI berhasil ditambahkan";
    }
}
