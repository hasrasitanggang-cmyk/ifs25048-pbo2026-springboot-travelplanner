package org.delcom.ifs25048springboottravelplanner.usecase;

import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.delcom.ifs25048springboottravelplanner.domain.repository.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public final class TripUseCase {
    private final ITripRepository trips;
    private final IUserRepository users;
    private final Clock clock;
    public TripUseCase(ITripRepository trips, IUserRepository users) {
        this(trips, users, Clock.system(ZoneId.of("Asia/Jakarta")));
    }
    public TripUseCase(ITripRepository trips, IUserRepository users, Clock clock) {
        this.trips = Objects.requireNonNull(trips);
        this.users = Objects.requireNonNull(users);
        this.clock = Objects.requireNonNull(clock);
    }
    public Trip create(Long actorId, Trip draft) throws DomainException {
        UserUseCase.requireUser(users, actorId);
        TripValidation.validate(draft);
        Instant now = clock.instant();
        return trips.save(copy(draft, null, actorId, now, now));
    }
    public Trip update(Long actorId, Long tripId, Trip draft) throws DomainException {
        Trip old = find(actorId, tripId);
        TripValidation.validate(draft);
        return trips.save(copy(draft, old.id(), old.userId(), old.createdAt(), clock.instant()));
    }
    public Trip find(Long actorId, Long tripId) throws DomainException {
        UserUseCase.requireUser(users, actorId);
        if (tripId == null) throw new EntityNotFoundException("Trip not found.");
        Trip trip = trips.findById(tripId).orElseThrow(() -> new EntityNotFoundException("Trip not found."));
        if (!Objects.equals(actorId, trip.userId())) throw new EntityNotFoundException("Trip not found.");
        return trip;
    }
    public void delete(Long actorId, Long tripId) throws DomainException {
        trips.deleteById(find(actorId, tripId).id());
    }
    public List<Trip> list(Long actorId, String search, TravelStyleFilter filter, TripSortOption sort) throws DomainException {
        UserUseCase.requireUser(users, actorId);
        return select(trips.findByUserId(actorId), search, filter, sort);
    }
    public List<Trip> listForAdmin(Long actorId, Long targetUserId, String search, TravelStyleFilter filter, TripSortOption sort) throws DomainException {
        UserUseCase.requireAdmin(users, actorId);
        UserUseCase.requireUser(users, targetUserId);
        return select(trips.findByUserId(targetUserId), search, filter, sort);
    }
    public TripSummary summary(Long actorId) throws DomainException {
        UserUseCase.requireUser(users, actorId);
        List<Trip> all = trips.findByUserId(actorId);
        LocalDate today = LocalDate.now(clock);
        long upcoming = 0, ongoing = 0, completed = 0;
        BigDecimal budget = BigDecimal.ZERO;
        for (Trip trip : all) {
            budget = budget.add(trip.estimatedBudget());
            if (trip.startDate().isAfter(today)) upcoming++;
            else if (trip.endDate().isBefore(today)) completed++;
            else ongoing++;
        }
        return new TripSummary(all.size(), budget, upcoming, ongoing, completed);
    }
    private List<Trip> select(List<Trip> source, String search, TravelStyleFilter filter, TripSortOption sort) {
        String query = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        TravelStyleFilter effectiveFilter = filter == null ? TravelStyleFilter.ALL : filter;
        TripSortOption effectiveSort = sort == null ? TripSortOption.NEWEST_FIRST : sort;
        return source.stream().filter(t -> t.destination().toLowerCase(Locale.ROOT).contains(query))
                .filter(effectiveFilter::matches).sorted(effectiveSort.getComparator()).toList();
    }
    private Trip copy(Trip draft, Long id, Long userId, Instant createdAt, Instant updatedAt) {
        return new Trip(id, userId, draft.destination().trim(), draft.startDate(), draft.endDate(), draft.style(),
                draft.summary().trim(), draft.itinerary().trim(), draft.estimatedBudget().setScale(0),
                draft.packingList().trim(), draft.tips().trim(), draft.coverPath(), createdAt, updatedAt);
    }
}
