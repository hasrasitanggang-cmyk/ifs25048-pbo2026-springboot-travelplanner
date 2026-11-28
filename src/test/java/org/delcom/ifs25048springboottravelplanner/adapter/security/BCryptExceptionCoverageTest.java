package org.delcom.ifs25048springboottravelplanner.adapter.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BCryptExceptionCoverageTest {
    @Test void encoderExceptionFailsClosed() {
        // Simulate malformed encoded input without changing production code.
        try (var encoders = mockConstruction(BCryptPasswordEncoder.class, (encoder, context) -> {
            when(encoder.matches("password123", "malformed-hash"))
                    .thenThrow(new IllegalArgumentException("invalid encoded password"));
        })) {
            var hasher = new BCryptPasswordHasher();
            assertFalse(hasher.verify("password123", "malformed-hash"));
            assertEquals(1, encoders.constructed().size());
            verify(encoders.constructed().get(0)).matches("password123", "malformed-hash");
        }
    }
}
