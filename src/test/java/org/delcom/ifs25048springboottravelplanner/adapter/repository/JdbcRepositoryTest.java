package org.delcom.ifs25048springboottravelplanner.adapter.repository;

import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.*;
import java.time.*;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class JdbcRepositoryTest {
    private JdbcDataSource ds;
    private JdbcUserRepository users;
    private JdbcTripRepository trips;
    private static final Instant NOW=Instant.parse("2027-01-01T00:00:00Z");
    @BeforeEach void setup() throws DomainException {
        ds=new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        ds.setUser("sa");
        new SchemaInitializer(ds).initialize();
        users=new JdbcUserRepository(ds); trips=new JdbcTripRepository(ds);
    }
    private User user(String name) throws DomainException {
        return users.save(new User(null,name,"test-hash",name,Role.USER,null));
    }
    private Trip draft(Long userId,String destination) {
        return new Trip(null,userId,destination,LocalDate.of(2027,7,10),LocalDate.of(2027,7,11),TravelStyle.BUDGET,
            "Summary","Hari 1: Explore\nHari 2: Return",new BigDecimal("2500000"),"Water","Verify prices",null,NOW,NOW);
    }
    @Test void schemaCanRunTwice() throws DomainException {
        User a=user("alice"); new SchemaInitializer(ds).initialize();
        assertEquals(a,users.findById(a.id()).orElseThrow());
    }
    @Test void userCrudAndUniqueUsername() throws DomainException {
        User a=user("alice"); assertNotNull(a.id());
        assertEquals(a,users.findByUsername("alice").orElseThrow());
        assertThrows(ValidationException.class,()->user("alice"));
        User edited=new User(a.id(),"alice","new-hash","Alice Updated",Role.USER,"photo.png");
        users.save(edited); assertEquals(edited,users.findById(a.id()).orElseThrow());
        assertEquals(1,users.findAll().size()); users.deleteById(a.id());
        assertTrue(users.findById(a.id()).isEmpty());
        assertThrows(EntityNotFoundException.class,()->users.save(edited));
        assertThrows(EntityNotFoundException.class,()->users.deleteById(a.id()));
    }
    @Test void tripCrudAndPersistentRead() throws DomainException {
        User a=user("alice"); Trip saved=trips.save(draft(a.id(),"Bali"));
        assertNotNull(saved.id()); assertEquals(saved,new JdbcTripRepository(ds).findById(saved.id()).orElseThrow());
        Trip edited=new Trip(saved.id(),a.id(),"Lombok",saved.startDate(),saved.endDate(),saved.style(),saved.summary(),saved.itinerary(),saved.estimatedBudget(),saved.packingList(),saved.tips(),"cover.png",NOW.plusSeconds(8),NOW.plusSeconds(9));
        Trip updated=trips.save(edited);
        assertEquals("Lombok",updated.destination()); assertEquals(NOW,updated.createdAt());
        assertEquals(NOW.plusSeconds(9),updated.updatedAt()); assertEquals("cover.png",updated.coverPath());
        trips.deleteById(saved.id()); assertTrue(trips.findById(saved.id()).isEmpty());
        assertThrows(EntityNotFoundException.class,()->trips.save(edited));
        assertThrows(EntityNotFoundException.class,()->trips.deleteById(saved.id()));
    }
    @Test void filtersOwnerAndSortsNewestFirst() throws DomainException {
        User a=user("alice"),b=user("bob");
        Trip first=trips.save(draft(a.id(),"Bali")); Trip second=trips.save(draft(a.id(),"Medan"));
        trips.save(draft(b.id(),"Bandung"));
        assertEquals(java.util.List.of(second,first),trips.findByUserId(a.id()));
        assertEquals(3,trips.findAll().size()); assertTrue(trips.findByUserId(999L).isEmpty());
        assertTrue(trips.findByUserId(null).isEmpty());
    }
    @Test void foreignKeyAndOwnerProtection() throws DomainException {
        User a=user("alice"),b=user("bob"); Trip saved=trips.save(draft(a.id(),"Bali"));
        assertThrows(DomainException.class,()->trips.save(draft(999L,"Invalid")));
        assertThrows(ValidationException.class,()->users.deleteById(a.id()));
        assertThrows(EntityNotFoundException.class,()->trips.save(draft(b.id(),"Changed").withId(saved.id())));
        assertEquals(a.id(),trips.findById(saved.id()).orElseThrow().userId());
    }
}
