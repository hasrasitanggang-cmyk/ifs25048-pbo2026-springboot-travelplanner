package org.delcom.ifs25048springboottravelplanner.usecase;

import java.math.BigDecimal;

public record TripSummary(long totalTrips, BigDecimal totalEstimatedBudget,
                          long upcomingTrips, long ongoingTrips, long completedTrips) {}
