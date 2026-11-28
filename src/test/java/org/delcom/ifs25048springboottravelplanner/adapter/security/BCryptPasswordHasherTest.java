package org.delcom.ifs25048springboottravelplanner.adapter.security;

import org.delcom.ifs25048springboottravelplanner.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BCryptPasswordHasherTest {
    @Test void hashesAndVerifies() throws Exception {
        var hasher = new BCryptPasswordHasher();
        String password = "GreenExplorer2027!";
        String hashed = hasher.hash(password);
        assertNotEquals(password, hashed);
        assertTrue(hasher.verify(password, hashed));
        assertFalse(hasher.verify("incorrect", hashed));
    }
    @Test void randomSalt() throws Exception {
        var hasher = new BCryptPasswordHasher();
        assertNotEquals(hasher.hash("password123"), hasher.hash("password123"));
    }
    @Test void rejectsInvalidPasswordsAndHashes() {
        var hasher = new BCryptPasswordHasher();
        assertThrows(ValidationException.class, () -> hasher.hash(null));
        assertThrows(ValidationException.class, () -> hasher.hash(" "));
        assertThrows(ValidationException.class, () -> hasher.hash("é".repeat(37)));
        assertFalse(hasher.verify(null, "invalid"));
        assertFalse(hasher.verify("password123", null));
        assertFalse(hasher.verify("password123", "invalid"));
        assertFalse(hasher.verify("password123", " "));
        assertFalse(hasher.verify("x".repeat(73), "invalid"));
    }
}
