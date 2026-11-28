package org.delcom.ifs25048springboottravelplanner.adapter.repository;

import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.junit.jupiter.api.Test;
import javax.sql.DataSource;
import java.io.InputStream;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SchemaResourceCoverageTest {
    @Test void missingResourceIsRejectedBeforeDatabaseConnection() {
        var ds = mock(DataSource.class);
        var ex = assertThrows(DomainException.class,
                () -> new SchemaInitializer(ds).initialize(null));
        assertEquals("Database schema resource not found.", ex.getMessage());
        verifyNoInteractions(ds);
    }

    @Test void unreadableResourceIsWrappedAndClosed() {
        var ds = mock(DataSource.class);
        var cause = new IOException("read failure");
        var closed = new java.util.concurrent.atomic.AtomicBoolean();
        InputStream schema = new InputStream() {
            @Override public int read() throws IOException { throw cause; }
            @Override public void close() { closed.set(true); }
        };
        var ex = assertThrows(DomainException.class,
                () -> new SchemaInitializer(ds).initialize(schema));
        assertEquals("Unable to initialize database schema.", ex.getMessage());
        assertSame(cause, ex.getCause());
        assertTrue(closed.get());
        verifyNoInteractions(ds);
    }
}
