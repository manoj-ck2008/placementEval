package com.agrelius.placementeval.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.domain.DatabaseConnectionException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Integration and unit tests for DatabaseConfig, JdbcConnectionPool, and SchemaMigrationRunner.
 */
class DatabaseConfigAndMigrationTest {

    @TempDir
    Path tempDir;

    @Test
    void loadsH2ConfigFromDotEnvWithPostgresModeFlags() throws Exception {
        Path envFile = tempDir.resolve(".env");
        Files.writeString(envFile, """
                # Comment line
                PLACEMENTEVAL_MODE=h2
                H2_DB_URL=jdbc:h2:mem:cfg_test_db
                """);

        DatabaseConfig config = DatabaseConfig.load(envFile, Map.of());

        assertEquals(DatabaseConfig.AdapterMode.H2, config.mode());
        assertTrue(config.jdbcUrl().contains("MODE=PostgreSQL"));
        assertTrue(config.jdbcUrl().contains("DATABASE_TO_LOWER=TRUE"));
        assertTrue(config.jdbcUrl().contains("DEFAULT_NULL_ORDERING=HIGH"));
    }

    @Test
    void enforcesSslModeRequireAndEnvOverrideForPostgres() throws Exception {
        Path envFile = tempDir.resolve(".env");
        Files.writeString(envFile, """
                PLACEMENTEVAL_MODE=h2
                SUPABASE_DB_URL="jdbc:postgresql://db.example.supabase.co:5432/postgres"
                SUPABASE_DB_USER=postgres
                SUPABASE_DB_PASSWORD=secret-pass
                """);

        DatabaseConfig config = DatabaseConfig.load(
                envFile,
                Map.of("PLACEMENTEVAL_MODE", "postgres")
        );

        assertEquals(DatabaseConfig.AdapterMode.POSTGRES, config.mode());
        assertTrue(config.jdbcUrl().contains("sslmode=require"));
        assertEquals("postgres", config.username());
        assertEquals("secret-pass", config.password());
    }

    @Test
    void rejectsInsecureSslModeOrMissingCredentialsInPostgresMode() throws Exception {
        Path envFile = tempDir.resolve(".env");
        Files.writeString(envFile, """
                PLACEMENTEVAL_MODE=postgres
                SUPABASE_DB_URL=jdbc:postgresql://db.example.supabase.co:5432/postgres?sslmode=disable
                SUPABASE_DB_USER=postgres
                SUPABASE_DB_PASSWORD=secret-pass
                """);

        assertThrows(DatabaseConnectionException.class, () -> DatabaseConfig.load(envFile, Map.of()));

        Files.writeString(envFile, """
                PLACEMENTEVAL_MODE=postgres
                SUPABASE_DB_URL=jdbc:postgresql://db.example.supabase.co:5432/postgres
                SUPABASE_DB_USER=postgres
                """);
        assertThrows(DatabaseConnectionException.class, () -> DatabaseConfig.load(envFile, Map.of()));
    }

    @Test
    void connectionPoolBorrowsReleasesChecksHealthAndSupportsConcurrency() throws Exception {
        DatabaseConfig config = DatabaseConfig.h2InMemory("pool_test_" + System.nanoTime(), 4);
        try (JdbcConnectionPool pool = new JdbcConnectionPool(config)) {
            assertTrue(pool.isHealthy());

            Connection first = pool.borrow();
            assertNotNull(first);
            assertEquals(1, pool.activeCount());
            pool.release(first);
            assertEquals(0, pool.activeCount());
            assertEquals(1, pool.idleCount());

            Connection reused = pool.borrow();
            assertSame(first, reused);
            pool.release(reused);

            ExecutorService executor = Executors.newFixedThreadPool(6);
            try {
                List<Callable<Integer>> tasks = new ArrayList<>();
                for (int i = 0; i < 16; i++) {
                    tasks.add(() -> {
                        Connection conn = pool.borrow();
                        try (Statement st = conn.createStatement();
                             ResultSet rs = st.executeQuery("SELECT 42")) {
                            assertTrue(rs.next());
                            return rs.getInt(1);
                        } finally {
                            pool.release(conn);
                        }
                    });
                }
                List<Future<Integer>> futures = executor.invokeAll(tasks);
                for (Future<Integer> f : futures) {
                    assertEquals(42, f.get());
                }
            } finally {
                executor.shutdownNow();
            }
            assertEquals(0, pool.activeCount());
        }
    }

    @Test
    void schemaMigrationRunnerAppliesV001AndV002IdempotentlyAndUsesDatabaseMetaData() throws Exception {
        Path dbFile = tempDir.resolve("meridian-file-test");
        DatabaseConfig config = DatabaseConfig.h2File(dbFile, 4);

        try (JdbcConnectionPool pool = new JdbcConnectionPool(config)) {
            SchemaMigrationRunner runner = new SchemaMigrationRunner(pool);
            int firstRunCount = runner.migrate();
            assertEquals(3, firstRunCount);

            int secondRunCount = runner.migrate();
            assertEquals(0, secondRunCount);

            Connection conn = pool.borrow();
            try {
                DatabaseMetaData meta = conn.getMetaData();
                assertTrue(tableExists(meta, "users"));
                assertTrue(tableExists(meta, "questions"));
                assertTrue(tableExists(meta, "schema_migrations"));

                try (Statement st = conn.createStatement()) {
                    assertEquals(12, queryInt(st, "SELECT COUNT(*) FROM users"));
                    assertEquals(61, queryInt(st, "SELECT COUNT(*) FROM questions"));
                    assertEquals(3, queryInt(st, "SELECT COUNT(*) FROM schema_migrations"));
                    assertEquals(3, queryInt(st, "SELECT COUNT(*) FROM assessment_blueprints"));
                }
            } finally {
                pool.release(conn);
            }
        }
    }

    private static boolean tableExists(DatabaseMetaData meta, String tableName) throws Exception {
        try (ResultSet rs = meta.getTables(null, null, "%", new String[]{"TABLE"})) {
            while (rs.next()) {
                String found = rs.getString("TABLE_NAME");
                if (found != null && found.equalsIgnoreCase(tableName)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int queryInt(Statement st, String sql) throws Exception {
        try (ResultSet rs = st.executeQuery(sql)) {
            assertTrue(rs.next());
            return rs.getInt(1);
        }
    }
}
