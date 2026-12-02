package org.delcom.ifs25048springboottravelplanner.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.framework.auth.AuthSession;

@Route("login")
@PageTitle("Sign in | Green Explorer")
@StyleSheet("context://green-explorer-motion-v3.css")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {
    private final AuthSession authSession;
    private final TextField username = new TextField("Username");
    private final PasswordField password = new PasswordField("Password");
    private final Button signIn = new Button("Sign in to your studio");

    public LoginView(AuthSession authSession) {
        this.authSession = authSession;
        addClassName("ge-auth-page");
        setSizeFull();
        setPadding(false);
        setSpacing(false);

        Div visual = buildVisual();
        VerticalLayout panel = buildForm();
        HorizontalLayout shell = new HorizontalLayout(visual, panel);
        shell.addClassName("ge-auth-shell");
        shell.setSizeFull();
        shell.setPadding(false);
        shell.setSpacing(false);
        shell.setAlignItems(Alignment.STRETCH);
        add(shell);
    }

    private Div buildVisual() {
        Div visual = new Div();
        visual.addClassName("ge-auth-visual");
        Div content = new Div();
        content.addClassName("ge-auth-visual-content");
        Span brand = new Span("GREEN EXPLORER");
        brand.addClassName("ge-auth-brand");
        Span eyebrow = new Span("YOUR PERSONAL TRAVEL STUDIO");
        eyebrow.addClassName("ge-auth-eyebrow");
        H1 title = new H1("A little more wonder.\nA lot more meaning.");
        title.addClassName("ge-auth-hero-title");
        Paragraph copy = new Paragraph("A thoughtful space for the journeys you dream up, shape, and remember.");
        copy.addClassName("ge-auth-hero-copy");
        Div feature = new Div();
        feature.addClassName("ge-auth-feature");
        feature.add(new Span("01  /  PLAN WITH INTENTION"));
        feature.add(new Span("02  /  EXPLORE AT YOUR PACE"));
        feature.add(new Span("03  /  KEEP THE MEMORIES"));
        content.add(brand, eyebrow, title, copy, feature);
        visual.add(content);
        return visual;
    }

    private VerticalLayout buildForm() {
        VerticalLayout panel = new VerticalLayout();
        panel.addClassName("ge-auth-panel");
        panel.setPadding(true);
        panel.setSpacing(false);
        panel.setAlignItems(Alignment.CENTER);
        panel.setJustifyContentMode(JustifyContentMode.CENTER);

        VerticalLayout form = new VerticalLayout();
        form.addClassName("ge-auth-form");
        form.setPadding(false);
        form.setSpacing(true);
        form.setWidthFull();
        form.setMaxWidth("440px");

        Span eyebrow = new Span("WELCOME BACK");
        eyebrow.addClassName("ge-form-eyebrow");
        H2 title = new H2("Your next chapter awaits.");
        title.addClassName("ge-form-title");
        Paragraph description = new Paragraph("Sign in to pick up where your travel ideas left off.");
        description.addClassName("ge-form-copy");

        username.setId("login-username");
        username.setPlaceholder("e.g. sara.explorer");
        username.setRequiredIndicatorVisible(true);
        username.setClearButtonVisible(true);
        username.setWidthFull();
        username.addClassName("ge-input");

        password.setId("login-password");
        password.setPlaceholder("Enter your password");
        password.setRequiredIndicatorVisible(true);
        password.setRevealButtonVisible(true);
        password.setWidthFull();
        password.addClassName("ge-input");

        signIn.setId("login-submit");
        signIn.addClassName("ge-primary-button");
        signIn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        signIn.setWidthFull();
        signIn.addClickListener(event -> submitLogin());

        HorizontalLayout footer = new HorizontalLayout();
        footer.addClassName("ge-auth-footer");
        footer.setAlignItems(Alignment.CENTER);
        Span prompt = new Span("New to Green Explorer?");
        RouterLink register = new RouterLink("Create an account", RegisterView.class);
        register.addClassName("ge-text-link");
        footer.add(prompt, register);

        Span privacy = new Span("Your account and travel plans stay yours.");
        privacy.addClassName("ge-privacy-note");
        form.add(eyebrow, title, description, username, password, signIn, footer, privacy);
        panel.add(form);
        return panel;
    }

    private void submitLogin() {
        if (username.getValue().isBlank() || password.getValue().isBlank()) {
            Notification.show("Please enter your username and password.");
            return;
        }
        signIn.setEnabled(false);
        signIn.setText("Signing you in...");
        try {
            authSession.login(username.getValue(), password.getValue());
            UI.getCurrent().navigate(TripView.class);
        } catch (DomainException | IllegalStateException exception) {
            String message = exception.getMessage();
            Notification.show(message == null || message.isBlank()
                    ? "Unable to sign in. Please check your details." : message);
        } finally {
            signIn.setEnabled(true);
            signIn.setText("Sign in to your studio");
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        try {
            if (authSession.isLoggedIn()) event.forwardTo(TripView.class);
        } catch (DomainException exception) {
            Notification.show("We couldn't verify your current session. Please refresh and try again.");
        }
    }
}
