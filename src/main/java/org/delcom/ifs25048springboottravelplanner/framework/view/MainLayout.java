package org.delcom.ifs25048springboottravelplanner.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25048springboottravelplanner.domain.entity.User;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.framework.auth.AuthSession;

@StyleSheet("context://green-explorer-motion-v3.css")
public class MainLayout extends AppLayout implements BeforeEnterObserver {
    private final AuthSession authSession;

    public MainLayout(AuthSession authSession) {
        this.authSession = authSession;
        addClassName("ge-app-layout");
        setPrimarySection(Section.NAVBAR);
        buildNavbar();
        buildDrawer();
    }

    private void buildNavbar() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.addClassName("ge-drawer-toggle");

        H2 brand = new H2("Green Explorer");
        brand.addClassName("ge-navbar-brand");
        Span workspace = new Span("TRAVEL STUDIO");
        workspace.addClassName("ge-navbar-kicker");
        HorizontalLayout brandGroup = new HorizontalLayout(brand, workspace);
        brandGroup.addClassName("ge-navbar-brand-group");
        brandGroup.setAlignItems(Alignment.CENTER);
        brandGroup.setSpacing(true);

        Avatar avatar = new Avatar();
        avatar.addClassName("ge-navbar-avatar");
        try {
            User user = authSession.requireUser();
            avatar.setName(user.fullName());
        } catch (DomainException ignored) {
            avatar.setName("Explorer");
        }

        Button logout = new Button("Sign out", event -> {
            authSession.logout();
            UI.getCurrent().navigate(LoginView.class);
        });
        logout.addClassName("ge-logout-button");
        logout.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        addToNavbar(toggle, brandGroup, avatar, logout);
    }

    private void buildDrawer() {
        VerticalLayout drawer = new VerticalLayout();
        drawer.addClassName("ge-drawer-content");
        drawer.setSizeFull();
        drawer.setPadding(true);
        drawer.setSpacing(true);

        Span label = new Span("YOUR WORKSPACE");
        label.addClassName("ge-drawer-eyebrow");
        Div divider = new Div();
        divider.addClassName("ge-drawer-divider");

        RouterLink dashboard = new RouterLink("Overview & journeys", TripView.class);
        dashboard.addClassName("ge-drawer-link");
        RouterLink profile = new RouterLink("Profile & security", ProfileView.class);
        profile.addClassName("ge-drawer-link");
        Span comingTitle = new Span("MORE TO EXPLORE");
        comingTitle.addClassNames("ge-drawer-eyebrow", "ge-drawer-section-gap");
        RouterLink calendar = new RouterLink("Travel calendar", TravelCalendarView.class);
        calendar.addClassName("ge-drawer-link");
        RouterLink budget = new RouterLink("Budget studio", BudgetView.class);
        budget.addClassName("ge-drawer-link");
        RouterLink packing = new RouterLink("Packing checklist", PackingView.class);
        packing.addClassName("ge-drawer-link");
        Div spacer = new Div();
        spacer.addClassName("ge-drawer-spacer");
        Span footer = new Span("PLAN THOUGHTFULLY. TRAVEL LIGHTLY.");
        footer.addClassName("ge-drawer-footer");
        drawer.add(label, divider, dashboard, profile);
        try {
            if (authSession.isAdmin()) {
                Span adminTitle = new Span("ADMINISTRATION");
                adminTitle.addClassNames("ge-drawer-eyebrow", "ge-drawer-section-gap");
                RouterLink users = new RouterLink("User management", UsersView.class);
                users.addClassName("ge-drawer-link");
                drawer.add(adminTitle, users);
            }
        } catch (DomainException ignored) { /* no admin link without a verified role */ }
        drawer.add(comingTitle, calendar, budget, packing, spacer, footer);
        addToDrawer(drawer);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        try {
            if (authSession.currentUser().isEmpty()) event.forwardTo(LoginView.class);
        } catch (DomainException exception) {
            event.forwardTo(LoginView.class);
        }
    }
}
