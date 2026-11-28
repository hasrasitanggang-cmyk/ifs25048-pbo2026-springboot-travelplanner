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

class JdbcFailureCoverageTest {
    private User user(Long id, String name) { return new User(id,name,"hash","Name",Role.USER,null); }
    private Trip trip() { var d=LocalDate.of(2027,1,1); var t=Instant.EPOCH; return new Trip(null,1L,"Bali",d,d,TravelStyle.BUDGET,"Summary","Hari 1: Explore",BigDecimal.TEN,"Water","Tips",null,t,t); }
    @Test void rejectsNullAndBlankInputs() throws Exception {
        var ds=mock(DataSource.class); var u=new JdbcUserRepository(ds); var t=new JdbcTripRepository(ds);
        assertThrows(ValidationException.class,()->u.save(null));
        assertThrows(ValidationException.class,()->u.save(user(null,null)));
        assertThrows(ValidationException.class,()->u.save(user(null,"  ")));
        assertThrows(ValidationException.class,()->t.save(null));
        assertTrue(u.findById(null).isEmpty()); assertTrue(u.findByUsername(null).isEmpty());
        assertTrue(t.findById(null).isEmpty());
        assertThrows(EntityNotFoundException.class,()->u.deleteById(null));
        assertThrows(EntityNotFoundException.class,()->t.deleteById(null));
        verifyNoInteractions(ds);
    }
    @Test void wrapsDatabaseConnectionFailures() throws Exception {
        var ds=mock(DataSource.class); var cause=new SQLException("offline","08006");
        when(ds.getConnection()).thenThrow(cause);
        var u=new JdbcUserRepository(ds); var t=new JdbcTripRepository(ds); var p=new JdbcPackingRepository(ds);
        assertSame(cause,assertThrows(DomainException.class,()->u.save(user(null,"alice"))).getCause());
        assertSame(cause,assertThrows(DomainException.class,()->u.findAll()).getCause());
        assertSame(cause,assertThrows(DomainException.class,()->u.deleteById(1L)).getCause());
        assertSame(cause,assertThrows(DomainException.class,()->t.save(trip())).getCause());
        assertSame(cause,assertThrows(DomainException.class,()->t.findAll()).getCause());
        assertSame(cause,assertThrows(DomainException.class,()->t.deleteById(1L)).getCause());
        assertSame(cause,assertThrows(DomainException.class,()->p.checked(1L,"rev")).getCause());
        assertSame(cause,assertThrows(DomainException.class,()->p.setChecked(1L,"rev",0,true)).getCause());
        assertSame(cause,assertThrows(DomainException.class,()->p.setChecked(1L,"rev",0,false)).getCause());
        assertSame(cause,assertThrows(DomainException.class,()->p.reset(1L,"rev")).getCause());
        assertSame(cause,assertThrows(DomainException.class,()->new SchemaInitializer(ds).initialize()).getCause());
    }
    @Test void missingGeneratedKeys() throws Exception {
        var ds=mock(DataSource.class); var c=mock(Connection.class); var p=mock(PreparedStatement.class); var r=mock(ResultSet.class);
        when(ds.getConnection()).thenReturn(c); when(c.prepareStatement(anyString(),any(String[].class))).thenReturn(p);
        when(p.executeUpdate()).thenReturn(1); when(p.getGeneratedKeys()).thenReturn(r); when(r.next()).thenReturn(false);
        assertEquals("Database did not return a user ID.",assertThrows(DomainException.class,()->new JdbcUserRepository(ds).save(user(null,"alice"))).getMessage());
        assertEquals("Database did not return a trip ID.",assertThrows(DomainException.class,()->new JdbcTripRepository(ds).save(trip())).getMessage());
    }
    @Test void missingPersistedTrip() throws Exception {
        var ds=mock(DataSource.class); var c=mock(Connection.class); var p=mock(PreparedStatement.class); var r=mock(ResultSet.class);
        when(ds.getConnection()).thenReturn(c); when(c.prepareStatement(anyString())).thenReturn(p);
        when(p.executeUpdate()).thenReturn(1); when(p.executeQuery()).thenReturn(r); when(r.next()).thenReturn(false);
        assertEquals("Saved trip not found.",assertThrows(EntityNotFoundException.class,()->new JdbcTripRepository(ds).save(trip().withId(1L))).getMessage());
    }
    @Test void duplicatePackingCheckIsIdempotentButDeleteFailureIsNotIgnored() throws Exception {
        var ds=mock(DataSource.class); var cause=new SQLException("duplicate","23505"); when(ds.getConnection()).thenThrow(cause);
        var p=new JdbcPackingRepository(ds);
        assertDoesNotThrow(()->p.setChecked(1L,"rev",0,true));
        assertSame(cause,assertThrows(DomainException.class,()->p.setChecked(1L,"rev",0,false)).getCause());
    }
    @Test void missingSchemaResourceFailsClearly() throws Exception {
        String name=SchemaInitializer.class.getName(); byte[] bytes;
        try(var in=SchemaInitializer.class.getResourceAsStream("SchemaInitializer.class")) { bytes=in.readAllBytes(); }
        ClassLoader isolated=new ClassLoader(SchemaInitializer.class.getClassLoader()) {
            @Override protected Class<?> loadClass(String n,boolean resolve) throws ClassNotFoundException {
                if(!n.equals(name)) return super.loadClass(n,resolve);
                synchronized(getClassLoadingLock(n)) { Class<?> k=findLoadedClass(n); if(k==null) k=defineClass(n,bytes,0,bytes.length); if(resolve) resolveClass(k); return k; }
            }
            @Override public java.io.InputStream getResourceAsStream(String n) { return n.equals("schema.sql")?null:super.getResourceAsStream(n); }
        };
        var ds=mock(DataSource.class); var k=isolated.loadClass(name); var obj=k.getConstructor(DataSource.class).newInstance(ds);
        var e=assertThrows(java.lang.reflect.InvocationTargetException.class,()->k.getMethod("initialize").invoke(obj));
        assertInstanceOf(DomainException.class,e.getCause()); assertEquals("Database schema resource not found.",e.getCause().getMessage()); verifyNoInteractions(ds);
    }
}
