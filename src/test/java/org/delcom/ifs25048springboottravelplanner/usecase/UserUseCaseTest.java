package org.delcom.ifs25048springboottravelplanner.usecase;

import org.delcom.ifs25048springboottravelplanner.adapter.repository.UserRepository;
import org.delcom.ifs25048springboottravelplanner.domain.entity.Role;
import org.delcom.ifs25048springboottravelplanner.domain.exception.ValidationException;
import org.delcom.ifs25048springboottravelplanner.domain.exception.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UserUseCaseTest {
    private final UserRepository repo = new UserRepository();
    private final AuthUseCase auth = new AuthUseCase(repo, AuthUseCaseTest.FAKE);
    private final UserUseCase users = new UserUseCase(repo, AuthUseCaseTest.FAKE);
    @Test void updateProfileAndPassword() throws Exception {
        var user = auth.register("alice", "Alice", "password123");
        var updated = users.updateProfile(user.id(), "Alice Explorer", "profile.png");
        assertEquals("Alice Explorer", updated.fullName());
        assertEquals(Role.USER, updated.role());
        assertEquals("profile.png", users.getProfile(user.id()).photoPath());
        assertThrows(ValidationException.class, () -> users.changePassword(user.id(), "wrong", "newpassword"));
        users.changePassword(user.id(), "password123", "newpassword");
        assertEquals(user.id(), auth.login("alice", "newpassword").id());
        assertThrows(ValidationException.class, () -> auth.login("alice", "password123"));
    }
    @Test void adminOnlyListingAndNoPasswordHashes() throws Exception {
        var user = auth.register("alice", "Alice", "password123");
        var admin = auth.ensureRootAdmin("admin", "password123");
        assertThrows(ValidationException.class, () -> users.listUsers(user.id()));
        assertEquals(2, users.listUsers(admin.id()).size());
        assertTrue(users.listUsers(admin.id()).stream().allMatch(u -> u.passwordHash() == null));
        assertThrows(EntityNotFoundException.class, () -> users.getProfile(999L));
    }
}
