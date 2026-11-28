package org.delcom.ifs25048springboottravelplanner.usecase;

import org.delcom.ifs25048springboottravelplanner.domain.PasswordHasher;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.delcom.ifs25048springboottravelplanner.domain.repository.IUserRepository;
import java.util.List;
import java.util.Objects;

public final class UserUseCase {
    private final IUserRepository users;
    private final PasswordHasher hasher;
    public UserUseCase(IUserRepository users, PasswordHasher hasher) {
        this.users = Objects.requireNonNull(users);
        this.hasher = Objects.requireNonNull(hasher);
    }
    public User getProfile(Long actorId) throws DomainException { return requireUser(users, actorId); }
    public User updateProfile(Long actorId, String fullName, String photoPath) throws DomainException {
        User u = getProfile(actorId);
        String full = TripValidation.required(fullName, 200, "Full name");
        if (photoPath != null && photoPath.length() > 500) throw new ValidationException("Photo path is too long.");
        return users.save(new User(u.id(), u.username(), u.passwordHash(), full, u.role(), photoPath));
    }
    public void changePassword(Long actorId, String oldPassword, String newPassword) throws DomainException {
        User u = getProfile(actorId);
        AuthUseCase.validatePassword(newPassword);
        if (oldPassword == null || oldPassword.isBlank() || oldPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
                || !hasher.verify(oldPassword, u.passwordHash())) throw new ValidationException("Incorrect current password.");
        users.save(new User(u.id(), u.username(), hasher.hash(newPassword), u.fullName(), u.role(), u.photoPath()));
    }
    public List<User> listUsers(Long actorId) throws DomainException {
        requireAdmin(users, actorId);
        return users.findAll().stream().map(u -> new User(u.id(), u.username(), null, u.fullName(), u.role(), u.photoPath())).toList();
    }
    static User requireUser(IUserRepository users, Long id) throws DomainException {
        if (id == null) throw new ValidationException("Authentication required.");
        return users.findById(id).orElseThrow(() -> new EntityNotFoundException("User not found."));
    }
    static void requireAdmin(IUserRepository users, Long id) throws DomainException {
        if (requireUser(users, id).role() != Role.ADMIN) throw new ValidationException("Administrator access required.");
    }
}
