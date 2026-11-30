package com.agrelius.placementeval;

import com.agrelius.placementeval.persistence.DatabaseConfig;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

/**
 * Standard non-Application entrypoint enabling JavaFX launch from classpath distributions and jpackage binaries.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        try {
            MainApp.main(args);
        } catch (Throwable ex) {
            writeCrashLog(ex);
            throw ex;
        }
    }

    static void writeCrashLog(Throwable ex) {
        try {
            Files.createDirectories(DatabaseConfig.USER_HOME_APP_DIR);
            Path logFile = DatabaseConfig.USER_HOME_APP_DIR.resolve("startup.log");
            StringWriter sw = new StringWriter();
            sw.append("=== ").append(Instant.now().toString()).append(" ===").append(System.lineSeparator());
            ex.printStackTrace(new PrintWriter(sw));
            Files.writeString(logFile, sw.toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // Avoid masking the original startup exception.
        }
    }
}
