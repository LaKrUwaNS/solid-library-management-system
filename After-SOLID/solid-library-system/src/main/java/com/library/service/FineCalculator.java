package com.library.service;

import com.library.model.FinePolicyType;
import com.library.service.fine.FineCalculationStrategy;
import com.library.service.fine.FinePolicyRegistry;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Computes overdue periods and delegates fine calculation to a registered
 * {@link FineCalculationStrategy} (OCP-compliant).
 */
public class FineCalculator {

    private final FinePolicyRegistry policyRegistry;

    public FineCalculator() {
        this(FinePolicyRegistry.withDefaults());
    }

    public FineCalculator(FinePolicyRegistry policyRegistry) {
        this.policyRegistry = policyRegistry;
    }

    public int calculateOverdueDays(LocalDate dueDate, LocalDate returnDate) {
        if (dueDate == null || returnDate == null) {
            throw new IllegalArgumentException("Due date and return date are required.");
        }
        long diff = ChronoUnit.DAYS.between(dueDate, returnDate);
        return diff > 0 ? (int) diff : 0;
    }

    public BigDecimal calculateFine(int overdueDays,
                                    FinePolicyType policyType,
                                    BigDecimal dailyRate,
                                    int graceDays,
                                    BigDecimal maxFineCap) {
        String key = policyType != null ? policyType.name() : "STANDARD";
        return calculateFine(overdueDays, key, dailyRate, graceDays, maxFineCap);
    }

    public BigDecimal calculateFine(int overdueDays,
                                    String policyName,
                                    BigDecimal dailyRate,
                                    int graceDays,
                                    BigDecimal maxFineCap) {
        if (overdueDays <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal safeRate = dailyRate != null ? dailyRate : BigDecimal.valueOf(1.50);
        BigDecimal safeCap = maxFineCap != null ? maxFineCap : BigDecimal.valueOf(50.00);
        FineCalculationStrategy strategy = policyRegistry.resolve(policyName);
        return strategy.calculateFine(overdueDays, safeRate, graceDays, safeCap);
    }
}
