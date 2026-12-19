package com.agrelius.placementeval.exceptions;

/**
 * Unchecked domain exception wrapping JDBC connectivity, migration, or SQL execution failures.
 */
public class DatabaseConnectionException extends RuntimeException {

    public DatabaseConnectionException(String message) {
        super(message);
    }

    public DatabaseConnectionException(String message, Throwable cause) {
        super(message, cause);
    }
}
