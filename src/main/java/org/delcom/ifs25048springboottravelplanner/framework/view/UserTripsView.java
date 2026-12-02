package org.delcom.ifs25048springboottravelplanner.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.*;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.framework.auth.AuthSession;
import org.delcom.ifs25048springboottravelplanner.usecase.*;
import java.util.List;
import java.util.Locale;

import org.delcom.ifs25048springboottravelplanner.adapter.presenter.TripPresenter;
import java.math.BigDecimal;
import java.util.Objects;

@Route(value = "user-trips", layout = MainLayout.class)
@PageTitle("User journeys | Green Explorer")
@StyleSheet("context://green-explorer-motion-v3.css")
public class UserTripsView extends VerticalLayout implements HasUrlParameter<Long> {
    private final AuthSession auth;
    private final UserUseCase users;
    private final TripUseCase trips;
    private final TripPresenter presenter;
    private final H2 title = new H2("User journeys");
    private final Span count = new Span();
    private final TextField search = new TextField("Search destination");
    private final Grid<Trip> grid = new Grid<>();
    private Long target;

    public UserTripsView(AuthSession auth, UserUseCase users, TripUseCase trips, TripPresenter presenter) {
        this.auth = auth; this.users = users; this.trips = trips; this.presenter = presenter;
        addClassName("ge-trip-page"); setWidthFull(); setPadding(false);
        Div hero = new Div(); hero.addClassName("ge-admin-hero");
        Span label = new Span("ADMINISTRATION / READ-ONLY"); label.addClassName("ge-hero-eyebrow");
        hero.add(label, title, new Paragraph("Review journey details without modifying the traveler's records."));
        Button back = new Button("Back to users", e -> UI.getCurrent().navigate(UsersView.class));
        search.setWidthFull(); search.setClearButtonVisible(true); search.setValueChangeMode(ValueChangeMode.LAZY);
        search.addValueChangeListener(e -> refresh());
        grid.addColumn(Trip::destination).setHeader("Destination").setAutoWidth(true).setSortable(true);
        grid.addColumn(presenter::formatDateRange).setHeader("Dates").setAutoWidth(true);
        grid.addColumn(t -> presenter.formatStyle(t.style())).setHeader("Style").setAutoWidth(true);
        grid.addColumn(t -> presenter.formatBudget(t.estimatedBudget())).setHeader("Estimated budget").setAutoWidth(true);
        grid.addComponentColumn(t -> new Button("Details", e -> details(t.id()))).setHeader("Read only").setAutoWidth(true);
        grid.setWidthFull(); grid.setHeight("440px"); count.addClassName("ge-muted-text");
        Div panel = new Div(search, count, grid); panel.addClassName("ge-admin-panel"); add(back, hero, panel);
    }
    @Override public void setParameter(BeforeEvent event, Long parameter) {
        target = null;
        try {
            if (auth.currentUser().isEmpty()) {event.forwardTo(LoginView.class); return;}
            if (!auth.isAdmin()) {event.forwardTo(TripView.class); return;}
            Long actor = auth.requireAdmin().id();
            User user = users.listUsers(actor).stream().filter(u -> Objects.equals(u.id(), parameter)).findFirst().orElse(null);
            if (user == null) {event.forwardTo(UsersView.class); return;}
            target = user.id(); title.setText(user.fullName() + " / @" + user.username()); refresh();
        } catch (DomainException e) {event.forwardTo(LoginView.class);}
    }
    private void refresh() {
        if (target == null) return;
        try {
            List<Trip> rows = trips.listForAdmin(auth.requireAdmin().id(), target, search.getValue(), TravelStyleFilter.ALL, TripSortOption.NEWEST_FIRST);
            BigDecimal budget = rows.stream().map(Trip::estimatedBudget).reduce(BigDecimal.ZERO, BigDecimal::add);
            grid.setItems(rows); count.setText(rows.size() + " journeys shown / " + presenter.formatBudget(budget) + " estimated");
        } catch (DomainException e) {grid.setItems(List.of()); count.setText(""); Notification.show("Unable to access these journeys."); UI.getCurrent().navigate(UsersView.class);}
    }
    private void details(Long id) {
        try {
            Trip t = trips.listForAdmin(auth.requireAdmin().id(), target, "", TravelStyleFilter.ALL, TripSortOption.NEWEST_FIRST).stream().filter(row -> Objects.equals(row.id(), id)).findFirst().orElse(null);
            if (t == null) {Notification.show("Journey no longer available."); refresh(); return;}
            Dialog d = new Dialog(); d.setHeaderTitle(t.destination() + " / Read only"); d.setWidth("min(760px, 94vw)");
            VerticalLayout body = new VerticalLayout(); body.setPadding(false);
            body.add(new Span(presenter.formatDateRange(t) + " / " + presenter.formatBudget(t.estimatedBudget())));
            section(body, "Summary", t.summary()); section(body, "Itinerary", t.itinerary()); section(body, "Packing list", t.packingList()); section(body, "Travel tips", t.tips());
            d.add(body); d.getFooter().add(new Button("Close", e -> d.close())); d.open();
        } catch (DomainException e) {Notification.show("Administrator access required or journey unavailable.");}
    }
    private void section(VerticalLayout body, String label, String text) {
        Paragraph p = new Paragraph(text); p.getStyle().set("white-space", "pre-wrap"); body.add(new H3(label), p);
    }
}
