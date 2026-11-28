package org.delcom.ifs25048springboottravelplanner.adapter.presenter;

import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public final class BudgetPresenter {
    private BudgetPresenter() {}
    public record StyleBudget(TravelStyle style, long count, BigDecimal amount, BigDecimal percent) {}
    public record Summary(long count, BigDecimal total, BigDecimal average, List<StyleBudget> styles) {}

    public static Summary summarize(List<Trip> trips) {
        BigDecimal total = trips.stream().map(Trip::estimatedBudget).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal average = trips.isEmpty() ? BigDecimal.ZERO : total.divide(BigDecimal.valueOf(trips.size()), 0, RoundingMode.HALF_UP);
        List<StyleBudget> styles = new ArrayList<>();
        for (TravelStyle style : TravelStyle.values()) {
            List<Trip> matching = trips.stream().filter(t -> t.style() == style).toList();
            BigDecimal amount = matching.stream().map(Trip::estimatedBudget).reduce(BigDecimal.ZERO, BigDecimal::add);
            styles.add(new StyleBudget(style, matching.size(), amount, percentage(amount, total)));
        }
        return new Summary(trips.size(), total, average, List.copyOf(styles));
    }
    public static BigDecimal percentage(BigDecimal amount, BigDecimal total) {
        return total.signum() == 0 ? BigDecimal.ZERO : amount.multiply(BigDecimal.valueOf(100)).divide(total, 2, RoundingMode.HALF_UP);
    }
    public static BigDecimal dailyBudget(Trip trip) {
        return trip.estimatedBudget().divide(BigDecimal.valueOf(trip.durationDays()), 0, RoundingMode.HALF_UP);
    }
}
