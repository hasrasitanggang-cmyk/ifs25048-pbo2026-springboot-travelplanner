package org.delcom.ifs25048springboottravelplanner.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DomainEntityCoverageTest {
    private Trip trip(long id, TravelStyle style, String destination, int budget) {
        return new Trip(id, 1L, destination, LocalDate.of(2027, 1, 10),
                LocalDate.of(2027, 1, 12), style, "Summary", "Hari 1: A",
                BigDecimal.valueOf(budget), "Bag", "Tips", null,
                Instant.parse("2026-11-28T00:00:00Z"), Instant.parse("2026-11-28T00:00:00Z"));
    }

    @Test
    void filterLabelsAreCorrect() {
        assertEquals(List.of("Semua gaya", "Hemat", "Santai", "Petualangan"),
                java.util.Arrays.stream(TravelStyleFilter.values())
                        .map(TravelStyleFilter::getLabel).toList());
    }

    @Test
    void filtersHandleNullMatchingAndNonMatchingTrips() {
        Trip budget = trip(1, TravelStyle.BUDGET, "Toba", 2500000);
        Trip relaxed = trip(2, TravelStyle.RELAXED, "Bali", 5000000);
        Trip adventure = trip(3, TravelStyle.ADVENTURE, "Bromo", 1000000);
        for (TravelStyleFilter filter : TravelStyleFilter.values()) {
            assertFalse(filter.matches(null));
        }
        assertTrue(TravelStyleFilter.ALL.matches(budget));
        assertTrue(TravelStyleFilter.BUDGET.matches(budget));
        assertFalse(TravelStyleFilter.BUDGET.matches(relaxed));
        assertTrue(TravelStyleFilter.RELAXED.matches(relaxed));
        assertTrue(TravelStyleFilter.ADVENTURE.matches(adventure));
    }

    @Test
    void sortLabelsAndComparatorsAreUsable() {
        assertEquals(List.of("Terbaru", "Terlama", "Tanggal berangkat", "Anggaran terendah",
                "Anggaran tertinggi", "Tujuan A-Z"),
                java.util.Arrays.stream(TripSortOption.values()).map(TripSortOption::getLabel).toList());
        Trip toba = trip(1, TravelStyle.BUDGET, "Toba", 2500000);
        Trip bali = trip(2, TravelStyle.RELAXED, "Bali", 5000000);
        assertTrue(TripSortOption.BUDGET_ASC.getComparator().compare(toba, bali) < 0);
        assertTrue(TripSortOption.BUDGET_DESC.getComparator().compare(toba, bali) > 0);
        assertTrue(TripSortOption.DESTINATION_ASC.getComparator().compare(bali, toba) < 0);
        assertTrue(TripSortOption.NEWEST_FIRST.getComparator().compare(bali, toba) < 0);
    }

    @Test
    void userDebugStringDoesNotExposePasswordHash() {
        User user = new User(7L, "explorer", "private-hash-test-only", "Explorer Name", Role.USER, null);
        assertEquals("User[id=7, username=explorer, role=USER]", user.toString());
        assertFalse(user.toString().contains(user.passwordHash()));
    }
}
