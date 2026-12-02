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

@Route(value = "users", layout = MainLayout.class)
@PageTitle("User directory | Green Explorer")
@StyleSheet("context://green-explorer-motion-v3.css")
public class UsersView extends VerticalLayout implements BeforeEnterObserver {
    private final AuthSession auth;
    private final UserUseCase users;
    private final TextField search = new TextField("Search users");
    private final Grid<User> grid = new Grid<>();
    private final Span count = new Span();
    private boolean ready;

    public UsersView(AuthSession auth, UserUseCase users) {
        this.auth = auth; this.users = users;
        addClassName("ge-trip-page"); setWidthFull(); setPadding(false);
        Div hero = new Div(); hero.addClassName("ge-admin-hero");
        Span label = new Span("ADMINISTRATION / USER DIRECTORY"); label.addClassName("ge-hero-eyebrow");
        hero.add(label, new H2("Meet your explorers."), new Paragraph("Review registered accounts and their journeys. This workspace is read-only."));
        search.setPlaceholder("Name or username..."); search.setClearButtonVisible(true); search.setWidthFull();
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.addValueChangeListener(e -> refresh());
        grid.addColumn(User::fullName).setHeader("Full name").setAutoWidth(true).setSortable(true);
        grid.addColumn(User::username).setHeader("Username").setAutoWidth(true).setSortable(true);
        grid.addColumn(u -> u.role().name()).setHeader("Role").setAutoWidth(true);
        grid.addComponentColumn(u -> new Button("View journeys", e -> openJourneys(u.id()))).setHeader("Read-only access").setAutoWidth(true);
        grid.setWidthFull(); grid.setHeight("440px"); count.addClassName("ge-muted-text");
        Div panel = new Div(search, count, grid); panel.addClassName("ge-admin-panel");
        add(hero, panel);
    }
    @Override public void beforeEnter(BeforeEnterEvent event) {
        try {
            if (auth.currentUser().isEmpty()) {event.forwardTo(LoginView.class); return;}
            if (!auth.isAdmin()) {event.forwardTo(TripView.class); return;}
            ready = true; refresh();
        } catch (DomainException e) {event.forwardTo(LoginView.class);}
    }
    private void refresh() {
        if (!ready) return;
        try {
            Long actor = auth.requireAdmin().id();
            String q = search.getValue().strip().toLowerCase(Locale.ROOT);
            List<User> list = users.listUsers(actor).stream().filter(u -> u.fullName().toLowerCase(Locale.ROOT).contains(q) || u.username().toLowerCase(Locale.ROOT).contains(q)).toList();
            grid.setItems(list); count.setText(list.size() + " accounts shown");
        } catch (DomainException e) {grid.setItems(List.of()); count.setText(""); Notification.show("Administrator access required."); UI.getCurrent().navigate(LoginView.class);}
    }
    private void openJourneys(Long id) {
        try {auth.requireAdmin(); UI.getCurrent().navigate(UserTripsView.class, id);}
        catch (DomainException e) {Notification.show("Administrator access required."); UI.getCurrent().navigate(LoginView.class);}
    }
}
