package org.delcom.ifs25044springbootcashflow.domain.entity;

import org.delcom.ifs25044springbootcashflow.domain.exception.ValidationException;

public enum TransactionType {
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran");

    private final String label;

    TransactionType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Menerima INCOME/EXPENSE/pemasukan/pengeluaran (tidak case-sensitive). */
    public static TransactionType parse(String text) throws ValidationException {
        String t = text == null ? "" : text.trim();
        for (TransactionType type : values()) {
            if (type.name().equalsIgnoreCase(t) || type.label.equalsIgnoreCase(t)) {
                return type;
            }
        }
        throw new ValidationException("Tipe transaksi tidak valid: " + text);
    }
}
