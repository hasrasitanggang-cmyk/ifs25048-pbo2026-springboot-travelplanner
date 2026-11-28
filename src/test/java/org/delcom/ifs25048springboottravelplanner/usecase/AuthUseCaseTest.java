package org.delcom.ifs25048springboottravelplanner.usecase;

import org.delcom.ifs25048springboottravelplanner.adapter.repository.UserRepository;
import org.delcom.ifs25048springboottravelplanner.domain.PasswordHasher;
import org.delcom.ifs25048springboottravelplanner.domain.entity.Role;
import org.delcom.ifs25048springboottravelplanner.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AuthUseCaseTest {
    static final PasswordHasher FAKE = new PasswordHasher() {
        public String hash(String raw) { return "test-only:" + raw; }
        public boolean verify(String raw, String hash) { return hash(raw).equals(hash); }
    };
    private final AuthUseCase auth = new AuthUseCase(new UserRepository(), FAKE);
    @Test void registerAndLogin() throws Exception {
        var user = auth.register("Traveler", "Traveler One", "password123");
        assertEquals(Role.USER, user.role());
        assertEquals("traveler", user.username());
        assertEquals(user, auth.login(" TRAVELER ", "password123"));
    }
    @Test void rejectInvalidAndDuplicate() throws Exception {
        assertThrows(ValidationException.class, () -> auth.register("x", "Name", "password123"));
        assertThrows(ValidationException.class, () -> auth.register("alice", "Name", "short"));
        auth.register("alice", "Name", "password123");
        assertThrows(ValidationException.class, () -> auth.register("ALICE", "Other", "password123"));
        assertThrows(ValidationException.class, () -> auth.login("alice", "wrong"));
        assertThrows(ValidationException.class, () -> auth.login("unknown", "password123"));
    }
    @Test void adminCreationIsIdempotentAndCannotPromoteUser() throws Exception {
        var admin = auth.ensureRootAdmin("admin", "password123");
        assertEquals(Role.ADMIN, admin.role());
        assertEquals(admin, auth.ensureRootAdmin("admin", "otherpassword"));
        auth.register("alice", "Alice", "password123");
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin("alice", "password123"));
    }
}
