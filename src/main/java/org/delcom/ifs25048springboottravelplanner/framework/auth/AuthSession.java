package org.delcom.ifs25048springboottravelplanner.framework.auth;

import org.delcom.ifs25048springboottravelplanner.domain.entity.Role;
import org.delcom.ifs25048springboottravelplanner.domain.entity.User;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.domain.exception.ValidationException;
import org.delcom.ifs25048springboottravelplanner.domain.repository.IUserRepository;
import org.delcom.ifs25048springboottravelplanner.usecase.AuthUseCase;
import com.vaadin.flow.server.VaadinServletRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Objects;
import java.util.Optional;

/** Stateless bean: identity lives only in the current server-side HTTP session. */
public final class AuthSession {
    private static final String USER_ID = AuthSession.class.getName() + ".USER_ID";
    private final AuthUseCase auth;
    private final IUserRepository users;

    public AuthSession(AuthUseCase auth, IUserRepository users) {
        this.auth = Objects.requireNonNull(auth);
        this.users = Objects.requireNonNull(users);
    }

    public User login(String username, String password) throws DomainException {
        return login(requireRequest(), username, password);
    }

    User login(HttpServletRequest request, String username, String password) throws DomainException {
        User user = auth.login(username, password);
        HttpSession session = request.getSession(true);
        request.changeSessionId(); // prevent session fixation after authentication
        session.setAttribute(USER_ID, user.id());
        return user;
    }

    public Optional<User> currentUser() throws DomainException {
        VaadinServletRequest request = VaadinServletRequest.getCurrent();
        return request == null ? Optional.empty() : currentUser(request.getHttpServletRequest());
    }

    Optional<User> currentUser(HttpServletRequest request) throws DomainException {
        HttpSession session = request.getSession(false);
        if (session == null) return Optional.empty();
        Object identity;
        try { identity = session.getAttribute(USER_ID); }
        catch (IllegalStateException expired) { return Optional.empty(); }
        if (!(identity instanceof Long id)) return Optional.empty();
        Optional<User> user = users.findById(id);
        if (user.isEmpty()) {
            try { session.removeAttribute(USER_ID); }
            catch (IllegalStateException expired) { /* already invalidated */ }
        }
        return user;
    }

    public boolean isLoggedIn() throws DomainException { return currentUser().isPresent(); }

    public User requireUser() throws DomainException {
        return currentUser().orElseThrow(() -> new ValidationException("Please log in first."));
    }

    public Long requireUserId() throws DomainException { return requireUser().id(); }

    public boolean isAdmin() throws DomainException {
        return currentUser().map(user -> user.role() == Role.ADMIN).orElse(false);
    }

    public User requireAdmin() throws DomainException {
        User user = requireUser();
        if (user.role() != Role.ADMIN) throw new ValidationException("Administrator access required.");
        return user;
    }

    public void logout() { logout(requireRequest()); }

    void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            try { session.invalidate(); }
            catch (IllegalStateException expired) { /* already logged out */ }
        }
    }

    private HttpServletRequest requireRequest() {
        VaadinServletRequest request = VaadinServletRequest.getCurrent();
        if (request == null) throw new IllegalStateException("No active Vaadin HTTP request.");
        return request.getHttpServletRequest();
    }
}
