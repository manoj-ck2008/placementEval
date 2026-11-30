package com.agrelius.placementeval.auth;

/**
 * Unchecked authorization exception raised when an operation requires a different UserRole or active session.
 */
public class UnauthorizedRoleException extends RuntimeException {

    public UnauthorizedRoleException(String message) {
        super(message);
    }
}
