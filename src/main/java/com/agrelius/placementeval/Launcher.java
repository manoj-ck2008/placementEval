package com.agrelius.placementeval;

import com.agrelius.placementeval.persistence.DatabaseConfig;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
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
            File appDir = DatabaseConfig.USER_HOME_APP_DIR;
            if (!appDir.exists()) {
                appDir.mkdirs();
            }
            File logFile = new File(appDir, "startup.log");
            StringWriter sw = new StringWriter();
            sw.append("=== ").append(Instant.now().toString()).append(" ===").append(System.lineSeparator());
            ex.printStackTrace(new PrintWriter(sw));
            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(logFile), StandardCharsets.UTF_8))) {
                writer.write(sw.toString());
            }
        } catch (IOException ignored) {
            // Avoid masking the original startup exception.
        }
    }
}
