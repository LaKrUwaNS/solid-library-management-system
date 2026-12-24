package com.library.util;

import java.security.SecureRandom;
import java.util.function.Predicate;

/**
 * Utility for normalizing, validating, and generating checksum-valid ISBN-13 identifiers.
 * <p>
 * <b>Important distinction:</b> A checksum-valid generated ISBN-13 is an internal/catalog
 * identifier candidate and is <i>not</i> an officially assigned or registered publishing ISBN.
 */
public final class IsbnUtil {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MAX_GENERATION_ATTEMPTS = 50;

    private IsbnUtil() {
    }

    /**
     * Removes permitted formatting characters (hyphens and whitespace).
     */
    public static String normalize(String isbn) {
        if (isbn == null) {
            return "";
        }
        return isbn.replaceAll("[\\s\\-]", "").trim();
    }

    /**
     * Validates that the supplied string is a well-formed ISBN-13 with a valid prefix (978 or 979)
     * and correct check digit.
     */
    public static boolean isValidIsbn13(String isbn) {
        String normalized = normalize(isbn);
        if (normalized.length() != 13 || !normalized.chars().allMatch(Character::isDigit)) {
            return false;
        }
        if (!normalized.startsWith("978") && !normalized.startsWith("979")) {
            return false;
        }
        int expectedCheckDigit = calculateCheckDigit(normalized.substring(0, 12));
        int actualCheckDigit = normalized.charAt(12) - '0';
        return expectedCheckDigit == actualCheckDigit;
    }

    /**
     * Computes the ISBN-13 check digit using the standard alternating 1 and 3 weighting algorithm.
     *
     * @param firstTwelveDigits exactly 12 ASCII digit characters
     * @return check digit in range 0..9
     */
    public static int calculateCheckDigit(String firstTwelveDigits) {
        if (firstTwelveDigits == null
                || firstTwelveDigits.length() != 12
                || !firstTwelveDigits.chars().allMatch(Character::isDigit)) {
            throw new IllegalArgumentException("Exactly 12 digits are required to calculate an ISBN-13 check digit.");
        }
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int digit = firstTwelveDigits.charAt(i) - '0';
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        int remainder = sum % 10;
        return (10 - remainder) % 10;
    }

    /**
     * Generates a formatted, checksum-valid ISBN-13 candidate using prefix {@code 978} or {@code 979}.
     */
    public static String generateIsbn13(String prefix) {
        String chosenPrefix = ("979".equals(prefix)) ? "979" : "978";
        StringBuilder first12 = new StringBuilder(chosenPrefix);
        for (int i = 0; i < 9; i++) {
            first12.append(RANDOM.nextInt(10));
        }
        int checkDigit = calculateCheckDigit(first12.toString());
        String raw = first12.toString() + checkDigit;
        return formatIsbn13(raw);
    }

    /**
     * Generates a checksum-valid ISBN-13 candidate that does not already exist according to {@code existsCheck}.
     */
    public static String generateUniqueIsbn13(String prefix, Predicate<String> existsCheck) {
        for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
            String candidate = generateIsbn13(prefix);
            if (existsCheck == null || !existsCheck.test(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique ISBN-13 candidate after " + MAX_GENERATION_ATTEMPTS + " attempts.");
    }

    /**
     * Formats a 13-digit normalized ISBN into a readable hyphenated form: {@code 978-X-XXXX-XXXX-X}.
     */
    public static String formatIsbn13(String normalized13Digits) {
        String clean = normalize(normalized13Digits);
        if (clean.length() != 13) {
            return normalized13Digits;
        }
        return clean.substring(0, 3) + "-"
                + clean.substring(3, 4) + "-"
                + clean.substring(4, 8) + "-"
                + clean.substring(8, 12) + "-"
                + clean.substring(12, 13);
    }

    /**
     * Validates an ISBN-13 and returns a descriptive error message when invalid, or {@code null} when valid.
     */
    public static String validateWithMessage(String isbn) {
        String normalized = normalize(isbn);
        if (normalized.isEmpty()) {
            return "ISBN is required.";
        }
        if (!normalized.chars().allMatch(Character::isDigit)) {
            return "ISBN must contain only digits (hyphens and spaces are permitted).";
        }
        if (normalized.length() != 13) {
            return "ISBN-13 must contain exactly 13 digits after removing hyphens and spaces.";
        }
        if (!normalized.startsWith("978") && !normalized.startsWith("979")) {
            return "ISBN-13 must begin with prefix 978 or 979.";
        }
        int expected = calculateCheckDigit(normalized.substring(0, 12));
        int actual = normalized.charAt(12) - '0';
        if (expected != actual) {
            return "Invalid ISBN-13 check digit (expected " + expected + ", found " + actual + ").";
        }
        return null;
    }
}
