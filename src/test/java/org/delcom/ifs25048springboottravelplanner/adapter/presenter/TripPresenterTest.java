package org.delcom.ifs25048springboottravelplanner.adapter.presenter;

import org.delcom.ifs25048springboottravelplanner.domain.entity.Trip;
import org.delcom.ifs25048springboottravelplanner.domain.entity.TravelStyle;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class TripPresenterTest {
    private final TripPresenter presenter = new TripPresenter();
    private final Trip trip = new Trip(1L, 1L, "Bali", LocalDate.of(2027,7,10), LocalDate.of(2027,7,12),
            TravelStyle.BUDGET, "Summary", "Hari 1: Explore", new BigDecimal("2500000"), "Bag", "Tips", null, null, null);
    @Test void formatsBudget() { assertEquals("Rp2.500.000", presenter.formatBudget(trip.estimatedBudget())); }
    @Test void formatsDatesAndDuration() {
        assertEquals("10 Juli 2027 - 12 Juli 2027", presenter.formatDateRange(trip));
        assertEquals("3 hari", presenter.formatDuration(trip));
    }
    @Test void formatsStyles() {
        assertEquals("Hemat", presenter.formatStyle(TravelStyle.BUDGET));
        assertEquals("Santai", presenter.formatStyle(TravelStyle.RELAXED));
        assertEquals("Petualangan", presenter.formatStyle(TravelStyle.ADVENTURE));
    }
    @Test void calculatesStatus() {
        assertEquals("Upcoming", presenter.status(trip, LocalDate.of(2027,7,9)));
        assertEquals("Ongoing", presenter.status(trip, trip.startDate()));
        assertEquals("Ongoing", presenter.status(trip, trip.endDate()));
        assertEquals("Completed", presenter.status(trip, LocalDate.of(2027,7,13)));
    }
}
