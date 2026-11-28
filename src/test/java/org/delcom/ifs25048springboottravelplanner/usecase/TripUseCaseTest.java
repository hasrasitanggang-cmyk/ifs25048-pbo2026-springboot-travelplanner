package org.delcom.ifs25048springboottravelplanner.usecase;

import org.delcom.ifs25048springboottravelplanner.adapter.repository.*;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class TripUseCaseTest {
    private final UserRepository users = new UserRepository();
    private final AuthUseCase auth = new AuthUseCase(users, AuthUseCaseTest.FAKE);
    private final TripRepository repo = new TripRepository();
    private final TripUseCase trips = new TripUseCase(repo, users, Clock.fixed(Instant.parse("2027-07-10T00:00:00Z"), ZoneId.of("Asia/Jakarta")));
    private Trip draft(String destination, LocalDate date, TravelStyle style, String budget) {
        return new Trip(999L, 999L, destination, date, date, style, "Summary", "Hari 1: Explore", new BigDecimal(budget), "Water", "Check prices", null, null, null);
    }
    @Test void crudAndOwnership() throws Exception {
        var a = auth.register("alice", "Alice", "password123");
        var b = auth.register("bobby", "Bob", "password123");
        var admin = auth.ensureRootAdmin("admin", "password123");
        var d = draft("Bali", LocalDate.of(2027,7,11), TravelStyle.BUDGET, "10000");
        var saved = trips.create(a.id(), d);
        assertEquals(a.id(), saved.userId());
        assertNotEquals(d.id(), saved.id());
        assertEquals(saved, trips.find(a.id(), saved.id()));
        assertThrows(EntityNotFoundException.class, () -> trips.update(b.id(), saved.id(), d));
        assertThrows(EntityNotFoundException.class, () -> trips.delete(admin.id(), saved.id()));
        assertEquals(1, trips.listForAdmin(admin.id(), a.id(), null, null, null).size());
        assertThrows(ValidationException.class, () -> trips.listForAdmin(b.id(), a.id(), null, null, null));
        var updated = trips.update(a.id(), saved.id(), draft("Lombok", d.startDate(), d.style(), "20000"));
        assertEquals(saved.createdAt(), updated.createdAt());
        assertEquals("Lombok", updated.destination());
        trips.delete(a.id(), saved.id());
        assertTrue(trips.list(a.id(), null, null, null).isEmpty());
    }
    @Test void validationAndItinerary() throws Exception {
        var a = auth.register("alice", "Alice", "password123");
        var date = LocalDate.of(2027,7,11);
        assertThrows(ValidationException.class, () -> trips.create(a.id(), draft(" ", date, TravelStyle.BUDGET, "100")));
        assertThrows(ValidationException.class, () -> trips.create(a.id(), draft("Bali", date, TravelStyle.BUDGET, "0")));
        assertThrows(ValidationException.class, () -> trips.create(a.id(), draft("Bali", date, TravelStyle.BUDGET, "10.5")));
        assertThrows(ValidationException.class, () -> TripValidation.validate(new AiGeneratedTrip("Bali", date, date.plusDays(1), TravelStyle.BUDGET, "Summary", "Hari 1: Explore", BigDecimal.TEN, "Water", "Tips")));
        assertDoesNotThrow(() -> TripValidation.validate(new AiGeneratedTrip("Bali", date, date.plusDays(1), TravelStyle.BUDGET, "Summary", "Hari 1: Explore\nHari 2: Return", BigDecimal.TEN, "Water", "Tips")));
        assertTrue(repo.findAll().isEmpty());
    }
    @Test void searchFilterSortAndSummary() throws Exception {
        var a = auth.register("alice", "Alice", "password123");
        var today = LocalDate.of(2027,7,10);
        trips.create(a.id(), draft("Bali", today.plusDays(1), TravelStyle.BUDGET, "200"));
        trips.create(a.id(), draft("Bandung", today, TravelStyle.RELAXED, "100"));
        trips.create(a.id(), draft("Lombok", today.minusDays(1), TravelStyle.BUDGET, "300"));
        assertEquals("Bandung", trips.list(a.id(), "BA", null, TripSortOption.BUDGET_ASC).getFirst().destination());
        assertEquals(2, trips.list(a.id(), null, TravelStyleFilter.BUDGET, null).size());
        assertEquals(new TripSummary(3, new BigDecimal("600"), 1, 1, 1), trips.summary(a.id()));
    }
}
