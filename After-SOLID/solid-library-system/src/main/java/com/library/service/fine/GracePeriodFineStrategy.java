package com.library.service.fine;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Waives configured grace days before charging the daily overdue rate.
 */
public final class GracePeriodFineStrategy implements FineCalculationStrategy {

    @Override
    public String getPolicyName() {
        return "GRACE_PERIOD";
    }

    @Override
    public BigDecimal calculateFine(int overdueDays, BigDecimal dailyRate, int graceDays, BigDecimal maxFineCap) {
        if (overdueDays <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        int chargeableDays = Math.max(0, overdueDays - Math.max(0, graceDays));
        BigDecimal computed = dailyRate.multiply(BigDecimal.valueOf(chargeableDays));
        return StandardFineStrategy.applyCap(computed, maxFineCap);
    }
}
