package com.library.service;

import com.library.model.FinePolicyType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Computes overdue periods and applicable fines from configurable settings.
 * <p>
 * INTENTIONAL INITIAL OCP VIOLATION:
 * Uses a conditional {@code switch} on {@link FinePolicyType}. Supporting any new
 * fine calculation rule (e.g., weekend-exempt or membership-tiered rates) requires
 * modifying this existing class instead of extending an open abstraction.
 */
public class FineCalculator {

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
        if (overdueDays <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal safeRate = dailyRate != null ? dailyRate : BigDecimal.valueOf(1.50);
        BigDecimal safeCap = maxFineCap != null ? maxFineCap : BigDecimal.valueOf(50.00);
        FinePolicyType effectivePolicy = policyType != null ? policyType : FinePolicyType.STANDARD;

        BigDecimal computed;
        switch (effectivePolicy) {
            case STANDARD -> computed = safeRate.multiply(BigDecimal.valueOf(overdueDays));
            case TIERED -> {
                // First 7 days at base rate; days beyond 7 at 1.5x rate
                if (overdueDays <= 7) {
                    computed = safeRate.multiply(BigDecimal.valueOf(overdueDays));
                } else {
                    BigDecimal firstWeek = safeRate.multiply(BigDecimal.valueOf(7));
                    BigDecimal extraDays = BigDecimal.valueOf(overdueDays - 7);
                    BigDecimal higherRate = safeRate.multiply(BigDecimal.valueOf(1.5));
                    computed = firstWeek.add(higherRate.multiply(extraDays));
                }
            }
            case GRACE_PERIOD -> {
                int chargeableDays = Math.max(0, overdueDays - Math.max(0, graceDays));
                computed = safeRate.multiply(BigDecimal.valueOf(chargeableDays));
            }
            default -> computed = safeRate.multiply(BigDecimal.valueOf(overdueDays));
        }

        if (safeCap.compareTo(BigDecimal.ZERO) > 0 && computed.compareTo(safeCap) > 0) {
            computed = safeCap;
        }
        return computed.setScale(2, RoundingMode.HALF_UP);
    }
}
