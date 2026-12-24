package com.library.model;

public enum FinePolicyType {
    STANDARD,
    TIERED,
    GRACE_PERIOD;

    public static FinePolicyType fromString(String value) {
        if (value == null || value.isBlank()) {
            return STANDARD;
        }
        try {
            return FinePolicyType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return STANDARD;
        }
    }
}
