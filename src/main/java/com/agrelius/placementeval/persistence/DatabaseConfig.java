package com.agrelius.placementeval.persistence;

import com.agrelius.placementeval.domain.DatabaseConnectionException;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable JDBC connection configuration supporting embedded H2 PostgreSQL mode and Supabase PostgreSQL.
 */
public final class DatabaseConfig {

    public static final int DEFAULT_MAX_POOL_SIZE = 8;
    public static final File DEFAULT_ENV_PATH = new File(".env");
    public static final File USER_HOME_APP_DIR = new File(
            System.getProperty("user.home", "."),
            ".meridian-placement-eval"
    );
    public static final File DEFAULT_H2_FILE = new File(
            new File(USER_HOME_APP_DIR, "data"),
            "meridian-placement-eval"
    );

    /**
     * Supported relational persistence backends.
     */
    public enum AdapterMode {
        H2,
        POSTGRES
    }

    private final AdapterMode mode;
    private final String jdbcUrl;
    private final String username;
    private final String password;
    private final int maxPoolSize;

    public DatabaseConfig(
            AdapterMode mode,
            String jdbcUrl,
            String username,
            String password,
            int maxPoolSize
    ) {
        this.mode = Objects.requireNonNull(mode, "mode must not be null");
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            throw new IllegalArgumentException("jdbcUrl must not be blank");
        }
        this.jdbcUrl = jdbcUrl;
        this.username = Objects.requireNonNull(username, "username must not be null");
        this.password = Objects.requireNonNull(password, "password must not be null");
        if (maxPoolSize < 1) {
            throw new IllegalArgumentException("maxPoolSize must be >= 1: " + maxPoolSize);
        }
        this.maxPoolSize = maxPoolSize;
    }

    public AdapterMode mode() {
        return mode;
    }

    public String jdbcUrl() {
        return jdbcUrl;
    }

    public String username() {
        return username;
    }

    public String password() {
        return password;
    }

    public int maxPoolSize() {
        return maxPoolSize;
    }

    public static DatabaseConfig load() {
        return load(false);
    }

    public static DatabaseConfig load(boolean forceOffline) {
        Map<String, String> overrides = new HashMap<>(System.getenv());
        if (forceOffline) {
            overrides.put("PLACEMENTEVAL_MODE", "h2");
        }
        File envPath = DEFAULT_ENV_PATH.isFile()
                ? DEFAULT_ENV_PATH
                : new File(USER_HOME_APP_DIR, ".env");
        return load(envPath, overrides);
    }

    public static DatabaseConfig load(File envFile, Map<String, String> envOverrides) {
        Map<String, String> merged = new HashMap<>();
        if (envFile != null && envFile.isFile()) {
            merged.putAll(parseDotEnv(envFile));
        }
        if (envOverrides != null) {
            for (Map.Entry<String, String> entry : envOverrides.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    merged.put(entry.getKey(), entry.getValue());
                }
            }
        }

        String modeVal = merged.get("PLACEMENTEVAL_MODE");
        String rawMode = (modeVal != null ? modeVal : "h2").trim().toLowerCase(Locale.ROOT);
        AdapterMode mode;
        switch (rawMode) {
            case "h2":
            case "offline":
                mode = AdapterMode.H2;
                break;
            case "postgres":
            case "postgresql":
            case "supabase":
                mode = AdapterMode.POSTGRES;
                break;
            default:
                throw new DatabaseConnectionException("Unsupported PLACEMENTEVAL_MODE: " + rawMode);
        }

        int poolSize = parsePoolSize(merged.get("PLACEMENTEVAL_POOL_SIZE"));

        if (mode == AdapterMode.H2) {
            String rawH2Url = merged.get("H2_DB_URL");
            if (rawH2Url == null || rawH2Url.isBlank()) {
                return h2File(DEFAULT_H2_FILE, poolSize);
            }
            String h2User = merged.get("H2_DB_USER");
            String h2Pass = merged.get("H2_DB_PASSWORD");
            return new DatabaseConfig(
                    AdapterMode.H2,
                    ensureH2PostgresFlags(rawH2Url.trim()),
                    h2User != null ? h2User : "sa",
                    h2Pass != null ? h2Pass : "",
                    poolSize
            );
        }

        String url = requireNonBlank(merged.get("SUPABASE_DB_URL"), "SUPABASE_DB_URL");
        String user = requireNonBlank(merged.get("SUPABASE_DB_USER"), "SUPABASE_DB_USER");
        String pass = requireNonBlank(merged.get("SUPABASE_DB_PASSWORD"), "SUPABASE_DB_PASSWORD");
        String secureUrl = enforcePostgresSslMode(url.trim());
        return new DatabaseConfig(AdapterMode.POSTGRES, secureUrl, user.trim(), pass, poolSize);
    }

    public static DatabaseConfig h2InMemory(String dbName, int maxPoolSize) {
        String safeName = requireNonBlank(dbName, "dbName").replaceAll("[^a-zA-Z0-9_-]", "_");
        String url = "jdbc:h2:mem:" + safeName
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1";
        return new DatabaseConfig(AdapterMode.H2, url, "sa", "", maxPoolSize);
    }

    public static DatabaseConfig h2File(File dbFilePath, int maxPoolSize) {
        Objects.requireNonNull(dbFilePath, "dbFilePath must not be null");
        String normalizedPath = dbFilePath.getAbsolutePath().replace('\\', '/');
        String url = "jdbc:h2:file:" + normalizedPath
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;AUTO_SERVER=TRUE";
        return new DatabaseConfig(AdapterMode.H2, url, "sa", "", maxPoolSize);
    }

    private static Map<String, String> parseDotEnv(File envFile) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(envFile), StandardCharsets.UTF_8))) {
            Map<String, String> values = new HashMap<>();
            String rawLine;
            while ((rawLine = reader.readLine()) != null) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eqIdx = line.indexOf('=');
                if (eqIdx <= 0) {
                    continue;
                }
                String key = line.substring(0, eqIdx).trim();
                String val = stripQuotes(line.substring(eqIdx + 1).trim());
                values.put(key, val);
            }
            return values;
        } catch (IOException ex) {
            throw new DatabaseConnectionException("Failed reading .env file: " + envFile, ex);
        }
    }

    private static String stripQuotes(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }

    private static String ensureH2PostgresFlags(String rawUrl) {
        StringBuilder sb = new StringBuilder(rawUrl);
        String upper = rawUrl.toUpperCase(Locale.ROOT);
        if (!upper.contains("MODE=POSTGRESQL")) {
            sb.append(";MODE=PostgreSQL");
        }
        if (!upper.contains("DATABASE_TO_LOWER=TRUE")) {
            sb.append(";DATABASE_TO_LOWER=TRUE");
        }
        if (!upper.contains("DEFAULT_NULL_ORDERING=HIGH")) {
            sb.append(";DEFAULT_NULL_ORDERING=HIGH");
        }
        if (upper.startsWith("JDBC:H2:FILE:") && !upper.contains("AUTO_SERVER=")) {
            sb.append(";AUTO_SERVER=TRUE");
        }
        return sb.toString();
    }

    private static String enforcePostgresSslMode(String url) {
        if (!url.startsWith("jdbc:postgresql://")) {
            throw new DatabaseConnectionException("SUPABASE_DB_URL must start with jdbc:postgresql://");
        }
        String lower = url.toLowerCase(Locale.ROOT);
        if (lower.contains("sslmode=")) {
            if (lower.contains("sslmode=disable") || lower.contains("sslmode=allow") || lower.contains("sslmode=prefer")) {
                throw new DatabaseConnectionException(
                        "Insecure PostgreSQL sslmode rejected; sslmode=require is mandatory for Supabase.");
            }
            return url;
        }
        return url.contains("?") ? url + "&sslmode=require" : url + "?sslmode=require";
    }

    private static int parsePoolSize(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEFAULT_MAX_POOL_SIZE;
        }
        try {
            int parsed = Integer.parseInt(raw.trim());
            return parsed >= 1 ? parsed : DEFAULT_MAX_POOL_SIZE;
        } catch (NumberFormatException ex) {
            throw new DatabaseConnectionException("Invalid PLACEMENTEVAL_POOL_SIZE: " + raw, ex);
        }
    }

    private static String requireNonBlank(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new DatabaseConnectionException("Missing required database configuration property: " + name);
        }
        return value;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof DatabaseConfig)) {
            return false;
        }
        DatabaseConfig that = (DatabaseConfig) other;
        return maxPoolSize == that.maxPoolSize
                && mode == that.mode
                && Objects.equals(jdbcUrl, that.jdbcUrl)
                && Objects.equals(username, that.username)
                && Objects.equals(password, that.password);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mode, jdbcUrl, username, password, maxPoolSize);
    }

    @Override
    public String toString() {
        return "DatabaseConfig[mode=" + mode + ", maxPoolSize=" + maxPoolSize + "]";
    }
}
