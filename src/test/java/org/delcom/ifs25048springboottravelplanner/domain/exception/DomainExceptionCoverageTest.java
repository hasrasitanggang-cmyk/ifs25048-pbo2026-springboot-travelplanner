package org.delcom.ifs25048springboottravelplanner.domain.exception;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DomainExceptionCoverageTest {
    @Test
    void entityNotFoundRetainsMessageAndCause() {
        Throwable cause = new IllegalStateException("test cause");
        EntityNotFoundException error = new EntityNotFoundException("Trip not found", cause);
        assertEquals("Trip not found", error.getMessage());
        assertSame(cause, error.getCause());
    }
}
