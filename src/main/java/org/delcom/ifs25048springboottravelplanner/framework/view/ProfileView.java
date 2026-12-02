package org.delcom.ifs25048springboottravelplanner.framework.view;

import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25048springboottravelplanner.domain.entity.User;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.framework.auth.AuthSession;
import org.delcom.ifs25048springboottravelplanner.usecase.UserUseCase;

@Route(value = "profile", layout = MainLayout.class)
@PageTitle("My profile | Green Explorer")
@StyleSheet("context://green-explorer-motion-v3.css")
public class ProfileView extends VerticalLayout {
    private final AuthSession authSession;
    private final UserUseCase userUseCase;
    private final TextField fullName = new TextField("Full name");
    private final TextField username = new TextField("Username");
    private final TextField role = new TextField("Account role");
    private final PasswordField currentPassword = new PasswordField("Current password");
    private final PasswordField newPassword = new PasswordField("New password");
    private final PasswordField confirmPassword = new PasswordField("Confirm new password");
    private User loadedUser;
    private final org.delcom.ifs25048springboottravelplanner.framework.media.ImageManager images;
    private final Div photoSlot = new Div();

    public ProfileView(AuthSession authSession, UserUseCase userUseCase, org.delcom.ifs25048springboottravelplanner.framework.media.ImageManager images) {
        this.authSession = authSession;
        this.userUseCase = userUseCase; this.images = images;
        addClassName("ge-profile-page");
        setWidthFull();
        setPadding(true);
        setSpacing(true);
        setMaxWidth("1100px");
        getStyle().set("margin", "0 auto");
        buildPage();
        loadProfile();
    }

    private void buildPage() {
        Span eyebrow = new Span("YOUR ACCOUNT");
        eyebrow.addClassName("ge-form-eyebrow");
        H1 title = new H1("A space that feels like yours.");
        title.addClassName("ge-profile-title");
        Paragraph subtitle = new Paragraph("Keep your explorer details current and your account protected.");
        subtitle.addClassName("ge-profile-subtitle");
        add(eyebrow, title, subtitle);

        Div profileCard = new Div();
        profileCard.addClassName("ge-profile-card");
        profileCard.setWidthFull();
        VerticalLayout profileContent = new VerticalLayout();
        profileContent.setPadding(true);
        profileContent.setSpacing(true);
        HorizontalLayout identity = new HorizontalLayout();
        identity.addClassName("ge-profile-identity");
        identity.setAlignItems(Alignment.CENTER);
        Avatar avatar = new Avatar("Green Explorer");
        avatar.addClassName("ge-profile-avatar");
        VerticalLayout identityText = new VerticalLayout();
        identityText.setPadding(false);
        identityText.setSpacing(false);
        H3 identityTitle = new H3("Explorer profile");
        identityTitle.addClassName("ge-card-title");
        Span identityHint = new Span("Your name and account details");
        identityHint.addClassName("ge-muted-text");
        identityText.add(identityTitle, identityHint);
        photoSlot.add(avatar); identity.add(photoSlot, identityText);

        username.setReadOnly(true);
        role.setReadOnly(true);
        username.setWidthFull();
        role.setWidthFull();
        fullName.setWidthFull();
        username.addClassName("ge-input");
        role.addClassName("ge-input");
        fullName.addClassName("ge-input");

        Button saveProfile = new Button("Save profile", event -> saveProfile());
        saveProfile.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveProfile.addClassNames("ge-primary-button", "ge-inline-button");

        profileContent.add(identity, new Button("Profile photo",e -> managePhoto()), fullName, username, role, saveProfile);
        profileCard.add(profileContent);

        Div securityCard = new Div();
        securityCard.addClassName("ge-profile-card");
        securityCard.setWidthFull();
        VerticalLayout securityContent = new VerticalLayout();
        securityContent.setPadding(true);
        securityContent.setSpacing(true);
        Span securityEyebrow = new Span("ACCOUNT SECURITY");
        securityEyebrow.addClassName("ge-form-eyebrow");
        H3 securityTitle = new H3("Change your password");
        securityTitle.addClassName("ge-card-title");
        Paragraph securityCopy = new Paragraph("Use a unique password with at least 8 characters. Your password is stored as a BCrypt hash.");
        securityCopy.addClassName("ge-muted-text");
        for (PasswordField field : new PasswordField[]{currentPassword, newPassword, confirmPassword}) {
            field.setWidthFull();
            field.setRevealButtonVisible(true);
            field.addClassName("ge-input");
        }
        currentPassword.setId("profile-current-password");
        newPassword.setId("profile-new-password");
        confirmPassword.setId("profile-confirm-password");

        Button changePassword = new Button("Update password", event -> changePassword());
        changePassword.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        changePassword.addClassNames("ge-primary-button", "ge-inline-button");
        securityContent.add(securityEyebrow, securityTitle, securityCopy,
                currentPassword, newPassword, confirmPassword, changePassword);
        securityCard.add(securityContent);
        Div cards = new Div(profileCard, securityCard);
        cards.addClassName("ge-profile-grid");
        add(cards);
    }

    private void loadProfile() {
        try {
            Long userId = authSession.requireUserId();
            loadedUser = userUseCase.getProfile(userId);
            fullName.setValue(valueOrEmpty(loadedUser.fullName()));
            username.setValue(valueOrEmpty(loadedUser.username()));
            role.setValue(loadedUser.role().name());
            refreshPhoto();
        } catch (DomainException exception) {
            Notification.show(messageOr(exception, "Unable to load your profile."));
        }
    }

    private void refreshPhoto() {
        photoSlot.removeAll();
        try {
            String url=images.profile(authSession.requireUserId());
            if(url!=null) {
                var image=new com.vaadin.flow.component.html.Image(url,"Profile photo"); image.addClassName("ge-avatar-photo");
                Button preview=new Button(image,e -> {try {String fresh=images.profile(authSession.requireUserId()); if(fresh!=null) new ImagePreviewDialog("Profile photo",fresh).open();} catch(DomainException ex){Notification.show(ex.getMessage());}});
                preview.addClassName("ge-avatar-button"); preview.getElement().setAttribute("aria-label","View profile photo"); photoSlot.add(preview); return;
            }
        } catch(DomainException ignored) { }
        Avatar fallback=new Avatar(loadedUser.fullName()); fallback.addClassName("ge-profile-avatar"); photoSlot.add(fallback);
    }
    private void managePhoto() {
        try {
            User current=userUseCase.getProfile(authSession.requireUserId());
            new ImageUploadDialog("Profile photo",current.photoPath()!=null,
                (name,data) -> images.replaceProfile(authSession.requireUserId(),name,data),
                () -> images.removeProfile(authSession.requireUserId()),this::refreshPhoto).open();
        } catch(DomainException ex) {Notification.show(ex.getMessage());}
    }
    private void saveProfile() {
        if (loadedUser == null) return;
        try {
            loadedUser = userUseCase.updateProfile(
                    authSession.requireUserId(), fullName.getValue(), userUseCase.getProfile(authSession.requireUserId()).photoPath());
            Notification.show("Your profile has been updated.");
        } catch (DomainException exception) {
            Notification.show(messageOr(exception, "Unable to update your profile."));
        }
    }

    private void changePassword() {
        if (loadedUser == null) return;
        if (!newPassword.getValue().equals(confirmPassword.getValue())) {
            Notification.show("The new passwords do not match.");
            confirmPassword.focus();
            return;
        }
        try {
            userUseCase.changePassword(authSession.requireUserId(), currentPassword.getValue(), newPassword.getValue());
            currentPassword.clear();
            newPassword.clear();
            confirmPassword.clear();
            Notification.show("Your password has been changed.");
        } catch (DomainException exception) {
            Notification.show(messageOr(exception, "Unable to change your password."));
        }
    }

    private String valueOrEmpty(String value) { return value == null ? "" : value; }

    private String messageOr(Exception exception, String fallback) {
        String message = exception.getMessage();
        return message == null || message.isBlank() ? fallback : message;
    }
}
