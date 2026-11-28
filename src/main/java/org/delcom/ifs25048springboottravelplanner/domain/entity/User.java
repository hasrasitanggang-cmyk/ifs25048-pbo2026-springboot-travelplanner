package org.delcom.ifs25048springboottravelplanner.domain.entity;

public record User(Long id, String username, String passwordHash,
                   String fullName, Role role, String photoPath) {
    public User withId(Long newId) {
        return new User(newId, username, passwordHash, fullName, role, photoPath);
    }

    // Never expose a password hash in logs or debugging output.
    @Override
    public String toString() {
        return "User[id=" + id + ", username=" + username + ", role=" + role + "]";
    }
}
