package org.delcom.ifs25048springboottravelplanner.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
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
import org.delcom.ifs25048springboottravelplanner.usecase.AuthUseCase;

@Route("register")
@PageTitle("Create account | Green Explorer")
@StyleSheet("context://green-explorer-motion-v3.css")
public class RegisterView extends VerticalLayout implements BeforeEnterObserver {
    private final AuthUseCase authUseCase;
    private final AuthSession authSession;
    private final TextField fullName = new TextField("Full name");
    private final TextField username = new TextField("Username");
    private final PasswordField password = new PasswordField("Password");
    private final PasswordField confirmPassword = new PasswordField("Confirm password");
    private final Button createAccount = new Button("Create my account");

    public RegisterView(AuthUseCase authUseCase, AuthSession authSession) {
        this.authUseCase = authUseCase;
        this.authSession = authSession;
        addClassName("ge-auth-page");
        setSizeFull();
        setPadding(false);
        setSpacing(false);

        Div visual = new Div();
        visual.addClassNames("ge-auth-visual", "ge-auth-visual-register");
        Div content = new Div();
        content.addClassName("ge-auth-visual-content");
        Span brand = new Span("GREEN EXPLORER");
        brand.addClassName("ge-auth-brand");
        Span eyebrow = new Span("A FRESH PAGE, A NEW PLACE");
        eyebrow.addClassName("ge-auth-eyebrow");
        H2 title = new H2("Make room for\nthe unexpected.");
        title.addClassName("ge-auth-hero-title");
        Paragraph copy = new Paragraph("Build a travel space that feels like yours. Start with one idea and let the journey take shape.");
        copy.addClassName("ge-auth-hero-copy");
        Span note = new Span("GOOD TRIPS BEGIN WITH A SINGLE STEP.");
        note.addClassName("ge-auth-side-note");
        content.add(brand, eyebrow, title, copy, note);
        visual.add(content);

        VerticalLayout panel = buildForm();
        HorizontalLayout shell = new HorizontalLayout(visual, panel);
        shell.addClassName("ge-auth-shell");
        shell.setSizeFull();
        shell.setPadding(false);
        shell.setSpacing(false);
        shell.setAlignItems(Alignment.STRETCH);
        add(shell);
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
        form.setMaxWidth("460px");

        Span eyebrow = new Span("JOIN THE EXPLORERS");
        eyebrow.addClassName("ge-form-eyebrow");
        H2 title = new H2("Create your account.");
        title.addClassName("ge-form-title");
        Paragraph copy = new Paragraph("A personal home for your travel plans, ideas, and next adventures.");
        copy.addClassName("ge-form-copy");

        fullName.setId("register-full-name");
        fullName.setPlaceholder("Your name");
        fullName.setMaxLength(200);
        fullName.setRequiredIndicatorVisible(true);
        fullName.setWidthFull();
        fullName.addClassName("ge-input");

        username.setId("register-username");
        username.setPlaceholder("Choose a username");
        username.setHelperText("3-100 characters: letters, numbers, _, . or -");
        username.setMaxLength(100);
        username.setRequiredIndicatorVisible(true);
        username.setWidthFull();
        username.addClassName("ge-input");

        password.setId("register-password");
        password.setPlaceholder("At least 8 characters");
        password.setRevealButtonVisible(true);
        password.setRequiredIndicatorVisible(true);
        password.setWidthFull();
        password.addClassName("ge-input");

        confirmPassword.setId("register-confirm-password");
        confirmPassword.setPlaceholder("Enter the password again");
        confirmPassword.setRevealButtonVisible(true);
        confirmPassword.setRequiredIndicatorVisible(true);
        confirmPassword.setWidthFull();
        confirmPassword.addClassName("ge-input");

        createAccount.setId("register-submit");
        createAccount.addClassName("ge-primary-button");
        createAccount.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        createAccount.setWidthFull();
        createAccount.addClickListener(event -> submitRegistration());

        HorizontalLayout footer = new HorizontalLayout();
        footer.addClassName("ge-auth-footer");
        footer.setAlignItems(Alignment.CENTER);
        Span prompt = new Span("Already have an account?");
        RouterLink login = new RouterLink("Sign in", LoginView.class);
        login.addClassName("ge-text-link");
        footer.add(prompt, login);

        Span privacy = new Span("Your account details are private and protected.");
        privacy.addClassName("ge-privacy-note");
        form.add(eyebrow, title, copy, fullName, username, password, confirmPassword, createAccount, footer, privacy);
        panel.add(form);
        return panel;
    }

    private void submitRegistration() {
        if (fullName.getValue().isBlank() || username.getValue().isBlank()
                || password.getValue().isBlank() || confirmPassword.getValue().isBlank()) {
            Notification.show("Please complete all fields.");
            return;
        }
        if (!password.getValue().equals(confirmPassword.getValue())) {
            Notification.show("The passwords do not match.");
            confirmPassword.focus();
            return;
        }
        createAccount.setEnabled(false);
        createAccount.setText("Creating your account...");
        try {
            authUseCase.register(username.getValue(), fullName.getValue(), password.getValue());
            authSession.login(username.getValue(), password.getValue());
            Notification.show("Welcome to Green Explorer. Your account is ready!");
            UI.getCurrent().navigate(TripView.class);
        } catch (DomainException | IllegalStateException exception) {
            String message = exception.getMessage();
            Notification.show(message == null || message.isBlank()
                    ? "We couldn't create your account. Please try again." : message);
        } finally {
            createAccount.setEnabled(true);
            createAccount.setText("Create my account");
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        try {
            if (authSession.isLoggedIn()) event.forwardTo(TripView.class);
        } catch (DomainException ignored) {
            event.forwardTo(LoginView.class);
        }
    }
}
