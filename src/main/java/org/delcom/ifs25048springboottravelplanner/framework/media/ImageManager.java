package org.delcom.ifs25048springboottravelplanner.framework.media;

import org.delcom.ifs25048springboottravelplanner.adapter.storage.FileStorage;
import org.delcom.ifs25048springboottravelplanner.domain.entity.Trip;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.usecase.TripUseCase;
import org.delcom.ifs25048springboottravelplanner.usecase.UserUseCase;
import java.util.Base64;
import java.util.logging.Logger;

/** Coordinates storage with the ownership-checked use cases. No public file URLs. */
public final class ImageManager {
    private static final Logger LOG = Logger.getLogger(ImageManager.class.getName());
    private final FileStorage storage;
    private final TripUseCase trips;
    private final UserUseCase users;
    public ImageManager(FileStorage storage, TripUseCase trips, UserUseCase users) {
        this.storage = storage; this.trips = trips; this.users = users;
    }
    public String cover(Long actor, Long id) throws DomainException {
        return dataUrl(trips.find(actor,id).coverPath());
    }
    public String profile(Long actor) throws DomainException {
        return dataUrl(users.getProfile(actor).photoPath());
    }
    public synchronized void replaceCover(Long actor, Long id, String name, byte[] data) throws DomainException {
        Trip old = trips.find(actor,id);
        String key = storage.save(name,data);
        try { trips.update(actor,id,withCover(old,key)); }
        catch (DomainException | RuntimeException ex) { cleanup(key); throw ex; }
        cleanup(old.coverPath());
    }
    public synchronized void removeCover(Long actor, Long id) throws DomainException {
        Trip old = trips.find(actor,id);
        trips.update(actor,id,withCover(old,null));
        cleanup(old.coverPath());
    }
    public synchronized void deleteTrip(Long actor, Long id) throws DomainException {
        Trip old = trips.find(actor,id);
        trips.delete(actor,id); cleanup(old.coverPath());
    }
    public synchronized void replaceProfile(Long actor,String name,byte[] data) throws DomainException {
        var old = users.getProfile(actor);
        String key = storage.save(name,data);
        try { users.updateProfile(actor,old.fullName(),key); }
        catch (DomainException | RuntimeException ex) { cleanup(key); throw ex; }
        cleanup(old.photoPath());
    }
    public synchronized void removeProfile(Long actor) throws DomainException {
        var old = users.getProfile(actor);
        users.updateProfile(actor,old.fullName(),null); cleanup(old.photoPath());
    }
    private String dataUrl(String key) throws DomainException {
        if (key == null || key.isBlank()) return null;
        return "data:"+storage.contentType(key)+";base64,"+Base64.getEncoder().encodeToString(storage.read(key));
    }
    private void cleanup(String key) {
        try { storage.delete(key); }
        catch (DomainException ex) { LOG.warning("Unable to clean up an obsolete image file."); }
    }
    private Trip withCover(Trip t,String key) {
        return new Trip(t.id(),t.userId(),t.destination(),t.startDate(),t.endDate(),t.style(),t.summary(),t.itinerary(),t.estimatedBudget(),t.packingList(),t.tips(),key,t.createdAt(),t.updatedAt());
    }
}
