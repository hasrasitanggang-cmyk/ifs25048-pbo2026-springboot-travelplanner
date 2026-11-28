package org.delcom.ifs25048springboottravelplanner.adapter.repository;

import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class InMemoryRepositoryTest {
    private Trip trip(Long id, Long owner, String destination) {
        return new Trip(id, owner, destination, LocalDate.of(2027, 7, 10),
                LocalDate.of(2027, 7, 12), TravelStyle.BUDGET, "Summary",
                "Hari 1: A\nHari 2: B\nHari 3: C", new BigDecimal("2500000"),
                "Water", "Check prices", null, Instant.EPOCH, Instant.EPOCH);
    }

    private User user(Long id, String username) {
        return new User(id, username, "test-hash", "Test User", Role.USER, null);
    }

    @Test void tripCrudAndOwnerFilter() throws Exception {
        TripRepository repo = new TripRepository();
        Trip first = repo.save(trip(null, 1L, "Bali"));
        Trip second = repo.save(trip(null, 2L, "Lombok"));
        assertNotNull(first.id());
        assertNotEquals(first.id(), second.id());
        assertEquals(first, repo.findById(first.id()).orElseThrow());
        assertEquals(List.of(first, second), repo.findAll());
        assertEquals(List.of(first), repo.findByUserId(1L));
        assertEquals(List.of(), repo.findByUserId(3L));
        Trip updated = repo.save(trip(first.id(), 1L, "Bandung"));
        assertEquals("Bandung", repo.findById(first.id()).orElseThrow().destination());
        assertEquals(first.id(), updated.id());
        assertEquals(2, repo.findAll().size());
        repo.deleteById(first.id());
        assertTrue(repo.findById(first.id()).isEmpty());
        assertEquals(List.of(second), repo.findAll());
    }

    @Test void rejectsMissingEntitiesAndNullSave() {
        TripRepository repo = new TripRepository();
        assertTrue(repo.findById(99L).isEmpty());
        assertThrows(EntityNotFoundException.class, () -> repo.save(trip(99L, 1L, "Bali")));
        assertThrows(EntityNotFoundException.class, () -> repo.deleteById(99L));
        assertThrows(ValidationException.class, () -> repo.save(null));
        assertTrue(repo.findAll().isEmpty());
    }

    @Test void userCrudAndUniqueUsername() throws Exception {
        UserRepository repo = new UserRepository();
        User first = repo.save(user(null, "traveler"));
        User second = repo.save(user(null, "explorer"));
        assertEquals(first, repo.findByUsername("traveler").orElseThrow());
        assertTrue(repo.findByUsername("missing").isEmpty());
        assertThrows(ValidationException.class, () -> repo.save(user(null, "traveler")));
        assertThrows(ValidationException.class, () -> repo.save(user(second.id(), "traveler")));
        assertThrows(ValidationException.class, () -> repo.save(user(null, " ")));
        assertThrows(ValidationException.class, () -> repo.save(user(null, null)));
        assertEquals(first, repo.save(user(first.id(), "traveler")));
        User renamed = repo.save(user(first.id(), "newname"));
        assertEquals(renamed, repo.findByUsername("newname").orElseThrow());
        assertTrue(repo.findByUsername("traveler").isEmpty());
        repo.deleteById(second.id());
        assertEquals(List.of(renamed), repo.findAll());
    }

    @Test void snapshotAndRepositoryIsolation() throws Exception {
        TripRepository repo = new TripRepository();
        List<Trip> snapshot = repo.findAll();
        repo.save(trip(null, 1L, "Bali"));
        assertTrue(snapshot.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> repo.findAll().clear());
        assertTrue(new TripRepository().findAll().isEmpty());
    }
}
