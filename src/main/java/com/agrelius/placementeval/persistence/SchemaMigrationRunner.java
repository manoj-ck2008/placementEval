package com.agrelius.placementeval.persistence;

import com.agrelius.placementeval.domain.DatabaseConnectionException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/**
 * Idempotent SQL migration runner using JDBC DatabaseMetaData and transactional migration tracking.
 */
public final class SchemaMigrationRunner {

    private static final class MigrationSpec {
        private final String version;
        private final String description;
        private final String resourcePath;

        private MigrationSpec(String version, String description, String resourcePath) {
            this.version = version;
            this.description = description;
            this.resourcePath = resourcePath;
        }

        private String version() {
            return version;
        }

        private String description() {
            return description;
        }

        private String resourcePath() {
            return resourcePath;
        }
    }

    private static final List<MigrationSpec> MIGRATIONS = java.util.Arrays.asList(
            new MigrationSpec("V001", "Initial normalized schema and analytical views", "/db/migrations/V001__initial_schema.sql"),
            new MigrationSpec("V002", "Seed catalog for users, questions, companies, and attempts", "/db/migrations/V002__seed_catalog.sql"),
            new MigrationSpec("V003", "Seed Object-Oriented Programming (26CS3PCOOP) syllabus assessment", "/db/migrations/V003__oop_syllabus_assessment.sql")
    );

    private static final String CREATE_MIGRATIONS_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS schema_migrations (\n"
            + "    version VARCHAR(32) PRIMARY KEY,\n"
            + "    description VARCHAR(160) NOT NULL,\n"
            + "    checksum VARCHAR(64) NOT NULL,\n"
            + "    applied_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP\n"
            + ")";

    private static final String CHECK_APPLIED_SQL =
            "SELECT checksum FROM schema_migrations WHERE version = ?";

    private static final String RECORD_MIGRATION_SQL =
            "INSERT INTO schema_migrations (version, description, checksum) VALUES (?, ?, ?)";

    private final JdbcConnectionPool pool;

    public SchemaMigrationRunner(JdbcConnectionPool pool) {
        this.pool = Objects.requireNonNull(pool, "pool must not be null");
    }

    /**
     * Applies any unapplied schema or seed migrations idempotently and returns the count applied in this run.
     */
    public int migrate() {
        Connection conn = pool.borrow();
        int appliedCount = 0;
        try {
            ensureMigrationsTable(conn);
            for (MigrationSpec spec : MIGRATIONS) {
                if (!isMigrationApplied(conn, spec.version())) {
                    if ("V002".equals(spec.version()) && isDatabaseAlreadySeeded(conn)) {
                        String checksum = sha256Hex(loadResource(spec.resourcePath()));
                        recordMigrationOnly(conn, spec, checksum);
                    } else {
                        applyMigration(conn, spec);
                    }
                    appliedCount++;
                }
            }
            return appliedCount;
        } catch (SQLException ex) {
            throw new DatabaseConnectionException("Database migration failed: " + ex.getMessage(), ex);
        } finally {
            pool.release(conn);
        }
    }

    private void ensureMigrationsTable(Connection conn) throws SQLException {
        if (tableExists(conn.getMetaData(), "schema_migrations")) {
            return;
        }
        try (Statement st = conn.createStatement()) {
            st.execute(CREATE_MIGRATIONS_TABLE_SQL);
        }
    }

    private boolean isMigrationApplied(Connection conn, String version) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(CHECK_APPLIED_SQL)) {
            ps.setString(1, version);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean isDatabaseAlreadySeeded(Connection conn) throws SQLException {
        if (!tableExists(conn.getMetaData(), "users")) {
            return false;
        }
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM users");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    private void recordMigrationOnly(Connection conn, MigrationSpec spec, String checksum) throws SQLException {
        boolean previousAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            insertMigrationRecord(conn, spec, checksum);
            conn.commit();
        } catch (SQLException ex) {
            rollbackQuietly(conn);
            throw ex;
        } finally {
            conn.setAutoCommit(previousAutoCommit);
        }
    }

    private void applyMigration(Connection conn, MigrationSpec spec) throws SQLException {
        String sqlScript = loadResource(spec.resourcePath());
        String checksum = sha256Hex(sqlScript);
        List<String> statements = splitSqlStatements(sqlScript);

        boolean previousAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            try (Statement st = conn.createStatement()) {
                for (String statement : statements) {
                    st.execute(statement);
                }
            }
            insertMigrationRecord(conn, spec, checksum);
            conn.commit();
        } catch (SQLException ex) {
            rollbackQuietly(conn);
            throw new DatabaseConnectionException(
                    "Failed applying migration " + spec.version() + ": " + ex.getMessage(), ex);
        } finally {
            conn.setAutoCommit(previousAutoCommit);
        }
    }

    private void insertMigrationRecord(Connection conn, MigrationSpec spec, String checksum) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(RECORD_MIGRATION_SQL)) {
            ps.setString(1, spec.version());
            ps.setString(2, spec.description());
            ps.setString(3, checksum);
            ps.executeUpdate();
        }
    }

    static boolean tableExists(DatabaseMetaData metaData, String targetTable) throws SQLException {
        try (ResultSet rs = metaData.getTables(null, null, "%", new String[]{"TABLE"})) {
            while (rs.next()) {
                String found = rs.getString("TABLE_NAME");
                if (found != null && found.equalsIgnoreCase(targetTable)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Splits SQL script into executable statements while ignoring semicolons inside single-quoted literals or comments.
     */
    static List<String> splitSqlStatements(String script) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;

        int len = script.length();
        for (int i = 0; i < len; i++) {
            char ch = script.charAt(i);
            char next = i + 1 < len ? script.charAt(i + 1) : '\0';

            if (inLineComment) {
                if (ch == '\n') {
                    inLineComment = false;
                    current.append(ch);
                }
                continue;
            }
            if (inBlockComment) {
                if (ch == '*' && next == '/') {
                    inBlockComment = false;
                    i++;
                }
                continue;
            }
            if (!inSingleQuote && ch == '-' && next == '-') {
                inLineComment = true;
                i++;
                continue;
            }
            if (!inSingleQuote && ch == '/' && next == '*') {
                inBlockComment = true;
                i++;
                continue;
            }
            if (ch == '\'') {
                current.append(ch);
                if (inSingleQuote && next == '\'') {
                    current.append(next);
                    i++;
                } else {
                    inSingleQuote = !inSingleQuote;
                }
                continue;
            }
            if (!inSingleQuote && ch == ';') {
                String trimmed = current.toString().trim();
                if (!trimmed.isEmpty()) {
                    statements.add(trimmed);
                }
                current.setLength(0);
                continue;
            }
            current.append(ch);
        }
        String tail = current.toString().trim();
        if (!tail.isEmpty()) {
            statements.add(tail);
        }
        return statements;
    }

    private static String loadResource(String path) {
        try (InputStream in = SchemaMigrationRunner.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new DatabaseConnectionException("Missing SQL migration resource: " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new DatabaseConnectionException("Unable to read SQL migration resource: " + path, ex);
        }
    }

    private static String sha256Hex(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(content.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private static void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
            // Preserve original exception
        }
    }
}
