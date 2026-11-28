package org.delcom.ifs25048springboottravelplanner.usecase;

import org.delcom.ifs25048springboottravelplanner.domain.PasswordHasher;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.delcom.ifs25048springboottravelplanner.domain.repository.IUserRepository;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Locale;

public final class AuthUseCase {
    private final IUserRepository users;
    private final PasswordHasher hasher;
    public AuthUseCase(IUserRepository users, PasswordHasher hasher) {
        this.users = Objects.requireNonNull(users);
        this.hasher = Objects.requireNonNull(hasher);
    }
    public User register(String username, String fullName, String password) throws DomainException {
        String name = normalizeUsername(username);
        String full = TripValidation.required(fullName, 200, "Full name");
        validatePassword(password);
        if (users.findByUsername(name).isPresent()) throw new ValidationException("Username already exists.");
        return users.save(new User(null, name, hasher.hash(password), full, Role.USER, null));
    }
    public User login(String username, String password) throws DomainException {
        String name = normalizeUsername(username);
        if (password == null || password.isBlank() || password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ValidationException("Invalid username or password.");
        User user = users.findByUsername(name).orElseThrow(() -> new ValidationException("Invalid username or password."));
        if (!hasher.verify(password, user.passwordHash())) throw new ValidationException("Invalid username or password.");
        return user;
    }
    public User ensureRootAdmin(String username, String password) throws DomainException {
        String name = normalizeUsername(username);
        var existing = users.findByUsername(name);
        if (existing.isPresent()) {
            if (existing.get().role() != Role.ADMIN) throw new ValidationException("Configured admin username already belongs to a normal user.");
            return existing.get();
        }
        validatePassword(password);
        return users.save(new User(null, name, hasher.hash(password), "Administrator", Role.ADMIN, null));
    }
    static String normalizeUsername(String username) throws ValidationException {
        String name = TripValidation.required(username, 100, "Username").toLowerCase(Locale.ROOT);
        if (!name.matches("[a-z0-9_.-]{3,100}")) throw new ValidationException("Username must be 3–100 characters (letters, numbers, _, ., -).");
        return name;
    }
    static void validatePassword(String password) throws ValidationException {
        if (password == null || password.isBlank() || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ValidationException("Password must contain at least 8 characters and at most 72 UTF-8 bytes.");
    }
}
