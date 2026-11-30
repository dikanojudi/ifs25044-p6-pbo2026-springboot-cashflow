package org.delcom.ifs25044springbootcashflow.framework.view;

import org.delcom.ifs25044springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25044springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionType;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import java.util.Comparator;
import java.util.function.Consumer;

/** Grid transaksi yang dipakai halaman pengguna (ada tombol hapus) dan admin (read-only). */
public class TransactionGrid extends Grid<Transaction> {

    private final FinancePresenter presenter;

    /** onDelete = null berarti read-only (tanpa kolom aksi). */
    public TransactionGrid(FinancePresenter presenter, Consumer<Transaction> onDelete) {
        super(Transaction.class, false);
        this.presenter = presenter;

        addColumn(Transaction::getId).setHeader("ID").setSortable(true)
                .setAutoWidth(true).setFlexGrow(0);
        addColumn(Transaction::getDescription).setHeader("Keterangan").setSortable(true).setFlexGrow(1);
        addColumn(new ComponentRenderer<>(this::amountCell)).setHeader("Jumlah")
                .setComparator(Comparator.comparingLong(Transaction::getAmount)).setAutoWidth(true);
        addColumn(new ComponentRenderer<>(this::typeCell)).setHeader("Tipe")
                .setComparator(Comparator.comparing(Transaction::getType)).setAutoWidth(true);
        addColumn(new ComponentRenderer<>(this::proofCell)).setHeader("Bukti").setAutoWidth(true);
        addColumn(t -> presenter.formatDateTime(t.getCreatedAt())).setHeader("Waktu")
                .setComparator(Comparator.comparing(Transaction::getCreatedAt)).setAutoWidth(true);
        if (onDelete != null) {
            addColumn(new ComponentRenderer<>(t -> deleteButton(t, onDelete))).setHeader("Aksi")
                    .setAutoWidth(true).setFlexGrow(0);
        }
        GridStyles.apply(this);
    }

    private Component amountCell(Transaction t) {
        Span span = new Span((t.getType() == TransactionType.INCOME ? "+ " : "- ")
                + presenter.formatMoney(t.getAmount()));
        span.addClassName(t.getType() == TransactionType.INCOME ? "amount-income" : "amount-expense");
        return span;
    }

    private Component typeCell(Transaction t) {
        Span badge = new Span(t.getType().label());
        badge.getElement().getThemeList().add("badge");
        badge.getElement().getThemeList().add(t.getType() == TransactionType.INCOME ? "success" : "error");
        return badge;
    }

    private Component proofCell(Transaction t) {
        if (t.getProofPath() == null) {
            return new Span("-");
        }
        String src = "/uploads/" + t.getProofPath();
        Image thumb = new Image(src, "Bukti transaksi " + t.getId());
        thumb.setHeight("40px");
        thumb.getStyle().set("cursor", "zoom-in").set("border-radius", "6px");
        thumb.addClickListener(e -> new ImagePreviewDialog(src, "Bukti transaksi [" + t.getId() + "]").open());
        return thumb;
    }

    private static Component deleteButton(Transaction t, Consumer<Transaction> onDelete) {
        Button button = new Button(VaadinIcon.TRASH.create(), e -> onDelete.accept(t));
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR);
        button.setAriaLabel("Hapus transaksi " + t.getId());
        return button;
    }
}
