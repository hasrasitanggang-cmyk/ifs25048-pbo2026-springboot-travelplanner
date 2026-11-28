package org.delcom.ifs25048springboottravelplanner.domain.entity;

public enum TravelStyleFilter {
    ALL("Semua gaya", null),
    BUDGET("Hemat", TravelStyle.BUDGET),
    RELAXED("Santai", TravelStyle.RELAXED),
    ADVENTURE("Petualangan", TravelStyle.ADVENTURE);

    private final String label;
    private final TravelStyle style;

    TravelStyleFilter(String label, TravelStyle style) {
        this.label = label;
        this.style = style;
    }

    public String getLabel() { return label; }

    public boolean matches(Trip trip) {
        return trip != null && (style == null || style == trip.style());
    }
}
