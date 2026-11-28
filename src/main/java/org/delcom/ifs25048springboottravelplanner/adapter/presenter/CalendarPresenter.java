package org.delcom.ifs25048springboottravelplanner.adapter.presenter;

import org.delcom.ifs25048springboottravelplanner.domain.entity.Trip;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class CalendarPresenter {
    private CalendarPresenter() {}
    public static int leadingDays(YearMonth month) {
        return month.atDay(1).getDayOfWeek().getValue() - 1;
    }
    public static List<Trip> onDate(List<Trip> trips, LocalDate date) {
        return trips.stream().filter(t -> !date.isBefore(t.startDate()) && !date.isAfter(t.endDate()))
            .sorted(Comparator.comparing(Trip::startDate).thenComparing(Trip::destination)).toList();
    }
    public static Optional<Trip> nextTrip(List<Trip> trips, LocalDate today) {
        return trips.stream().filter(t -> t.startDate().isAfter(today))
            .min(Comparator.comparing(Trip::startDate).thenComparing(Trip::destination));
    }
    public static long daysUntil(LocalDate today, LocalDate departure) {
        return ChronoUnit.DAYS.between(today, departure);
    }
    public static long dayNumber(Trip trip, LocalDate date) {
        return ChronoUnit.DAYS.between(trip.startDate(), date) + 1;
    }
}
