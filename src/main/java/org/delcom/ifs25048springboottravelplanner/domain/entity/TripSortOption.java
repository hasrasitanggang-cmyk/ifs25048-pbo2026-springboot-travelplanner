package org.delcom.ifs25048springboottravelplanner.domain.entity;

import java.util.Comparator;
import java.util.Objects;

public enum TripSortOption {
    NEWEST_FIRST("Terbaru", Comparator.comparing(Trip::createdAt,
            Comparator.nullsLast(Comparator.reverseOrder()))),
    OLDEST_FIRST("Terlama", Comparator.comparing(Trip::createdAt,
            Comparator.nullsLast(Comparator.naturalOrder()))),
    DEPARTURE_ASC("Tanggal berangkat", Comparator.comparing(Trip::startDate,
            Comparator.nullsLast(Comparator.naturalOrder()))),
    BUDGET_ASC("Anggaran terendah", Comparator.comparing(Trip::estimatedBudget,
            Comparator.nullsLast(Comparator.naturalOrder()))),
    BUDGET_DESC("Anggaran tertinggi", Comparator.comparing(Trip::estimatedBudget,
            Comparator.nullsLast(Comparator.reverseOrder()))),
    DESTINATION_ASC("Tujuan A-Z", Comparator.comparing(Trip::destination,
            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));

    private final String label;
    private final Comparator<Trip> comparator;

    TripSortOption(String label, Comparator<Trip> comparator) {
        this.label = label;
        this.comparator = Objects.requireNonNull(comparator).thenComparing(
                Trip::id, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    public String getLabel() { return label; }
    public Comparator<Trip> getComparator() { return comparator; }
}
