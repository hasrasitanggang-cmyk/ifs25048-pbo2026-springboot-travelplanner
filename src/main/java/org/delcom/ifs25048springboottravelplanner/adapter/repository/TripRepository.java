package org.delcom.ifs25048springboottravelplanner.adapter.repository;

import org.delcom.ifs25048springboottravelplanner.domain.entity.Trip;
import org.delcom.ifs25048springboottravelplanner.domain.repository.ITripRepository;
import java.util.List;
import java.util.Objects;

public final class TripRepository extends InMemoryRepository<Trip, Long>
        implements ITripRepository {
    private long sequence;

    @Override protected Long idOf(Trip trip) { return trip.id(); }
    @Override protected Long nextId() { return ++sequence; }
    @Override protected Trip withId(Trip trip, Long id) { return trip.withId(id); }

    @Override
    public List<Trip> findByUserId(Long userId) {
        return findAll().stream()
                .filter(trip -> Objects.equals(trip.userId(), userId))
                .toList();
    }
}
