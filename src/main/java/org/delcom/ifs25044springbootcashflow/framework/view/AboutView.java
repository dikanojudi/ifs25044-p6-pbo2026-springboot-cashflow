package org.delcom.ifs25044springbootcashflow.framework.view;

import org.delcom.ifs25044springbootcashflow.domain.repository.IUserRepository;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

/** Halaman publik: penjelasan singkat aplikasi. */
@Route("about")
@PageTitle("Tentang | Cashflow")
public class AboutView extends AuthPageLayout {

    public AboutView(IUserRepository users) {
        super(users, "Tentang Cashflow");
        addToCard(
                new Paragraph("Cashflow membantu Anda mencatat pemasukan dan pengeluaran, "
                        + "melihat saldo secara langsung, dan membuat transaksi otomatis dari teks bebas "
                        + "dengan bantuan AI."),
                new RouterLink("Masuk", LoginView.class),
                new RouterLink("Daftar akun baru", RegisterView.class));
    }

    /** Halaman ini boleh dibuka siapa saja, jadi tidak ada pengalihan untuk pengguna yang sudah login. */
    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        // sengaja kosong
    }
}
