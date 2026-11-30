package org.delcom.ifs25044springbootcashflow.framework.view;

import org.delcom.ifs25044springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25044springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25044springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25044springbootcashflow.domain.entity.User;
import org.delcom.ifs25044springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25044springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25044springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25044springbootcashflow.usecase.FinanceAiUseCase;
import org.delcom.ifs25044springbootcashflow.usecase.FinanceUseCase;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import com.vaadin.flow.server.streams.UploadHandler;
import java.util.ArrayList;
import java.util.List;

/** Dashboard cashflow milik pengguna yang sedang login. */
@Route(value = "", layout = MainLayout.class)
@RouteAlias(value = "dashboard", layout = MainLayout.class)
@PageTitle("Cashflow")
public class FinanceView extends VerticalLayout implements BeforeEnterObserver {

    private final IUserRepository users;
    private final FinanceUseCase finance;
    private final FinanceAiUseCase aiUseCase;
    private final FinancePresenter presenter;
    private final FileStorage storage;

    private User me;
    private boolean built = false;
    private final SummaryCards summary = new SummaryCards();
    private FilterBar filterBar;
    private TransactionGrid grid;

    public FinanceView(IUserRepository users, FinanceUseCase finance, FinanceAiUseCase aiUseCase,
                       FinancePresenter presenter, FileStorage storage) {
        this.users = users;
        this.finance = finance;
        this.aiUseCase = aiUseCase;
        this.presenter = presenter;
        this.storage = storage;
        setSizeFull();
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        me = AuthSession.currentUser(users);
        if (me == null) {
            return; // MainLayout yang mengalihkan ke /login
        }
        if (!built) {
            build();
            built = true;
        }
        refresh();
    }

    private void build() {
        filterBar = new FilterBar(this::refresh);
        grid = new TransactionGrid(presenter, this::confirmDelete);

        Button reload = new Button(VaadinIcon.REFRESH.create(), e -> refresh());
        reload.setAriaLabel("Muat ulang");
        reload.setTooltipText("Muat ulang");
        Button aiButton = new Button("Generate AI", VaadinIcon.MAGIC.create(), e -> openAiDialog());
        aiButton.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        Button income = new Button("Pemasukan", VaadinIcon.PLUS.create(), e -> openAddDialog(TransactionType.INCOME));
        income.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_PRIMARY);
        Button expense = new Button("Pengeluaran", VaadinIcon.MINUS.create(),
                e -> openAddDialog(TransactionType.EXPENSE));
        expense.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout actions = new HorizontalLayout(reload, aiButton, income, expense);
        HorizontalLayout toolbar = new HorizontalLayout(filterBar, actions);
        toolbar.setWidthFull();
        toolbar.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        toolbar.setAlignItems(FlexComponent.Alignment.END);
        toolbar.getStyle().set("flex-wrap", "wrap");

        H1 title = new H1("Catatan Keuangan");
        title.addClassName("page-title");
        add(title, summary, toolbar, grid);
        expand(grid);
    }

    private void refresh() {
        List<Transaction> items = finance.listTransactions(
                me.getId(), filterBar.getKeyword(), filterBar.getTypeFilter(), filterBar.getSort());
        grid.setItems(items);
        summary.update(finance.getSummary(me.getId()), presenter);
    }

    // ------------------------------------------------------------ tambah transaksi
    private static final class PendingFile {
        String name;
        byte[] data;
    }

    private Upload proofUpload(PendingFile pending) {
        Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            pending.name = metadata.fileName();
            pending.data = data;
        }));
        upload.setMaxFiles(1);
        upload.setMaxFileSize(5 * 1024 * 1024);
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/gif", "image/webp");
        upload.setUploadButton(new Button("Pilih bukti (opsional)", VaadinIcon.UPLOAD.create()));
        upload.addFileRemovedListener(e -> {
            pending.name = null;
            pending.data = null;
        });
        return upload;
    }

    private void openAddDialog(TransactionType type) {
        boolean isIncome = type == TransactionType.INCOME;
        AppDialog dialog = new AppDialog(isIncome ? "Tambah Pemasukan" : "Tambah Pengeluaran", type.label());
        dialog.setWidth("min(480px, 95vw)");

        TextField description = new TextField("Keterangan");
        description.setWidthFull();
        description.setPlaceholder(isIncome ? "mis. Gaji bulanan" : "mis. Makan siang");
        TextField amount = new TextField("Jumlah");
        amount.setWidthFull();
        amount.setPrefixComponent(new Span("Rp"));
        amount.setHelperText("Angka bulat tanpa titik/koma, mis. 25000");
        PendingFile pending = new PendingFile();
        Upload upload = proofUpload(pending);
        ProgressBar bar = Widgets.progressBar();

        VerticalLayout body = new VerticalLayout(description, amount, upload, bar);
        body.setPadding(false);
        dialog.add(body);

        Button cancel = new Button("Batal", e -> dialog.close());
        Button save = new Button("Simpan");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(e -> {
            bar.setVisible(true);
            save.setEnabled(false);
            try {
                String proof = pending.data == null ? null : storage.store(pending.name, pending.data);
                Transaction t = finance.addTransaction(me.getId(), description.getValue(),
                        amount.getValue(), type, proof);
                Notify.success(presenter.addedMessage(t));
                dialog.close();
                refresh();
            } catch (DomainException ex) {
                Notify.error(ex.getMessage());
            } finally {
                bar.setVisible(false);
                save.setEnabled(true);
            }
        });
        dialog.addFooterButtons(cancel, save);
        dialog.open();
    }

    // ------------------------------------------------------------ hapus
    private void confirmDelete(Transaction t) {
        AppDialog dialog = new AppDialog("Hapus Transaksi", "Konfirmasi");
        dialog.add(new Paragraph("Yakin ingin menghapus transaksi berikut?"),
                new Div(presenter.formatTransaction(t)));
        Button cancel = new Button("Batal", e -> dialog.close());
        Button delete = new Button("Hapus", e -> {
            try {
                finance.deleteTransaction(me.getId(), t.getId());
                Notify.success(presenter.deletedMessage(t.getId()));
                dialog.close();
                refresh();
            } catch (DomainException ex) {
                Notify.error(ex.getMessage());
            }
        });
        delete.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        dialog.addFooterButtons(cancel, delete);
        dialog.open();
    }

    // ------------------------------------------------------------ Generate AI
    private void openAiDialog() {
        AppDialog dialog = new AppDialog("Generate Transaksi dengan AI", "AI");
        dialog.setWidth("min(680px, 95vw)");

        TextArea prompt = new TextArea("Ceritakan catatan keuangan Anda");
        prompt.setWidthFull();
        prompt.setMinHeight("120px");
        prompt.setPlaceholder("Contoh: Hari ini gajian 5 juta, beli makan siang 25 ribu, dan bayar kos 1 juta");

        Button process = new Button("Proses AI", VaadinIcon.MAGIC.create());
        process.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        ProgressBar bar = Widgets.progressBar();

        Grid<AiGeneratedTransaction> preview = new Grid<>(AiGeneratedTransaction.class, false);
        preview.addColumn(AiGeneratedTransaction::description).setHeader("Keterangan").setFlexGrow(1);
        preview.addColumn(t -> presenter.formatMoney(t.amount())).setHeader("Jumlah").setAutoWidth(true);
        preview.addColumn(t -> t.type().label()).setHeader("Tipe").setAutoWidth(true);
        preview.setAllRowsVisible(false);
        preview.setHeight("220px");

        VerticalLayout body = new VerticalLayout(prompt, process, bar, preview);
        body.setPadding(false);
        dialog.add(body);

        List<AiGeneratedTransaction> generated = new ArrayList<>();
        Button cancel = new Button("Batal", e -> dialog.close());
        Button save = new Button("Tambahkan ke Catatan");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.setEnabled(false);

        UI ui = UI.getCurrent();
        Runnable finished = () -> {
            ui.setPollInterval(-1); // hentikan polling setelah hasil AI diterima
            bar.setVisible(false);
            process.setEnabled(true);
            save.setEnabled(!generated.isEmpty());
        };

        process.addClickListener(e -> {
            String text = prompt.getValue();
            process.setEnabled(false);
            save.setEnabled(false);
            bar.setVisible(true);
            generated.clear();
            preview.setItems(List.of());
            ui.setPollInterval(400); // polling agar hasil thread AI langsung tampil
            AsyncTask.run(ui, () -> aiUseCase.generateTransactions(text),
                    items -> {
                        generated.addAll(items);
                        preview.setItems(items);
                        finished.run();
                    },
                    ex -> {
                        Notify.error(ex.getMessage());
                        finished.run();
                    });
        });

        save.addClickListener(e -> {
            try {
                List<Transaction> saved = aiUseCase.saveGeneratedTransactions(me.getId(), generated);
                Notify.success(presenter.aiSavedMessage(saved.size()));
                dialog.close();
                refresh();
            } catch (DomainException ex) {
                Notify.error(ex.getMessage());
            }
        });

        dialog.addFooterButtons(cancel, save);
        dialog.open();
    }
}
