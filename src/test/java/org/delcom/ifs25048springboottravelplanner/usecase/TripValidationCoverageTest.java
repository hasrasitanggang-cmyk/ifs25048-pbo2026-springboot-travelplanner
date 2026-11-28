package org.delcom.ifs25048springboottravelplanner.usecase;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.delcom.ifs25048springboottravelplanner.adapter.repository.*;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TripValidationCoverageTest {
    private static final LocalDate DAY = LocalDate.of(2027, 2, 15);
    private static final TravelStyle STYLE = TravelStyle.RELAXED;
    private static final BigDecimal BUDGET = BigDecimal.valueOf(500000);
    private static final String ITINERARY = "Hari 1: Explore";

    private AiGeneratedTrip draft(String destination, LocalDate start, LocalDate end,
                                  TravelStyle style, BigDecimal budget, String itinerary) {
        return new AiGeneratedTrip(destination, start, end, style, "Summary", itinerary,
                budget, "Water", "Tips");
    }

    @Test void rejectsNullTripAndOverlongCover() {
        assertThrows(ValidationException.class, () -> TripValidation.validate((Trip) null));
        var trip = new Trip(null, null, "Bali", DAY, DAY, STYLE, "Summary", ITINERARY,
                BUDGET, "Water", "Tips", "a".repeat(501), null, null);
        assertEquals("Cover path is too long.", assertThrows(ValidationException.class,
                () -> TripValidation.validate(trip)).getMessage());
    }

    @Test void rejectsMissingDatesAndInvalidDuration() {
        for (var invalid : new AiGeneratedTrip[]{
                draft("Bali", null, DAY, STYLE, BUDGET, ITINERARY),
                draft("Bali", DAY, null, STYLE, BUDGET, ITINERARY),
                draft("Bali", DAY, DAY.minusDays(1), STYLE, BUDGET, ITINERARY),
                draft("Bali", DAY, DAY.plusDays(30), STYLE, BUDGET, ITINERARY)}) {
            assertThrows(ValidationException.class, () -> TripValidation.validate(invalid));
        }
    }

    @Test void rejectsMissingStyleAndInvalidBudget() {
        assertThrows(ValidationException.class, () -> TripValidation.validate(
                draft("Bali", DAY, DAY, null, BUDGET, ITINERARY)));
        for (BigDecimal value : new BigDecimal[]{null, BigDecimal.ZERO, BigDecimal.valueOf(-1),
                new BigDecimal("1000000000000000"), new BigDecimal("1.5")}) {
            assertThrows(ValidationException.class, () -> TripValidation.validate(
                    draft("Bali", DAY, DAY, STYLE, value, ITINERARY)));
        }
        assertDoesNotThrow(() -> TripValidation.validate(draft("Bali", DAY, DAY, STYLE,
                new BigDecimal("999999999999999"), ITINERARY)));
    }

    @Test void rejectsMissingOverlongTextAndNonConsecutiveDays() {
        for (String name : new String[]{null, " ", "x".repeat(201)}) {
            assertThrows(ValidationException.class, () -> TripValidation.validate(
                    draft(name, DAY, DAY, STYLE, BUDGET, ITINERARY)));
        }
        assertEquals("Itinerary days must be consecutive, starting at Hari 1.",
                assertThrows(ValidationException.class, () -> TripValidation.validate(
                        draft("Bali", DAY, DAY, STYLE, BUDGET, "Hari 2: Explore"))).getMessage());
    }

    @Test void rejectsNullTripIdForAuthenticatedUser() throws Exception {
        var users = new UserRepository();
        var actor = new AuthUseCase(users, AuthUseCaseTest.FAKE).register("alice", "Alice", "password123");
        var trips = new TripUseCase(new TripRepository(), users);
        assertEquals("Trip not found.", assertThrows(EntityNotFoundException.class,
                () -> trips.find(actor.id(), null)).getMessage());
    }
}
