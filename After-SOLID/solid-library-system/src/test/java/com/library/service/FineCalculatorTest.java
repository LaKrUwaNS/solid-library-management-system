package com.library.service;

import com.library.model.FinePolicyType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class FineCalculatorTest {

    private final FineCalculator calculator = new FineCalculator();

    @Test
    void calculatesOverdueDaysCorrectly() {
        LocalDate due = LocalDate.of(2026, 12, 10);
        assertEquals(0, calculator.calculateOverdueDays(due, LocalDate.of(2026, 12, 8)));
        assertEquals(0, calculator.calculateOverdueDays(due, LocalDate.of(2026, 12, 10)));
        assertEquals(5, calculator.calculateOverdueDays(due, LocalDate.of(2026, 12, 15)));
    }

    @Test
    void standardPolicyMultipliesDaysByRate() {
        BigDecimal fine = calculator.calculateFine(4, FinePolicyType.STANDARD,
                new BigDecimal("1.50"), 0, new BigDecimal("50.00"));
        assertEquals(new BigDecimal("6.00"), fine);
    }

    @Test
    void tieredPolicyAppliesHigherRateAfterSevenDays() {
        // 7 * 2.00 + 3 * 3.00 = 14.00 + 9.00 = 23.00
        BigDecimal fine = calculator.calculateFine(10, FinePolicyType.TIERED,
                new BigDecimal("2.00"), 0, new BigDecimal("50.00"));
        assertEquals(new BigDecimal("23.00"), fine);
    }

    @Test
    void gracePeriodSubtractsGraceDays() {
        BigDecimal withinGrace = calculator.calculateFine(2, FinePolicyType.GRACE_PERIOD,
                new BigDecimal("2.00"), 2, new BigDecimal("50.00"));
        assertEquals(new BigDecimal("0.00"), withinGrace);

        BigDecimal beyondGrace = calculator.calculateFine(5, FinePolicyType.GRACE_PERIOD,
                new BigDecimal("2.00"), 2, new BigDecimal("50.00"));
        assertEquals(new BigDecimal("6.00"), beyondGrace);
    }

    @Test
    void capsFineAtConfiguredMaximum() {
        BigDecimal capped = calculator.calculateFine(100, FinePolicyType.STANDARD,
                new BigDecimal("2.00"), 0, new BigDecimal("25.00"));
        assertEquals(new BigDecimal("25.00"), capped);
    }
}
