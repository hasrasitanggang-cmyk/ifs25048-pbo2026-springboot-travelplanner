package org.delcom.ifs25048springboottravelplanner.usecase;
import org.delcom.ifs25048springboottravelplanner.adapter.repository.*;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
class AdminAccessTest {
    private final UserRepository repo = new UserRepository();
    private final AuthUseCase auth = new AuthUseCase(repo, AuthUseCaseTest.FAKE);
    private final UserUseCase users = new UserUseCase(repo, AuthUseCaseTest.FAKE);
    private final TripUseCase trips = new TripUseCase(new TripRepository(), repo);
    @Test void directoryRequiresAdminAndRedactsHashes() throws Exception {
        var user = auth.register("alice", "Alice", "password123");
        var admin = auth.ensureRootAdmin("admin", "password123");
        assertThrows(ValidationException.class, () -> users.listUsers(user.id()));
        assertEquals(2, users.listUsers(admin.id()).size());
        assertTrue(users.listUsers(admin.id()).stream().allMatch(u -> u.passwordHash() == null));
    }
    @Test void adminCanInspectButCannotMutateAnotherUsersTrip() throws Exception {
        var user = auth.register("alice", "Alice", "password123");
        var other = auth.register("bobby", "Bob", "password123");
        var admin = auth.ensureRootAdmin("admin", "password123");
        LocalDate date = LocalDate.of(2027, 2, 15);
        var draft = new Trip(null, null, "Bali", date, date, TravelStyle.BUDGET, "Summary", "Hari 1: Explore", BigDecimal.TEN, "Water", "Tips", null, null, null);
        var saved = trips.create(user.id(), draft);
        assertEquals(saved, trips.listForAdmin(admin.id(), user.id(), null, null, null).get(0));
        assertTrue(trips.listForAdmin(admin.id(), other.id(), null, null, null).isEmpty());
        assertThrows(ValidationException.class, () -> trips.listForAdmin(other.id(), user.id(), null, null, null));
        assertThrows(EntityNotFoundException.class, () -> trips.update(admin.id(), saved.id(), draft));
        assertThrows(EntityNotFoundException.class, () -> trips.delete(admin.id(), saved.id()));
        assertEquals(saved, trips.find(user.id(), saved.id()));
    }
}
