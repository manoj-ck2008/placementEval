package com.agrelius.placementeval.domain;

/**
 * Unchecked domain exception raised on duplicate attempt or duplicate response persistence conflicts.
 */
public class DuplicateAttemptException extends RuntimeException {

    public DuplicateAttemptException(String message) {
        super(message);
    }

    public DuplicateAttemptException(String message, Throwable cause) {
        super(message, cause);
    }
}
