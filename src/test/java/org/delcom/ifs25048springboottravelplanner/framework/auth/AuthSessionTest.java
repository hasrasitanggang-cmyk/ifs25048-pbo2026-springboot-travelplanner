package org.delcom.ifs25048springboottravelplanner.framework.auth;

import org.delcom.ifs25048springboottravelplanner.adapter.repository.UserRepository;
import org.delcom.ifs25048springboottravelplanner.domain.PasswordHasher;
import org.delcom.ifs25048springboottravelplanner.domain.entity.Role;
import org.delcom.ifs25048springboottravelplanner.domain.entity.User;
import org.delcom.ifs25048springboottravelplanner.domain.exception.ValidationException;
import org.delcom.ifs25048springboottravelplanner.usecase.AuthUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import static org.junit.jupiter.api.Assertions.*;

class AuthSessionTest {
    private UserRepository users;
    private AuthUseCase auth;
    private AuthSession session;
    private MockHttpServletRequest request;

    @BeforeEach void setup() throws Exception {
        users = new UserRepository();
        PasswordHasher hasher = new PasswordHasher() {
            public String hash(String raw) { return "test:" + raw; }
            public boolean verify(String raw, String stored) { return ("test:" + raw).equals(stored); }
        };
        auth = new AuthUseCase(users, hasher);
        auth.register("explorer", "Explorer", "test-password");
        session = new AuthSession(auth, users);
        request = new MockHttpServletRequest();
    }

    @Test void successfulLoginRotatesSessionAndKeepsIdentity() throws Exception {
        String oldId = request.getSession(true).getId();
        User user = session.login(request, "explorer", "test-password");
        assertNotEquals(oldId, request.getSession(false).getId());
        assertEquals(user.id(), session.currentUser(request).orElseThrow().id());
        assertEquals(Role.USER, session.currentUser(request).orElseThrow().role());
    }

    @Test void failedLoginDoesNotCreateIdentity() {
        assertThrows(ValidationException.class, () -> session.login(request, "explorer", "wrong-password"));
        assertNull(request.getSession(false));
    }

    @Test void deletedUserCannotKeepAuthenticatedSession() throws Exception {
        User user = session.login(request, "explorer", "test-password");
        users.deleteById(user.id());
        assertTrue(session.currentUser(request).isEmpty());
    }

    @Test void logoutInvalidatesSessionAndOtherRequestHasNoIdentity() throws Exception {
        session.login(request, "explorer", "test-password");
        assertTrue(session.currentUser(new MockHttpServletRequest()).isEmpty());
        session.logout(request);
        assertTrue(session.currentUser(request).isEmpty());
    }
}
