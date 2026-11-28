package org.delcom.ifs25048springboottravelplanner.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record Trip(
        Long id, Long userId, String destination,
        LocalDate startDate, LocalDate endDate, TravelStyle style,
        String summary, String itinerary, BigDecimal estimatedBudget,
        String packingList, String tips, String coverPath,
        Instant createdAt, Instant updatedAt) {

    public long durationDays() {
        return ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }

    public Trip withId(Long newId) {
        return new Trip(newId, userId, destination, startDate, endDate, style,
                summary, itinerary, estimatedBudget, packingList, tips,
                coverPath, createdAt, updatedAt);
    }
}
