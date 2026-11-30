package com.agrelius.placementeval.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for CliArguments parsing across supported modes, flags, and invalid inputs.
 */
class CliArgumentsTest {

    @Test
    void parsesDefaultsWhenArgsEmptyOrNull() {
        CliArguments empty = CliArguments.parse(new String[0]);
        assertEquals(CliArguments.LaunchMode.INTERACTIVE, empty.mode());
        assertFalse(empty.offline());
        assertFalse(empty.seedDemo());
        assertFalse(empty.helpRequested());
        assertNull(empty.batchFilter());

        CliArguments fromNull = CliArguments.parse(null);
        assertEquals(empty, fromNull);
    }

    @Test
    void parsesAdminStudentOfflineAndSeedDemoFlags() {
        CliArguments admin = CliArguments.parse(new String[]{"--mode=admin", "--offline", "--seed-demo"});
        assertEquals(CliArguments.LaunchMode.ADMIN, admin.mode());
        assertTrue(admin.offline());
        assertTrue(admin.seedDemo());

        CliArguments student = CliArguments.parse(new String[]{"--mode", "student", "--batch=CS-2026"});
        assertEquals(CliArguments.LaunchMode.STUDENT, student.mode());
        assertFalse(student.offline());
        assertEquals("CS-2026", student.batchFilter());

        CliArguments evaluatorAlias = CliArguments.parse(new String[]{"--mode=evaluator", "--help"});
        assertEquals(CliArguments.LaunchMode.ADMIN, evaluatorAlias.mode());
        assertTrue(evaluatorAlias.helpRequested());
    }

    @Test
    void rejectsUnknownOrMalformedFlags() {
        assertThrows(IllegalArgumentException.class, () -> CliArguments.parse(new String[]{"--mode=superuser"}));
        assertThrows(IllegalArgumentException.class, () -> CliArguments.parse(new String[]{"--mode"}));
        assertThrows(IllegalArgumentException.class, () -> CliArguments.parse(new String[]{"--unknown-flag"}));
        assertTrue(CliArguments.usageText().contains("--mode=admin"));
    }
}
