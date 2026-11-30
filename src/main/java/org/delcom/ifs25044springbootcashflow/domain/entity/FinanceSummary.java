package org.delcom.ifs25044springbootcashflow.domain.entity;

/** Ringkasan keuangan seorang pengguna. */
public record FinanceSummary(int count, long totalIncome, long totalExpense) {
    public long balance() {
        return totalIncome - totalExpense;
    }
}
