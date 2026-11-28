package org.delcom.ifs25048springboottravelplanner.adapter.repository;

import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.delcom.ifs25048springboottravelplanner.domain.repository.IUserRepository;
import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

public final class JdbcUserRepository implements IUserRepository {
    private final DataSource dataSource;
    public JdbcUserRepository(DataSource dataSource) { this.dataSource = Objects.requireNonNull(dataSource); }

    @Override public User save(User user) throws DomainException {
        if (user == null || user.username() == null || user.username().isBlank())
            throw new ValidationException("Username is required.");
        boolean insert = user.id() == null;
        String sql = insert ? "INSERT INTO users(username,password_hash,full_name,role,photo_path) VALUES (?,?,?,?,?)"
                : "UPDATE users SET username=?,password_hash=?,full_name=?,role=?,photo_path=? WHERE id=?";
        User saved;
        try (var c = dataSource.getConnection();
             var p = insert ? c.prepareStatement(sql, new String[]{"id"}) : c.prepareStatement(sql)) {
            p.setString(1, user.username()); p.setString(2, user.passwordHash());
            p.setString(3, user.fullName()); p.setString(4, user.role().name()); p.setString(5, user.photoPath());
            if (!insert) p.setLong(6, user.id());
            if (p.executeUpdate() != 1) throw new EntityNotFoundException("User not found: " + user.id());
            if (insert) {
                try (var keys = p.getGeneratedKeys()) {
                    if (!keys.next()) throw new DomainException("Database did not return a user ID.");
                    saved = user.withId(keys.getLong(1));
                }
            } else {
                saved = user;
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) throw new ValidationException("Username already exists.", e);
            throw new DomainException("Unable to save user.", e);
        }
        return saved;
    }
    @Override public Optional<User> findById(Long id) throws DomainException {
        if (id == null) return Optional.empty();
        return query("SELECT * FROM users WHERE id=?", id).stream().findFirst();
    }
    @Override public Optional<User> findByUsername(String username) throws DomainException {
        if (username == null) return Optional.empty();
        return query("SELECT * FROM users WHERE username=?", username).stream().findFirst();
    }
    @Override public List<User> findAll() throws DomainException {
        return query("SELECT * FROM users ORDER BY id");
    }
    private List<User> query(String sql, Object... args) throws DomainException {
        try (var c = dataSource.getConnection(); var p = c.prepareStatement(sql)) {
            for (int i=0;i<args.length;i++) p.setObject(i+1,args[i]);
            try (var r = p.executeQuery()) {
                List<User> users = new ArrayList<>();
                while (r.next()) users.add(new User(r.getLong("id"), r.getString("username"),
                        r.getString("password_hash"), r.getString("full_name"), Role.valueOf(r.getString("role")),
                        r.getString("photo_path")));
                return List.copyOf(users);
            }
        } catch (SQLException e) { throw new DomainException("Unable to read users.", e); }
    }
    @Override public void deleteById(Long id) throws DomainException {
        if (id == null) throw new EntityNotFoundException("User not found.");
        try (var c = dataSource.getConnection(); var p = c.prepareStatement("DELETE FROM users WHERE id=?")) {
            p.setLong(1,id);
            if (p.executeUpdate() == 0) throw new EntityNotFoundException("User not found: " + id);
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) throw new ValidationException("User still owns trips.", e);
            throw new DomainException("Unable to delete user.", e);
        }
    }
}
