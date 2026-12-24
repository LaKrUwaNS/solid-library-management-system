package com.library.service;

import com.library.model.Fine;
import com.library.model.FinePayment;
import com.library.model.FinePolicyType;
import com.library.model.Loan;
import com.library.repository.FineRepository;
import com.library.repository.SettingsRepository;
import com.library.util.ValidationUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * SRP service dedicated solely to fine queries, fine previews, and payment recording.
 */
public class FineService {

    private final FineRepository fineRepository;
    private final SettingsRepository settingsRepository;
    private final FineCalculator fineCalculator;

    public FineService(FineRepository fineRepository,
                       SettingsRepository settingsRepository,
                       FineCalculator fineCalculator) {
        this.fineRepository = fineRepository;
        this.settingsRepository = settingsRepository;
        this.fineCalculator = fineCalculator;
    }

    public List<Fine> loadFines(String statusFilter, String keyword) {
        return fineRepository.findFines(statusFilter, keyword);
    }

    public List<FinePayment> loadPaymentsForFine(int fineId) {
        return fineRepository.findPaymentsByFineId(fineId);
    }

    public void recordFinePayment(int fineId, BigDecimal amount, String method,
                                  Integer receivedByUserId, String notes) {
        if (fineId <= 0) {
            throw new IllegalArgumentException("Select a fine record first.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero.");
        }
        String effectiveMethod = ValidationUtil.isBlank(method) ? "CASH" : method.trim().toUpperCase();
        fineRepository.recordPaymentTransactional(fineId, amount, effectiveMethod, receivedByUserId, notes);
    }

    public BigDecimal previewCurrentFine(Loan loan, LocalDate asOfDate) {
        if (loan == null) {
            return BigDecimal.ZERO;
        }
        int overdueDays = fineCalculator.calculateOverdueDays(loan.getDueDate(), asOfDate);
        Map<String, String> settings = settingsRepository.loadAllSettings();
        FinePolicyType policy = FinePolicyType.fromString(settings.get("fine.policy_type"));
        BigDecimal dailyRate = parseDecimal(settings.get("fine.daily_rate"), BigDecimal.valueOf(1.50));
        int graceDays = parseInt(settings.get("fine.grace_days"), 1);
        BigDecimal maxCap = parseDecimal(settings.get("fine.max_fine_cap"), BigDecimal.valueOf(50.00));
        return fineCalculator.calculateFine(overdueDays, policy, dailyRate, graceDays, maxCap);
    }

    private int parseInt(String raw, int fallback) {
        try {
            return raw != null && !raw.isBlank() ? Integer.parseInt(raw.trim()) : fallback;
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private BigDecimal parseDecimal(String raw, BigDecimal fallback) {
        try {
            return raw != null && !raw.isBlank() ? new BigDecimal(raw.trim()) : fallback;
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
