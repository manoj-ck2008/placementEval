package com.agrelius.placementeval.exceptions;

/**
 * Checked exception raised when a timed assessment attempt reaches zero remaining seconds.
 */
public class AssessmentTimeExpiredException extends Exception {

    private final int elapsedSeconds;
    private final int allowedSeconds;

    public AssessmentTimeExpiredException(String message) {
        this(message, 0, 0);
    }

    public AssessmentTimeExpiredException(String message, int elapsedSeconds, int allowedSeconds) {
        super(message);
        this.elapsedSeconds = elapsedSeconds;
        this.allowedSeconds = allowedSeconds;
    }

    public AssessmentTimeExpiredException(String message, Throwable cause) {
        super(message, cause);
        this.elapsedSeconds = 0;
        this.allowedSeconds = 0;
    }

    public int elapsedSeconds() {
        return elapsedSeconds;
    }

    public int allowedSeconds() {
        return allowedSeconds;
    }
}
