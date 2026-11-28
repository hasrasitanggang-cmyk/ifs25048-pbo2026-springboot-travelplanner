package org.delcom.ifs25048springboottravelplanner.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AiGeneratedTrip(
        String destination, LocalDate startDate, LocalDate endDate,
        TravelStyle style, String summary, String itinerary,
        BigDecimal estimatedBudget, String packingList, String tips) {
}
