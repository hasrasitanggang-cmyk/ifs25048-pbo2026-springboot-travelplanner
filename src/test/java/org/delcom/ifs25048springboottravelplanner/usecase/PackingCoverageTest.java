package org.delcom.ifs25048springboottravelplanner.usecase;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.delcom.ifs25048springboottravelplanner.adapter.repository.*;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.ValidationException;
import org.delcom.ifs25048springboottravelplanner.domain.repository.IPackingRepository;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class PackingCoverageTest {
    private final UserRepository users = new UserRepository();
    private final TripUseCase trips = new TripUseCase(new TripRepository(), users);
    private final IPackingRepository repository = mock(IPackingRepository.class);
    private final PackingUseCase packing = new PackingUseCase(trips, repository);

    private Trip createTrip() throws Exception {
        var actor = new AuthUseCase(users, AuthUseCaseTest.FAKE).register("alice", "Alice", "password123");
        var day = LocalDate.of(2027, 2, 15);
        return trips.create(actor.id(), new Trip(null, null, "Bali", day, day, TravelStyle.RELAXED,
                "Summary", "Hari 1: Explore", BigDecimal.TEN, "Water\nCamera", "Tips", null, null, null));
    }

    @Test void emptySnapshotAndNullListAreSafe() {
        assertEquals(List.of(), PackingUseCase.parse(null));
        assertEquals(0.0, new PackingUseCase.Snapshot("test", List.of(), Set.of()).fraction(), 0.0);
    }

    @Test void filtersInvalidStoredIndicesAndRejectsNegativeIndex() throws Exception {
        var trip = createTrip();
        when(repository.checked(eq(trip.id()), anyString())).thenReturn(Set.of(-1, 0, 2));
        var current = packing.load(trip.userId(), trip.id());
        assertEquals(Set.of(0), current.checked());
        assertEquals(0.5, current.fraction(), 0.0);
        assertThrows(ValidationException.class,
                () -> packing.setChecked(trip.userId(), trip.id(), current.revision(), -1, true));
        verify(repository, never()).setChecked(anyLong(), anyString(), anyInt(), anyBoolean());
    }

    @Test void digestProviderFailureIsWrapped() throws Exception {
        var trip = createTrip();
        // Fault injection: do not alter the JVM security provider configuration.
        try (var digest = mockStatic(MessageDigest.class)) {
            digest.when(() -> MessageDigest.getInstance("SHA-256"))
                    .thenThrow(new NoSuchAlgorithmException("simulated unavailable provider"));
            var error = assertThrows(IllegalStateException.class,
                    () -> packing.load(trip.userId(), trip.id()));
            assertInstanceOf(NoSuchAlgorithmException.class, error.getCause());
        }
        verifyNoInteractions(repository);
    }
}
