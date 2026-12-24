package com.library.service;

import com.library.database.DatabaseConnectionManager;
import com.library.model.FinePolicyType;
import com.library.repository.SettingsRepository;
import com.library.util.ValidationUtil;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Loads and updates configurable library, borrowing, and fine settings.
 */
public class SettingsService {

    private final SettingsRepository settingsRepository;

    public SettingsService() {
        this(new SettingsRepository(new DatabaseConnectionManager()));
    }

    public SettingsService(SettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    public Map<String, String> loadSettings() {
        return settingsRepository.loadAllSettings();
    }

    public int getDefaultLoanDays() {
        String raw = loadSettings().get("borrowing.default_loan_days");
        try {
            return raw != null ? Integer.parseInt(raw.trim()) : 14;
        } catch (NumberFormatException ex) {
            return 14;
        }
    }

    public void saveSettings(String libraryName,
                             String libraryAddress,
                             String contactEmail,
                             String defaultLoanDays,
                             String maxLoansPerMember,
                             FinePolicyType finePolicy,
                             String dailyFineRate,
                             String graceDays,
                             String maxFineCap) {
        ValidationUtil.requireNonBlank(libraryName, "Library name");
        if (!ValidationUtil.isValidEmail(contactEmail)) {
            throw new IllegalArgumentException("Library contact email must be valid.");
        }
        int loanDays = parsePositiveInt(defaultLoanDays, "Default loan days", 1, 365);
        int maxLoans = parsePositiveInt(maxLoansPerMember, "Max active loans per member", 1, 50);
        BigDecimal rate = parseNonNegativeDecimal(dailyFineRate, "Daily fine rate");
        int grace = parseNonNegativeInt(graceDays, "Grace days", 0, 30);
        BigDecimal cap = parseNonNegativeDecimal(maxFineCap, "Max fine cap");

        Map<String, String> map = new LinkedHashMap<>();
        map.put("library.name", libraryName.trim());
        map.put("library.address", libraryAddress != null ? libraryAddress.trim() : "");
        map.put("library.contact_email", contactEmail.trim());
        map.put("borrowing.default_loan_days", String.valueOf(loanDays));
        map.put("borrowing.max_active_loans_per_member", String.valueOf(maxLoans));
        map.put("fine.policy_type", (finePolicy != null ? finePolicy : FinePolicyType.STANDARD).name());
        map.put("fine.daily_rate", rate.toPlainString());
        map.put("fine.grace_days", String.valueOf(grace));
        map.put("fine.max_fine_cap", cap.toPlainString());

        settingsRepository.saveSettings(map);
    }

    private int parsePositiveInt(String raw, String field, int min, int max) {
        try {
            int val = Integer.parseInt(ValidationUtil.requireNonBlank(raw, field));
            if (val < min || val > max) {
                throw new IllegalArgumentException(field + " must be between " + min + " and " + max + ".");
            }
            return val;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(field + " must be a whole number.");
        }
    }

    private int parseNonNegativeInt(String raw, String field, int min, int max) {
        return parsePositiveInt(raw, field, min, max);
    }

    private BigDecimal parseNonNegativeDecimal(String raw, String field) {
        try {
            BigDecimal val = new BigDecimal(ValidationUtil.requireNonBlank(raw, field));
            if (val.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(field + " cannot be negative.");
            }
            return val;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(field + " must be a valid decimal amount.");
        }
    }
}
