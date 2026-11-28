package org.delcom.ifs25048springboottravelplanner.usecase;

import org.delcom.ifs25048springboottravelplanner.adapter.ai.InMemoryTripAiService;
import org.delcom.ifs25048springboottravelplanner.adapter.repository.TripRepository;
import org.delcom.ifs25048springboottravelplanner.adapter.repository.UserRepository;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class TripAiUseCaseTest {
    private final UserRepository users = new UserRepository();
    private final TripRepository trips = new TripRepository();
    private final InMemoryTripAiService stub = new InMemoryTripAiService();
    private Long actorId;

    @BeforeEach void setup() throws DomainException {
        actorId = users.save(new User(null, "traveler", "test-hash", "Traveler", Role.USER, null)).id();
    }

    @Test void previewDoesNotSaveUntilExplicitConfirmation() throws Exception {
        var preview = new TripAiUseCase(stub, users).generate(actorId, "Bali 10–12 Juli 2027 hemat");
        assertEquals("Bali", preview.destination());
        assertEquals(new BigDecimal("2500000"), preview.estimatedBudget());
        assertTrue(trips.findAll().isEmpty());
        var saved = new TripUseCase(trips, users).create(actorId,
                new Trip(null, null, preview.destination(), preview.startDate(), preview.endDate(),
                        preview.style(), preview.summary(), preview.itinerary(), preview.estimatedBudget(),
                        preview.packingList(), preview.tips(), null, null, null));
        assertEquals(actorId, saved.userId());
        assertEquals(1, trips.findAll().size());
    }

    @Test void passesTrimmedPromptAndAcceptsLimit() throws Exception {
        var captured = new AtomicReference<String>();
        var useCase = new TripAiUseCase(prompt -> { captured.set(prompt); return stub.generateTrip(prompt); }, users);
        useCase.generate(actorId, "  Bali  ");
        assertEquals("Bali", captured.get());
        useCase.generate(actorId, "x".repeat(2000));
        assertEquals(2000, captured.get().length());
    }

    @Test void rejectsInvalidPromptBeforeCallingAi() {
        var calls = new AtomicInteger();
        var useCase = new TripAiUseCase(prompt -> { calls.incrementAndGet(); return stub.generateTrip(prompt); }, users);
        assertThrows(ValidationException.class, () -> useCase.generate(actorId, null));
        assertThrows(ValidationException.class, () -> useCase.generate(actorId, "   "));
        assertThrows(ValidationException.class, () -> useCase.generate(actorId, "x".repeat(2001)));
        assertEquals(0, calls.get());
    }

    @Test void rejectsUnauthenticatedOrMissingUserBeforeCallingAi() {
        var calls = new AtomicInteger();
        var useCase = new TripAiUseCase(prompt -> { calls.incrementAndGet(); return stub.generateTrip(prompt); }, users);
        assertThrows(ValidationException.class, () -> useCase.generate(null, "Bali"));
        assertThrows(EntityNotFoundException.class, () -> useCase.generate(999L, "Bali"));
        assertEquals(0, calls.get());
    }

    @Test void rejectsMissingOrInvalidAiContent() {
        var date = LocalDate.of(2027, 7, 10);
        var incomplete = new AiGeneratedTrip("Bali", date, date.plusDays(1), TravelStyle.BUDGET,
                "Summary", "Hari 1: Explore", BigDecimal.TEN, "Water", "Tips");
        var negativeBudget = new AiGeneratedTrip("Bali", date, date, TravelStyle.BUDGET,
                "Summary", "Hari 1: Explore", BigDecimal.ZERO, "Water", "Tips");
        assertThrows(AiGenerationException.class, () -> new TripAiUseCase(prompt -> null, users).generate(actorId, "Bali"));
        assertThrows(AiGenerationException.class, () -> new TripAiUseCase(new InMemoryTripAiService(incomplete), users).generate(actorId, "Bali"));
        assertThrows(AiGenerationException.class, () -> new TripAiUseCase(new InMemoryTripAiService(negativeBudget), users).generate(actorId, "Bali"));
        assertTrue(trips.findAll().isEmpty());
    }

    @Test void wrapsAdapterFailuresWithSafeMessages() {
        var checked = new TripAiUseCase(prompt -> { throw new AiGenerationException("private response"); }, users);
        var unchecked = new TripAiUseCase(prompt -> { throw new IllegalStateException("private response"); }, users);
        var a = assertThrows(AiGenerationException.class, () -> checked.generate(actorId, "Bali"));
        var b = assertThrows(AiGenerationException.class, () -> unchecked.generate(actorId, "Bali"));
        assertFalse(a.getMessage().contains("private response"));
        assertFalse(b.getMessage().contains("private response"));
        assertTrue(trips.findAll().isEmpty());
    }

    @Test void supportsInjectedFixtureForOtherDurations() throws Exception {
        var date = LocalDate.of(2027, 8, 1);
        var fixture = new AiGeneratedTrip("Bandung", date, date, TravelStyle.RELAXED,
                "Summary", "Hari 1: Explore", BigDecimal.TEN, "Water", "Tips");
        assertEquals(fixture, new TripAiUseCase(new InMemoryTripAiService(fixture), users).generate(actorId, "Bandung"));
    }
}
