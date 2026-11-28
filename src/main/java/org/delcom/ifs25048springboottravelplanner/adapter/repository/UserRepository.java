package org.delcom.ifs25048springboottravelplanner.adapter.repository;

import org.delcom.ifs25048springboottravelplanner.domain.entity.User;
import org.delcom.ifs25048springboottravelplanner.domain.exception.ValidationException;
import org.delcom.ifs25048springboottravelplanner.domain.repository.IUserRepository;
import java.util.Objects;
import java.util.Optional;

public final class UserRepository extends InMemoryRepository<User, Long>
        implements IUserRepository {
    private long sequence;

    @Override protected Long idOf(User user) { return user.id(); }
    @Override protected Long nextId() { return ++sequence; }
    @Override protected User withId(User user, Long id) { return user.withId(id); }

    @Override
    public Optional<User> findByUsername(String username) {
        return findAll().stream()
                .filter(user -> Objects.equals(user.username(), username))
                .findFirst();
    }

    @Override
    protected void validateSave(User user) throws ValidationException {
        if (user.username() == null || user.username().isBlank()) {
            throw new ValidationException("Username is required.");
        }
        Optional<User> existing = findByUsername(user.username());
        if (existing.isPresent() && !Objects.equals(existing.get().id(), user.id())) {
            throw new ValidationException("Username already exists.");
        }
    }
}
