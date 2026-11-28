package org.delcom.ifs25048springboottravelplanner.usecase;

import org.delcom.ifs25048springboottravelplanner.adapter.repository.UserRepository;
import org.delcom.ifs25048springboottravelplanner.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AuthUserCoverageTest {
    private final UserRepository repo = new UserRepository();
    private final AuthUseCase auth = new AuthUseCase(repo, AuthUseCaseTest.FAKE);
    private final UserUseCase users = new UserUseCase(repo, AuthUseCaseTest.FAKE);
    private static final String VALID = "testPassword123";
    private static final String TOO_LONG = "é".repeat(37);

    @Test void rejectsInvalidLoginPasswords() throws Exception {
        var user = auth.register("alice", "Alice", VALID);
        for (String raw : new String[]{null, " ", TOO_LONG}) {
            var error = assertThrows(ValidationException.class, () -> auth.login("alice", raw));
            assertEquals("Invalid username or password.", error.getMessage());
        }
        assertEquals(user.id(), auth.login("alice", VALID).id());
    }

    @Test void passwordValidationRejectsNullBlankAndUtf8Overflow() throws Exception {
        for (String raw : new String[]{null, "        ", "short", TOO_LONG}) {
            assertThrows(ValidationException.class, () -> auth.register("alice", "Alice", raw));
        }
        assertTrue(repo.findAll().isEmpty());
        assertDoesNotThrow(() -> AuthUseCase.validatePassword("é".repeat(36)));
    }

    @Test void profileAndPasswordValidationPreserveExistingAccount() throws Exception {
        var user = auth.register("alice", "Alice", VALID);
        var error = assertThrows(ValidationException.class,
                () -> users.updateProfile(user.id(), "Alice", "a".repeat(501)));
        assertEquals("Photo path is too long.", error.getMessage());
        for (String raw : new String[]{null, " ", TOO_LONG}) {
            var invalid = assertThrows(ValidationException.class,
                    () -> users.changePassword(user.id(), raw, "newPassword123"));
            assertEquals("Incorrect current password.", invalid.getMessage());
        }
        assertEquals(user, users.getProfile(user.id()));
        assertEquals(user.id(), auth.login("alice", VALID).id());
    }
}
