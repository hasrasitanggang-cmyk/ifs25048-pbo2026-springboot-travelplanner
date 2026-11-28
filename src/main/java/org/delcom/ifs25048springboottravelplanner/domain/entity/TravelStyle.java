package org.delcom.ifs25048springboottravelplanner.domain.entity;

public enum TravelStyle {
    BUDGET("Hemat"), RELAXED("Santai"), ADVENTURE("Petualangan");

    private final String label;

    TravelStyle(String label) { this.label = label; }
    public String getLabel() { return label; }
}
