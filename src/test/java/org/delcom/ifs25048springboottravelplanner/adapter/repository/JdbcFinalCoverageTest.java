package org.delcom.ifs25048springboottravelplanner.adapter.repository;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.junit.jupiter.api.Test;
import javax.sql.DataSource;
import java.sql.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class JdbcFinalCoverageTest {
    private User user(Long id) {return new User(id,"alice","hash","Alice",Role.USER,null);}
    private Trip trip(Long id) {var d=LocalDate.of(2027,1,1);return new Trip(id,1L,"Bali",d,d,TravelStyle.BUDGET,"Summary","Hari 1: Explore",BigDecimal.TEN,"Water","Tips",null,Instant.EPOCH,Instant.EPOCH);}
    @Test void insertAndUpdateSqlFailuresCloseResources() throws Exception {
        var ds=mock(DataSource.class); var c=mock(Connection.class);var p=mock(PreparedStatement.class);
        when(ds.getConnection()).thenReturn(c);
        when(c.prepareStatement(anyString(),any(String[].class))).thenReturn(p);
        when(c.prepareStatement(anyString())).thenReturn(p);
        var cause=new SQLException("write failed","08006"); when(p.executeUpdate()).thenThrow(cause);
        var users=new JdbcUserRepository(ds);var trips=new JdbcTripRepository(ds);
        for(Long id:java.util.Arrays.asList(null,1L)) {
            assertSame(cause,assertThrows(DomainException.class,()->users.save(user(id))).getCause());
            assertSame(cause,assertThrows(DomainException.class,()->trips.save(trip(id))).getCause());
        }
        verify(p,times(4)).close();verify(c,times(4)).close();
    }
    @Test void updateDuplicateAndForeignKeyErrorsAreMapped() throws Exception {
        var ds=mock(DataSource.class);var c=mock(Connection.class);var p=mock(PreparedStatement.class);
        when(ds.getConnection()).thenReturn(c);when(c.prepareStatement(anyString())).thenReturn(p);
        var duplicate=new SQLException("duplicate","23505");var foreign=new SQLException("foreign key","23503");
        when(p.executeUpdate()).thenThrow(duplicate,foreign);
        var users=new JdbcUserRepository(ds);
        assertSame(duplicate,assertThrows(ValidationException.class,()->users.save(user(1L))).getCause());
        assertSame(foreign,assertThrows(ValidationException.class,()->users.deleteById(1L)).getCause());
        verify(p,times(2)).close();verify(c,times(2)).close();
    }
    @Test void statementCloseFailurePreservesPrimarySqlException() throws Exception {
        var ds=mock(DataSource.class);var c=mock(Connection.class);var p=mock(PreparedStatement.class);
        when(ds.getConnection()).thenReturn(c);when(c.prepareStatement(anyString())).thenReturn(p);
        var primary=new SQLException("primary","08006");var close=new SQLException("close failed");
        when(p.executeUpdate()).thenThrow(primary);doThrow(close).when(p).close();
        var ex=assertThrows(DomainException.class,()->new JdbcUserRepository(ds).save(user(1L)));
        assertSame(primary,ex.getCause()); assertArrayEquals(new Throwable[]{close},primary.getSuppressed());verify(c).close();
    }
}
