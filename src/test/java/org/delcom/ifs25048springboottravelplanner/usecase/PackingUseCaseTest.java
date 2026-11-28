package org.delcom.ifs25048springboottravelplanner.usecase;

import org.delcom.ifs25048springboottravelplanner.adapter.repository.*;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.*;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class PackingUseCaseTest {
    JdbcDataSource ds; JdbcUserRepository users; JdbcTripRepository repo; TripUseCase trips; PackingUseCase packing;
    User alice,bob; Trip trip;
    @BeforeEach void setup()throws DomainException{
        ds=new JdbcDataSource();ds.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");ds.setUser("sa");
        new SchemaInitializer(ds).initialize();users=new JdbcUserRepository(ds);repo=new JdbcTripRepository(ds);
        alice=users.save(new User(null,"alice","hash","Alice",Role.USER,null));bob=users.save(new User(null,"bob","hash","Bob",Role.USER,null));
        trips=new TripUseCase(repo,users);packing=new PackingUseCase(trips,new JdbcPackingRepository(ds));trip=trips.create(alice.id(),draft("Water\nJacket\nCamera"));
    }
    Trip draft(String list){return new Trip(null,null,"Bali",LocalDate.of(2027,2,15),LocalDate.of(2027,2,15),TravelStyle.RELAXED,"Summary","Hari 1: Explore",BigDecimal.valueOf(500000),list,"Tips",null,null,null);}
    @Test void progressPersistsAndUnchecks()throws DomainException{
        var s=packing.load(alice.id(),trip.id());assertEquals(3,s.total());assertEquals(0,s.done());
        packing.setChecked(alice.id(),trip.id(),s.revision(),0,true);packing.setChecked(alice.id(),trip.id(),s.revision(),0,true);
        var again=new PackingUseCase(trips,new JdbcPackingRepository(ds));assertEquals(1,again.load(alice.id(),trip.id()).done());
        assertEquals(1.0/3,again.load(alice.id(),trip.id()).fraction(),0.0001);
        assertEquals(0,again.setChecked(alice.id(),trip.id(),s.revision(),0,false).done());
    }
    @Test void resetAndDeleteCascade()throws DomainException{
        var s=packing.load(alice.id(),trip.id());packing.setChecked(alice.id(),trip.id(),s.revision(),0,true);
        assertEquals(0,packing.reset(alice.id(),trip.id(),s.revision()).done());packing.setChecked(alice.id(),trip.id(),s.revision(),1,true);
        trips.delete(alice.id(),trip.id());assertTrue(new JdbcPackingRepository(ds).checked(trip.id(),s.revision()).isEmpty());
    }
    @Test void rejectsOtherOwnerAndInvalidIndex()throws DomainException{
        var s=packing.load(alice.id(),trip.id());assertThrows(DomainException.class,()->packing.load(bob.id(),trip.id()));
        assertThrows(DomainException.class,()->packing.setChecked(bob.id(),trip.id(),s.revision(),0,true));
        assertThrows(DomainException.class,()->packing.reset(bob.id(),trip.id(),s.revision()));
        assertThrows(ValidationException.class,()->packing.setChecked(alice.id(),trip.id(),s.revision(),3,true));
    }
    @Test void changedListHasNewRevision()throws DomainException{
        var s=packing.load(alice.id(),trip.id());packing.setChecked(alice.id(),trip.id(),s.revision(),0,true);
        trips.update(alice.id(),trip.id(),draft("Water\nPhone"));var next=packing.load(alice.id(),trip.id());
        assertNotEquals(s.revision(),next.revision());assertEquals(0,next.done());assertThrows(ValidationException.class,()->packing.setChecked(alice.id(),trip.id(),s.revision(),0,true));
    }
    @Test void parsesNonEmptyLines(){assertEquals(List.of("Water","Camera"),PackingUseCase.parse(" Water \n\nCamera\n"));assertTrue(PackingUseCase.parse("").isEmpty());}
}
