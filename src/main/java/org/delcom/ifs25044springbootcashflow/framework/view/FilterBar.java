package org.delcom.ifs25044springbootcashflow.framework.view;

import org.delcom.ifs25044springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionTypeFilter;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;

/** Cari keterangan + filter tipe + urutan (default: terbaru). */
public class FilterBar extends HorizontalLayout {

    private final TextField search = new TextField();
    private final Select<TransactionTypeFilter> typeFilter = new Select<>();
    private final Select<SortOption> sort = new Select<>();

    public FilterBar(Runnable onChange) {
        search.setPlaceholder("Cari keterangan...");
        search.setPrefixComponent(VaadinIcon.SEARCH.create());
        search.setClearButtonVisible(true);
        search.setWidth("260px");
        search.setValueChangeMode(ValueChangeMode.LAZY);

        typeFilter.setLabel("Tipe");
        typeFilter.setItems(TransactionTypeFilter.values());
        typeFilter.setItemLabelGenerator(TransactionTypeFilter::label);
        typeFilter.setEmptySelectionAllowed(false);
        typeFilter.setValue(TransactionTypeFilter.ALL);
        typeFilter.setWidth("170px");

        sort.setLabel("Urutkan");
        sort.setItems(SortOption.values());
        sort.setItemLabelGenerator(SortOption::label);
        sort.setEmptySelectionAllowed(false);
        sort.setValue(SortOption.NEWEST_FIRST);
        sort.setWidth("210px");

        search.addValueChangeListener(e -> onChange.run());
        typeFilter.addValueChangeListener(e -> onChange.run());
        sort.addValueChangeListener(e -> onChange.run());

        setAlignItems(FlexComponent.Alignment.END);
        getStyle().set("flex-wrap", "wrap");
        add(search, typeFilter, sort);
    }

    public String getKeyword() {
        return search.getValue();
    }

    public TransactionTypeFilter getTypeFilter() {
        return typeFilter.getValue();
    }

    public SortOption getSort() {
        return sort.getValue();
    }
}
