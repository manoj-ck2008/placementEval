package com.agrelius.placementeval.persistence;

import com.agrelius.placementeval.domain.DatabaseConnectionException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * Thread-safe synchronized JDBC connection pool with connection validation and clean teardown.
 */
public final class JdbcConnectionPool implements AutoCloseable {

    private static final long BORROW_TIMEOUT_MS = 5_000L;
    private static final int VALIDATION_TIMEOUT_SEC = 2;

    private final DatabaseConfig config;
    private final Deque<Connection> idleConnections;
    private int activeCount;
    private boolean closed;

    public JdbcConnectionPool(DatabaseConfig config) {
        this.config = Objects.requireNonNull(config, "config must not be null");
        this.idleConnections = new ArrayDeque<>(config.maxPoolSize());
        this.activeCount = 0;
        this.closed = false;
    }

    public DatabaseConfig config() {
        return config;
    }

    /**
     * Borrows a healthy JDBC connection, waiting up to 5 seconds if the pool is at capacity.
     */
    public synchronized Connection borrow() {
        long deadline = System.currentTimeMillis() + BORROW_TIMEOUT_MS;
        while (!closed) {
            Connection reused = pollHealthyIdleConnection();
            if (reused != null) {
                activeCount++;
                return reused;
            }
            if (activeCount + idleConnections.size() < config.maxPoolSize()) {
                Connection created = openNewConnection();
                activeCount++;
                return created;
            }
            long remaining = deadline - System.currentTimeMillis();
            if (remaining <= 0) {
                throw new DatabaseConnectionException(
                        "Timed out waiting for a JDBC connection from pool (max=" + config.maxPoolSize() + ")");
            }
            try {
                wait(remaining);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new DatabaseConnectionException("Interrupted while waiting for JDBC connection", ex);
            }
        }
        throw new DatabaseConnectionException("JDBC connection pool is closed");
    }

    /**
     * Returns a connection to the pool after rolling back any uncommitted transaction and restoring auto-commit.
     */
    public synchronized void release(Connection connection) {
        if (connection == null) {
            return;
        }
        if (activeCount > 0) {
            activeCount--;
        }
        if (closed || !isUsable(connection) || idleConnections.size() >= config.maxPoolSize()) {
            closeQuietly(connection);
            notifyAll();
            return;
        }
        try {
            if (!connection.getAutoCommit()) {
                connection.rollback();
                connection.setAutoCommit(true);
            }
            idleConnections.addLast(connection);
        } catch (SQLException ex) {
            closeQuietly(connection);
        }
        notifyAll();
    }

    /**
     * Verifies database connectivity by borrowing a connection and executing SELECT 1.
     */
    public boolean isHealthy() {
        Connection conn = null;
        try {
            conn = borrow();
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT 1")) {
                return rs.next() && rs.getInt(1) == 1;
            }
        } catch (SQLException ex) {
            return false;
        } catch (RuntimeException ex) {
            return false;
        } finally {
            release(conn);
        }
    }

    public synchronized int idleCount() {
        return idleConnections.size();
    }

    public synchronized int activeCount() {
        return activeCount;
    }

    public synchronized boolean isClosed() {
        return closed;
    }

    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;
        while (!idleConnections.isEmpty()) {
            closeQuietly(idleConnections.removeFirst());
        }
        notifyAll();
    }

    private Connection pollHealthyIdleConnection() {
        while (!idleConnections.isEmpty()) {
            Connection candidate = idleConnections.removeFirst();
            if (isUsable(candidate)) {
                try {
                    if (!candidate.getAutoCommit()) {
                        candidate.setAutoCommit(true);
                    }
                    return candidate;
                } catch (SQLException ignored) {
                    closeQuietly(candidate);
                }
            } else {
                closeQuietly(candidate);
            }
        }
        return null;
    }

    private Connection openNewConnection() {
        try {
            Connection conn = DriverManager.getConnection(config.jdbcUrl(), config.username(), config.password());
            conn.setAutoCommit(true);
            return conn;
        } catch (SQLException ex) {
            throw new DatabaseConnectionException("Failed opening JDBC connection to " + config.mode(), ex);
        }
    }

    private static boolean isUsable(Connection connection) {
        try {
            return !connection.isClosed() && connection.isValid(VALIDATION_TIMEOUT_SEC);
        } catch (SQLException ex) {
            return false;
        }
    }

    private static void closeQuietly(Connection connection) {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException ignored) {
            // Ignored during pool teardown
        }
    }
}
