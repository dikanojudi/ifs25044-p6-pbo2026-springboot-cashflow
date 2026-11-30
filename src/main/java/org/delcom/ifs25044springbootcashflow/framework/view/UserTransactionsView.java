package org.delcom.ifs25044springbootcashflow.framework.view;

import org.delcom.ifs25044springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25044springbootcashflow.domain.entity.User;
import org.delcom.ifs25044springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25044springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25044springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25044springbootcashflow.usecase.FinanceUseCase;
import org.delcom.ifs25044springbootcashflow.usecase.UserUseCase;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/** Khusus ADMIN: transaksi milik pengguna lain (read-only). URL: /user-transactions/{userId}. */
@Route(value = "user-transactions", layout = MainLayout.class)
@PageTitle("Transaksi Pengguna | Cashflow")
public class UserTransactionsView extends VerticalLayout implements HasUrlParameter<Integer> {

    private final IUserRepository users;
    private final UserUseCase userUseCase;
    private final FinanceUseCase finance;
    private final FinancePresenter presenter;

    public UserTransactionsView(IUserRepository users, UserUseCase userUseCase, FinanceUseCase finance,
                                FinancePresenter presenter) {
        this.users = users;
        this.userUseCase = userUseCase;
        this.finance = finance;
        this.presenter = presenter;
        setSizeFull();
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter Integer userId) {
        User me = AuthSession.currentUser(users);
        if (me == null) {
            return; // MainLayout mengalihkan ke /login
        }
        if (!me.isAdmin()) {
            event.forwardTo(FinanceView.class);
            return;
        }
        if (userId == null) {
            event.forwardTo(UsersView.class);
            return;
        }
        try {
            build(userUseCase.getUser(userId));
        } catch (EntityNotFoundException ex) {
            Notify.error(ex.getMessage());
            event.forwardTo(UsersView.class);
        }
    }

    private void build(User target) {
        removeAll();
        SummaryCards summary = new SummaryCards();
        TransactionGrid grid = new TransactionGrid(presenter, null); // read-only
        Runnable[] refresh = new Runnable[1];
        FilterBar filterBar = new FilterBar(() -> refresh[0].run());
        refresh[0] = () -> {
            grid.setItems(finance.listTransactions(target.getId(), filterBar.getKeyword(),
                    filterBar.getTypeFilter(), filterBar.getSort()));
            summary.update(finance.getSummary(target.getId()), presenter);
        };

        Button back = new Button("Kembali", VaadinIcon.ARROW_LEFT.create(),
                e -> UI.getCurrent().navigate(UsersView.class));
        H1 title = new H1("Transaksi " + target.getFullName() + " (" + target.getUsername() + ") - read-only");
        title.addClassName("page-title");
        HorizontalLayout header = new HorizontalLayout(back, title);
        header.setAlignItems(FlexComponent.Alignment.CENTER);

        add(header, summary, filterBar, grid);
        expand(grid);
        refresh[0].run();
    }
}
