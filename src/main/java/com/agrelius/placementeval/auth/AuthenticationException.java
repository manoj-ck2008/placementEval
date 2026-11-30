package com.agrelius.placementeval.auth;

/**
 * Unchecked security exception raised on invalid credentials or invalid registration details.
 */
public class AuthenticationException extends RuntimeException {

    public AuthenticationException(String message) {
        super(message);
    }

    public AuthenticationException(String message, Throwable cause) {
        super(message, cause);
    }
}
