package com.library.repository;

/**
 * Unchecked wrapper for database persistence errors so failures are logged and surfaced cleanly.
 */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
