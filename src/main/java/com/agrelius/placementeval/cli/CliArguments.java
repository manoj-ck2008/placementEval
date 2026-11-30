package com.agrelius.placementeval.cli;

import java.util.Locale;
import java.util.Objects;

/**
 * Command-line argument parser supporting launch mode, offline H2 adapter, and demo seed flags.
 */
public record CliArguments(
        LaunchMode mode,
        boolean offline,
        boolean seedDemo,
        boolean helpRequested,
        String batchFilter
) {
    /**
     * Supported desktop application startup modes.
     */
    public enum LaunchMode {
        INTERACTIVE,
        STUDENT,
        ADMIN
    }

    public CliArguments {
        Objects.requireNonNull(mode, "mode must not be null");
    }

    public static CliArguments parse(String[] args) {
        LaunchMode mode = LaunchMode.INTERACTIVE;
        boolean offline = false;
        boolean seedDemo = false;
        boolean helpRequested = false;
        String batchFilter = null;

        if (args == null) {
            return new CliArguments(mode, offline, seedDemo, helpRequested, batchFilter);
        }

        for (int i = 0; i < args.length; i++) {
            String token = args[i];
            if (token == null || token.isBlank()) {
                continue;
            }
            if (token.equals("--offline")) {
                offline = true;
            } else if (token.equals("--seed-demo")) {
                seedDemo = true;
            } else if (token.equals("--help") || token.equals("-h")) {
                helpRequested = true;
            } else if (token.startsWith("--mode=")) {
                mode = parseMode(token.substring("--mode=".length()));
            } else if (token.equals("--mode")) {
                if (i + 1 >= args.length) {
                    throw new IllegalArgumentException("Missing value after --mode. " + usageText());
                }
                mode = parseMode(args[++i]);
            } else if (token.startsWith("--batch=")) {
                batchFilter = requireBatchValue(token.substring("--batch=".length()));
            } else if (token.equals("--batch")) {
                if (i + 1 >= args.length) {
                    throw new IllegalArgumentException("Missing value after --batch. " + usageText());
                }
                batchFilter = requireBatchValue(args[++i]);
            } else {
                throw new IllegalArgumentException("Unknown CLI flag: " + token + ". " + usageText());
            }
        }
        return new CliArguments(mode, offline, seedDemo, helpRequested, batchFilter);
    }

    public static String usageText() {
        return "Usage: placementEval [--mode=interactive | --mode=student | --mode=admin] [--offline] [--seed-demo] [--batch=CODE] [--help]";
    }

    private static LaunchMode parseMode(String rawMode) {
        if (rawMode == null || rawMode.isBlank()) {
            throw new IllegalArgumentException("Mode must not be blank. " + usageText());
        }
        return switch (rawMode.trim().toLowerCase(Locale.ROOT)) {
            case "interactive" -> LaunchMode.INTERACTIVE;
            case "student", "candidate" -> LaunchMode.STUDENT;
            case "admin", "evaluator" -> LaunchMode.ADMIN;
            default -> throw new IllegalArgumentException("Invalid --mode value: " + rawMode + ". " + usageText());
        };
    }

    private static String requireBatchValue(String rawBatch) {
        if (rawBatch == null || rawBatch.isBlank()) {
            throw new IllegalArgumentException("Batch filter must not be blank. " + usageText());
        }
        return rawBatch.trim();
    }
}
