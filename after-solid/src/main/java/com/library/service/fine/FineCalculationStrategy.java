package com.library.service.fine;

import java.math.BigDecimal;

/**
 * OCP abstraction for overdue fine calculation policies.
 * New fine policies can be added by implementing this interface without modifying
 * existing calculation logic.
 */
public interface FineCalculationStrategy {
    String getPolicyName();

    BigDecimal calculateFine(int overdueDays, BigDecimal dailyRate, int graceDays, BigDecimal maxFineCap);
}
