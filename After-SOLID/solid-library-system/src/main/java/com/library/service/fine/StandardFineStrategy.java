package com.library.service.fine;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class StandardFineStrategy implements FineCalculationStrategy {

    @Override
    public String getPolicyName() {
        return "STANDARD";
    }

    @Override
    public BigDecimal calculateFine(int overdueDays, BigDecimal dailyRate, int graceDays, BigDecimal maxFineCap) {
        if (overdueDays <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal computed = dailyRate.multiply(BigDecimal.valueOf(overdueDays));
        return applyCap(computed, maxFineCap);
    }

    static BigDecimal applyCap(BigDecimal computed, BigDecimal maxFineCap) {
        BigDecimal result = computed;
        if (maxFineCap != null && maxFineCap.compareTo(BigDecimal.ZERO) > 0 && result.compareTo(maxFineCap) > 0) {
            result = maxFineCap;
        }
        return result.setScale(2, RoundingMode.HALF_UP);
    }
}
