package org.delcom.ifs25048springboottravelplanner.framework.media;
import org.delcom.ifs25048springboottravelplanner.adapter.storage.FileStorage;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.delcom.ifs25048springboottravelplanner.usecase.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class ImageManagerCoverageTest {
    private final FileStorage storage=mock(FileStorage.class);
    private final TripUseCase trips=mock(TripUseCase.class);
    private final UserUseCase users=mock(UserUseCase.class);
    private final ImageManager manager=new ImageManager(storage,trips,users);
    private Trip trip(String key) { var d=LocalDate.of(2027,1,1); return new Trip(2L,1L,"Bali",d,d,TravelStyle.BUDGET,"Summary","Hari 1: Explore",BigDecimal.TEN,"Water","Tips",key,Instant.EPOCH,Instant.EPOCH); }
    @Test void cleansNewCoverAfterFailedDatabaseUpdate() throws Exception {
        byte[] data={1}; when(trips.find(1L,2L)).thenReturn(trip("old.png")); when(storage.save("new.png",data)).thenReturn("new-key.png");
        var cause=new DomainException("update failed"); when(trips.update(eq(1L),eq(2L),any(Trip.class))).thenThrow(cause);
        assertSame(cause,assertThrows(DomainException.class,()->manager.replaceCover(1L,2L,"new.png",data)));
        verify(storage).delete("new-key.png"); verify(storage,never()).delete("old.png");
    }
    @Test void cleansNewProfileAfterFailedUpdate() throws Exception {
        byte[] data={1}; when(users.getProfile(1L)).thenReturn(new User(1L,"alice","hash","Alice",Role.USER,"old.png")); when(storage.save("new.png",data)).thenReturn("new-key.png");
        var cause=new IllegalStateException("update failed"); when(users.updateProfile(1L,"Alice","new-key.png")).thenThrow(cause);
        assertSame(cause,assertThrows(IllegalStateException.class,()->manager.replaceProfile(1L,"new.png",data)));
        verify(storage).delete("new-key.png"); verify(storage,never()).delete("old.png");
    }
    @Test void blankPhotoAndCleanupFailureAreSafe() throws Exception {
        when(trips.find(1L,2L)).thenReturn(trip("  ")); assertNull(manager.cover(1L,2L)); verifyNoInteractions(storage);
        when(trips.find(1L,2L)).thenReturn(trip("old.png")); when(storage.delete("old.png")).thenThrow(new DomainException("disk failure"));
        assertDoesNotThrow(()->manager.removeCover(1L,2L)); verify(trips).update(eq(1L),eq(2L),argThat(t->t.coverPath()==null)); verify(storage).delete("old.png");
    }
}
