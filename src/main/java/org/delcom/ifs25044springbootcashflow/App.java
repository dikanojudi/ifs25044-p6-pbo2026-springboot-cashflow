package org.delcom.ifs25044springbootcashflow;

import org.delcom.ifs25044springbootcashflow.domain.CoverageGenerated;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Meta;
import com.vaadin.flow.server.PWA;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point. Kelas bootstrap murni (hanya main) sehingga ditandai @CoverageGenerated
 * agar tidak dihitung JaCoCo. Pembaruan UI dari thread AI memakai polling (ui.setPollInterval),
 * bukan @Push, supaya halaman awal tidak memuat library push yang tidak diperlukan.
 */
@CoverageGenerated
@SpringBootApplication
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles.css")
@PWA(name = "Cashflow", shortName = "Cashflow", iconPath = "icons/icon.png")
@Meta(name = "description",
        content = "Cashflow: aplikasi pencatat pemasukan dan pengeluaran dengan bantuan AI untuk membuat transaksi dari teks bebas.")
@Meta(name = "theme-color", content = "#1D4ED8")
public class App implements AppShellConfigurator {
    public static void main(String[] args) throws Exception {
        DotEnv.load();
        SpringApplication.run(App.class, args);
    }
}
