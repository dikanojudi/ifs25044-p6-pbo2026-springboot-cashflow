package org.delcom.ifs25044springbootcashflow.framework.view;

import org.delcom.ifs25044springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25044springbootcashflow.domain.entity.FinanceSummary;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;

/** Kartu ringkasan: total transaksi, pemasukan, pengeluaran, saldo. */
public class SummaryCards extends Div {

    private final Span total = new Span("0");
    private final Span income = new Span();
    private final Span expense = new Span();
    private final Span balance = new Span();

    public SummaryCards() {
        addClassName("summary-cards");
        add(card("Total Transaksi", total, "total"),
                card("Pemasukan", income, "income"),
                card("Pengeluaran", expense, "expense"),
                card("Saldo", balance, "balance"));
    }

    private static Div card(String label, Span value, String kind) {
        Span title = new Span(label);
        title.addClassName("summary-label");
        value.addClassName("summary-value");
        Div card = new Div(title, value);
        card.addClassNames("summary-card", "summary-" + kind);
        return card;
    }

    public void update(FinanceSummary summary, FinancePresenter presenter) {
        total.setText(String.valueOf(summary.count()));
        income.setText(presenter.formatMoney(summary.totalIncome()));
        expense.setText(presenter.formatMoney(summary.totalExpense()));
        balance.setText(presenter.formatMoney(summary.balance()));
    }
}
