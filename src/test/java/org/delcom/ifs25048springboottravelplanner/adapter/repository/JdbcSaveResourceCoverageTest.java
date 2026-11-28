package org.delcom.ifs25048springboottravelplanner.adapter.repository;

import org.delcom.ifs25048springboottravelplanner.domain.entity.Role;
import org.delcom.ifs25048springboottravelplanner.domain.entity.User;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.junit.jupiter.api.Test;
import javax.sql.DataSource;
import java.sql.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class JdbcSaveResourceCoverageTest {
    private User user(Long id) { return new User(id,"alice","hash","Alice",Role.USER,null); }

    @Test void insertReturnsGeneratedIdAndClosesAllResources() throws Exception {
        var ds = mock(DataSource.class);
        var c = mock(Connection.class);
        var p = mock(PreparedStatement.class);
        var keys = mock(ResultSet.class);
        when(ds.getConnection()).thenReturn(c);
        when(c.prepareStatement(anyString(), any(String[].class))).thenReturn(p);
        when(p.executeUpdate()).thenReturn(1);
        when(p.getGeneratedKeys()).thenReturn(keys);
        when(keys.next()).thenReturn(true);
        when(keys.getLong(1)).thenReturn(42L);
        var saved = new JdbcUserRepository(ds).save(user(null));
        assertEquals(user(42L), saved);
        var order = inOrder(keys,p,c);
        order.verify(keys).close(); order.verify(p).close(); order.verify(c).close();
    }

    @Test void updateReturnsOriginalUserAndClosesResources() throws Exception {
        var ds = mock(DataSource.class);
        var c = mock(Connection.class);
        var p = mock(PreparedStatement.class);
        when(ds.getConnection()).thenReturn(c);
        when(c.prepareStatement(anyString())).thenReturn(p);
        when(p.executeUpdate()).thenReturn(1);
        var original = user(42L);
        assertSame(original, new JdbcUserRepository(ds).save(original));
        verify(p).setLong(6,42L);
        verify(p,never()).getGeneratedKeys();
        var order = inOrder(p,c);
        order.verify(p).close(); order.verify(c).close();
    }

    @Test void closeFailureStillPreventsSuccessfulReturn() throws Exception {
        var ds = mock(DataSource.class);
        var c = mock(Connection.class);
        var p = mock(PreparedStatement.class);
        when(ds.getConnection()).thenReturn(c);
        when(c.prepareStatement(anyString())).thenReturn(p);
        when(p.executeUpdate()).thenReturn(1);
        var failure = new SQLException("close failed", "08006");
        doThrow(failure).when(p).close();
        var ex = assertThrows(DomainException.class,
                () -> new JdbcUserRepository(ds).save(user(42L)));
        assertSame(failure,ex.getCause());
        verify(c).close();
    }
}
