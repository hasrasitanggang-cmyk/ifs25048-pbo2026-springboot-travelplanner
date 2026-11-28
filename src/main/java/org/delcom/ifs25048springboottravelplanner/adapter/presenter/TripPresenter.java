package org.delcom.ifs25048springboottravelplanner.adapter.presenter;

import org.delcom.ifs25048springboottravelplanner.domain.entity.Trip;
import org.delcom.ifs25048springboottravelplanner.domain.entity.TravelStyle;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

public final class TripPresenter {
    private static final Locale ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM uuuu", ID);

    public String formatBudget(BigDecimal amount) {
        var formatter = NumberFormat.getIntegerInstance(ID);
        return "Rp" + formatter.format(Objects.requireNonNull(amount));
    }

    public String formatDate(LocalDate date) { return DATE.format(Objects.requireNonNull(date)); }
    public String formatDateRange(Trip trip) {
        return formatDate(trip.startDate()) + " - " + formatDate(trip.endDate());
    }
    public String formatStyle(TravelStyle style) { return Objects.requireNonNull(style).getLabel(); }
    public String formatDuration(Trip trip) { return trip.durationDays() + " hari"; }

    public String status(Trip trip, LocalDate today) {
        if (trip.startDate().isAfter(today)) return "Upcoming";
        if (trip.endDate().isBefore(today)) return "Completed";
        return "Ongoing";
    }
}
