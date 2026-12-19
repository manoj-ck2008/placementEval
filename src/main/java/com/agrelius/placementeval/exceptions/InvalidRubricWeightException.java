package com.agrelius.placementeval.exceptions;

/**
 * Checked exception raised when question or blueprint rubric weights violate domain invariants.
 */
public class InvalidRubricWeightException extends Exception {

    public InvalidRubricWeightException(String message) {
        super(message);
    }

    public InvalidRubricWeightException(String message, Throwable cause) {
        super(message, cause);
    }
}
