package org.delcom.ifs25048springboottravelplanner.adapter.security;

import org.delcom.ifs25048springboottravelplanner.domain.PasswordHasher;
import org.delcom.ifs25048springboottravelplanner.domain.exception.ValidationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.nio.charset.StandardCharsets;

public final class BCryptPasswordHasher implements PasswordHasher {
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);

    @Override
    public String hash(String rawPassword) throws ValidationException {
        if (!valid(rawPassword)) throw new ValidationException("Invalid password (maximum 72 UTF-8 bytes).");
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean verify(String rawPassword, String passwordHash) {
        if (!valid(rawPassword) || passwordHash == null || passwordHash.isBlank()) return false;
        try { return encoder.matches(rawPassword, passwordHash); }
        catch (IllegalArgumentException ex) { return false; }
    }

    private boolean valid(String value) {
        return value != null && !value.isBlank() && value.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
