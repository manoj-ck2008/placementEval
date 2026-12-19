package com.agrelius.placementeval;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import javafx.scene.image.PixelBuffer;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.Test;

/**
 * Phase 0 bootstrap smoke test verifying Java 21, JavaFX modules, SQL migrations on H2 PostgreSQL mode,
 * and bundled SIL-OFL font resources.
 */
class BootstrapSmokeTest {

    @Test
    void java21RuntimeIsActive() {
        assertTrue(Runtime.version().feature() >= 21, "Expected JDK 21 or newer");
    }

    @Test
    void javafxModulesAndClassesAreAvailable() {
        assertNotNull(StackPane.class.getName());
        assertNotNull(PixelBuffer.class.getName());
        assertTrue(ModuleLayer.boot().findModule("javafx.controls").isPresent(), "javafx.controls module missing");
        assertTrue(ModuleLayer.boot().findModule("javafx.graphics").isPresent(), "javafx.graphics module missing");
    }

    @Test
    void bundledFontResourcesAndLicensesExist() {
        List<String> expectedResources = List.of(
                "/fonts/fraunces_light.ttf",
                "/fonts/fraunces_regular.ttf",
                "/fonts/fraunces_semibold.ttf",
                "/fonts/fraunces_bold.ttf",
                "/fonts/fraunces_ofl.txt",
                "/fonts/manrope_light.ttf",
                "/fonts/manrope_regular.ttf",
                "/fonts/manrope_medium.ttf",
                "/fonts/manrope_semibold.ttf",
                "/fonts/manrope_bold.ttf",
                "/fonts/manrope_ofl.txt",
                "/fonts/JetBrainsMono-Regular.ttf",
                "/fonts/JetBrainsMono-Bold.ttf",
                "/fonts/JetBrainsMono-OFL.txt"
        );

        for (String path : expectedResources) {
            try (InputStream in = BootstrapSmokeTest.class.getResourceAsStream(path)) {
                assertNotNull(in, "Missing bundled font/license resource: " + path);
                assertTrue(in.readAllBytes().length > 0, "Empty resource: " + path);
            } catch (Exception e) {
                throw new AssertionError("Failed reading resource " + path, e);
            }
        }
    }

    @Test
    void sqlMigrationsExecuteCleanlyInH2PostgresMode() throws Exception {
        String v1 = readResource("/db/migrations/V001__initial_schema.sql");
        String v2 = readResource("/db/migrations/V002__seed_catalog.sql");
        String v3 = readResource("/db/migrations/V003__oop_syllabus_assessment.sql");

        String jdbcUrl = "jdbc:h2:mem:phase0_smoke;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH";
        try (Connection conn = DriverManager.getConnection(jdbcUrl, "sa", "");
             Statement st = conn.createStatement()) {
            st.execute(v1);
            st.execute(v2);
            st.execute(v3);

            assertEquals(12, queryInt(st, "SELECT COUNT(*) FROM users"));
            assertEquals(61, queryInt(st, "SELECT COUNT(*) FROM questions"));
            assertEquals(7, queryInt(st, "SELECT COUNT(DISTINCT question_type) FROM questions"));
            assertEquals(3, queryInt(st, "SELECT COUNT(*) FROM assessment_blueprints"));
            assertEquals(10, queryInt(st, "SELECT COUNT(*) FROM companies"));
            assertEquals(18, queryInt(st, "SELECT COUNT(*) FROM company_roles"));
            assertEquals(11, queryInt(st, "SELECT COUNT(*) FROM v_batch_leaderboard"));
            assertTrue(queryInt(st, "SELECT COUNT(*) FROM v_cohort_topic_weakness") >= 5);
            assertEquals(18, queryInt(st, "SELECT COUNT(*) FROM v_company_role_catalog"));
        }
    }

    private static String readResource(String path) throws Exception {
        try (InputStream in = BootstrapSmokeTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "Missing SQL migration resource: " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static int queryInt(Statement st, String sql) throws Exception {
        try (ResultSet rs = st.executeQuery(sql)) {
            assertTrue(rs.next());
            return rs.getInt(1);
        }
    }
}
