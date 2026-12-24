package com.library.service.fine;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Charges the base daily rate for the first 7 overdue days and 1.5x thereafter.
 */
public final class TieredFineStrategy implements FineCalculationStrategy {

    @Override
    public String getPolicyName() {
        return "TIERED";
    }

    @Override
    public BigDecimal calculateFine(int overdueDays, BigDecimal dailyRate, int graceDays, BigDecimal maxFineCap) {
        if (overdueDays <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal computed;
        if (overdueDays <= 7) {
            computed = dailyRate.multiply(BigDecimal.valueOf(overdueDays));
        } else {
            BigDecimal firstWeek = dailyRate.multiply(BigDecimal.valueOf(7));
            BigDecimal extraDays = BigDecimal.valueOf(overdueDays - 7);
            BigDecimal higherRate = dailyRate.multiply(BigDecimal.valueOf(1.5));
            computed = firstWeek.add(higherRate.multiply(extraDays));
        }
        return StandardFineStrategy.applyCap(computed, maxFineCap);
    }
}
