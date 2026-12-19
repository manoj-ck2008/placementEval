package com.agrelius.placementeval.exceptions;

/**
 * Checked exception raised when a candidate portfolio artifact fails proof-of-work validation.
 */
public class PortfolioValidationException extends Exception {

    public PortfolioValidationException(String message) {
        super(message);
    }

    public PortfolioValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
