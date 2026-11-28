package org.delcom.ifs25048springboottravelplanner.usecase;

import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.ValidationException;
import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.regex.Pattern;

public final class TripValidation {
    private static final BigDecimal MAX_BUDGET = new BigDecimal("999999999999999");
    private static final Pattern DAY = Pattern.compile("(?im)^\\s*(?:Hari|Day)\\s+(\\d{1,2})\\s*[:.\\-–—]\\s*\\S");
    private TripValidation() {}

    public static void validate(Trip trip) throws ValidationException {
        if (trip == null) throw new ValidationException("Trip is required.");
        validate(new AiGeneratedTrip(trip.destination(), trip.startDate(), trip.endDate(),
                trip.style(), trip.summary(), trip.itinerary(), trip.estimatedBudget(),
                trip.packingList(), trip.tips()));
        if (trip.coverPath() != null && trip.coverPath().length() > 500)
            throw new ValidationException("Cover path is too long.");
    }
    public static void validate(AiGeneratedTrip draft) throws ValidationException {
        if (draft == null) throw new ValidationException("Trip content is required.");
        required(draft.destination(), 200, "Destination");
        if (draft.startDate() == null || draft.endDate() == null)
            throw new ValidationException("Start and end dates are required.");
        long days = ChronoUnit.DAYS.between(draft.startDate(), draft.endDate()) + 1;
        if (days < 1 || days > 30) throw new ValidationException("Trip duration must be 1–30 days.");
        if (draft.style() == null) throw new ValidationException("Travel style is required.");
        BigDecimal budget = draft.estimatedBudget();
        if (budget == null || budget.signum() <= 0 || budget.compareTo(MAX_BUDGET) > 0
                || budget.stripTrailingZeros().scale() > 0)
            throw new ValidationException("Budget must be a positive whole Rupiah amount (max 15 digits).");
        required(draft.summary(), 20000, "Summary");
        required(draft.itinerary(), 60000, "Itinerary");
        required(draft.packingList(), 20000, "Packing list");
        required(draft.tips(), 20000, "Tips");
        var matcher = DAY.matcher(draft.itinerary());
        int expected = 1;
        while (matcher.find()) {
            if (Integer.parseInt(matcher.group(1)) != expected++)
                throw new ValidationException("Itinerary days must be consecutive, starting at Hari 1.");
        }
        if (expected - 1 != days) throw new ValidationException("Itinerary must contain all trip days: Hari 1: ..., Hari 2: ...");
    }
    static String required(String value, int max, String label) throws ValidationException {
        if (value == null || value.isBlank() || value.trim().length() > max)
            throw new ValidationException(label + " is required (maximum " + max + " characters).");
        return value.trim();
    }
}
