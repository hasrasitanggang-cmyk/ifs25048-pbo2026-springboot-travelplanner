package org.delcom.ifs25048springboottravelplanner.framework.media;
import org.delcom.ifs25048springboottravelplanner.adapter.repository.*;
import org.delcom.ifs25048springboottravelplanner.adapter.storage.FileStorage;
import org.delcom.ifs25048springboottravelplanner.domain.PasswordHasher;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.usecase.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.LocalDate;
import javax.imageio.ImageIO;
import static org.junit.jupiter.api.Assertions.*;
class ImageManagerTest {
    @TempDir Path dir;
    private final UserRepository repo=new UserRepository();
    private final PasswordHasher hasher=new PasswordHasher(){public String hash(String p){return p;} public boolean verify(String p,String h){return p.equals(h);}};
    private final UserUseCase users=new UserUseCase(repo,hasher);
    private final TripUseCase trips=new TripUseCase(new TripRepository(),repo);
    private User user(String name) throws Exception {return repo.save(new User(null,name,"hash",name,Role.USER,null));}
    private Trip trip(User u) throws Exception {var date=LocalDate.of(2027,1,1); return trips.create(u.id(),new Trip(null,u.id(),"Bali",date,date,TravelStyle.BUDGET,"Summary","Hari 1: Explore",BigDecimal.TEN,"Water","Tips",null,null,null));}
    private byte[] png() throws Exception {var out=new ByteArrayOutputStream(); ImageIO.write(new BufferedImage(16,16,BufferedImage.TYPE_INT_RGB),"png",out); return out.toByteArray();}
    @Test void coverLifecycle() throws Exception {
        var manager=new ImageManager(new FileStorage(dir),trips,users); var a=user("alice"); var t=trip(a);
        assertNull(manager.cover(a.id(),t.id())); manager.replaceCover(a.id(),t.id(),"a.png",png());
        var old=trips.find(a.id(),t.id()).coverPath(); assertTrue(Files.exists(dir.resolve(old))); assertTrue(manager.cover(a.id(),t.id()).startsWith("data:image/png;base64,"));
        manager.replaceCover(a.id(),t.id(),"b.png",png()); assertFalse(Files.exists(dir.resolve(old)));
        var next=trips.find(a.id(),t.id()).coverPath(); manager.removeCover(a.id(),t.id()); assertFalse(Files.exists(dir.resolve(next))); assertNull(manager.cover(a.id(),t.id()));
    }
    @Test void profileLifecycle() throws Exception {
        var manager=new ImageManager(new FileStorage(dir),trips,users); var a=user("alice");
        manager.replaceProfile(a.id(),"a.png",png()); var key=users.getProfile(a.id()).photoPath(); assertTrue(manager.profile(a.id()).startsWith("data:image/png;base64,"));
        manager.removeProfile(a.id()); assertFalse(Files.exists(dir.resolve(key))); assertNull(manager.profile(a.id()));
    }
    @Test void rejectsOtherOwnerAndInvalidImage() throws Exception {
        var manager=new ImageManager(new FileStorage(dir),trips,users); var a=user("alice"); var b=user("bobby"); var t=trip(a);
        assertThrows(DomainException.class,()->manager.replaceCover(b.id(),t.id(),"x.png",png()));
        assertThrows(DomainException.class,()->manager.cover(b.id(),t.id()));
        assertThrows(DomainException.class,()->manager.removeCover(b.id(),t.id()));
        assertThrows(DomainException.class,()->manager.replaceCover(a.id(),t.id(),"x.png",new byte[]{1,2})); assertNull(manager.cover(a.id(),t.id()));
    }
    @Test void tripDeletionCleansCover() throws Exception {
        var manager=new ImageManager(new FileStorage(dir),trips,users); var a=user("alice"); var t=trip(a); manager.replaceCover(a.id(),t.id(),"a.png",png()); var key=trips.find(a.id(),t.id()).coverPath(); manager.deleteTrip(a.id(),t.id()); assertFalse(Files.exists(dir.resolve(key))); assertThrows(DomainException.class,()->trips.find(a.id(),t.id()));
    }
}
