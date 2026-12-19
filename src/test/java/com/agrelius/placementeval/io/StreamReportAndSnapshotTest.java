package com.agrelius.placementeval.io;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.concurrency.AutosaveSnapshot;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.domain.Company;
import com.agrelius.placementeval.domain.CompanyRole;
import com.agrelius.placementeval.domain.DifficultyTier;
import com.agrelius.placementeval.domain.MasteryStatus;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.ProjectType;
import com.agrelius.placementeval.domain.QuestionType;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.TopicMetric;
import com.agrelius.placementeval.domain.TraitAxis;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.domain.UserRole;
import com.agrelius.placementeval.persistence.CompanyRoleMatch;
import com.agrelius.placementeval.persistence.LeaderboardEntry;
import com.agrelius.placementeval.persistence.TopicCutoffGap;
import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import com.agrelius.placementeval.scoring.RemediationAction;
import com.agrelius.placementeval.scoring.ReviewEntry;
import java.io.BufferedInputStream;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StreamReportAndSnapshotTest {

    @TempDir
    File tempDir;

    @Test
    void pdfReportExporterWritesValidMultiPagePdfWithMagicHeader() throws Exception {
        ReportExportBundle bundle = sampleBundle();
        PdfReportExporter exporter = new PdfReportExporter();

        assertEquals("PDF", exporter.formatName());
        assertEquals("pdf", exporter.fileExtension());
        assertTrue(exporter.suggestFileName(bundle).endsWith(".pdf"));

        File pdfPath = new File(tempDir, exporter.suggestFileName(bundle));
        exporter.export(bundle, pdfPath);

        assertTrue(pdfPath.exists());
        byte[] bytes = readBytes(pdfPath);
        assertTrue(bytes.length > 1500, "Multi-page PDF should be non-trivial in size");

        byte[] header = new byte[5];
        System.arraycopy(bytes, 0, header, 0, 5);
        assertArrayEquals("%PDF-".getBytes(StandardCharsets.US_ASCII), header);
    }

    @Test
    void htmlAndCsvExportersWriteMultiSectionReportsViaBufferedStreams() throws Exception {
        ReportExportBundle bundle = sampleBundle();
        HtmlCsvReportExporter htmlExporter = new HtmlCsvReportExporter(HtmlCsvReportExporter.OutputFormat.HTML);
        HtmlCsvReportExporter csvExporter = new HtmlCsvReportExporter(HtmlCsvReportExporter.OutputFormat.CSV);

        File htmlPath = new File(tempDir, htmlExporter.suggestFileName(bundle));
        File csvPath = new File(tempDir, csvExporter.suggestFileName(bundle));

        htmlExporter.export(bundle, htmlPath);
        csvExporter.export(bundle, csvPath);

        String html = readUtf8(htmlPath);
        assertTrue(html.contains("Aarav Sharma"));
        assertTrue(html.contains("Placement Readiness Index"));
        assertTrue(html.contains("Stripe"));
        assertTrue(html.contains("Distributed Ledger"));
        assertTrue(html.contains("Operating Systems"));

        String csv = readUtf8(csvPath);
        assertTrue(csv.contains("CANDIDATE_SUMMARY"));
        assertTrue(csv.contains("TOPIC_METRICS"));
        assertTrue(csv.contains("PORTFOLIO_ARTIFACTS"));
        assertTrue(csv.contains("COMPANY_MATCHES"));
        assertTrue(csv.contains("REMEDIATION_ROADMAP"));
        assertTrue(csv.contains("CS2026-001"));
    }

    @Test
    void offlineSnapshotStoreRoundtripsBinaryAttemptSnapshotsAndRejectsCorruptData() throws Exception {
        OfflineSnapshotStore store = new OfflineSnapshotStore();
        UUID attemptId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID blueprintId = UUID.randomUUID();

        AttemptResponse r1 = new AttemptResponse(
                UUID.randomUUID(), attemptId, UUID.randomUUID(),
                UUID.randomUUID(), null, 5.0, 5.0, 42, false
        );
        AttemptResponse r2 = new AttemptResponse(
                UUID.randomUUID(), attemptId, UUID.randomUUID(),
                null, "PreparedStatement", 5.0, 5.0, 31, true
        );
        AutosaveSnapshot original = new AutosaveSnapshot(
                attemptId, userId, blueprintId, 1245, List.of(r1, r2), Instant.parse("2026-11-30T10:15:30Z")
        );

        File snapshotPath = new File(tempDir, "attempt_snapshot.bin");
        store.writeSnapshot(snapshotPath, original);
        assertTrue(snapshotPath.length() > 64);

        AutosaveSnapshot restored = store.readSnapshot(snapshotPath);
        assertEquals(original.attemptId(), restored.attemptId());
        assertEquals(original.userId(), restored.userId());
        assertEquals(original.blueprintId(), restored.blueprintId());
        assertEquals(original.elapsedSeconds(), restored.elapsedSeconds());
        assertEquals(original.capturedAt(), restored.capturedAt());
        assertEquals(2, restored.responses().size());
        assertEquals(r1.selectedOptionId(), restored.responses().get(0).selectedOptionId());
        assertEquals("PreparedStatement", restored.responses().get(1).rawTextAnswer());
        assertTrue(restored.responses().get(1).flagged());

        File corruptPath = new File(tempDir, "corrupt.bin");
        writeUtf8(corruptPath, "NOT_A_SNAPSHOT");
        assertThrows(IOException.class, () -> store.readSnapshot(corruptPath));
    }

    private static byte[] readBytes(File file) throws IOException {
        try (BufferedInputStream bis = new BufferedInputStream(new FileInputStream(file));
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = bis.read(buf)) != -1) {
                baos.write(buf, 0, n);
            }
            return baos.toByteArray();
        }
    }

    private static String readUtf8(File file) throws IOException {
        return new String(readBytes(file), StandardCharsets.UTF_8);
    }

    private static void writeUtf8(File file, String content) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write(content);
        }
    }

    private static ReportExportBundle sampleBundle() {
        UUID userId = UUID.fromString("10000000-0000-4000-8000-000000000002");
        UUID attemptId = UUID.fromString("90000000-0000-4000-8000-000000000001");
        UUID blueprintId = UUID.fromString("40000000-0000-4000-8000-000000000001");

        UserProfile candidate = new UserProfile(
                userId, "aarav.sharma@meridian.edu", "CS2026-001", "Aarav Sharma",
                UserRole.CANDIDATE, "CS-2026", "Computer Science", 8.75,
                "hash", "salt", Instant.now()
        );

        TopicMetric javaMetric = new TopicMetric(
                UUID.randomUUID(), attemptId, TopicDomain.CORE_JAVA, 16.2, 18.0, 90.0, MasteryStatus.STRENGTH
        );
        TopicMetric dsaMetric = new TopicMetric(
                UUID.randomUUID(), attemptId, TopicDomain.DSA, 11.2, 16.0, 70.0, MasteryStatus.DEVELOPING
        );
        TopicMetric osMetric = new TopicMetric(
                UUID.randomUUID(), attemptId, TopicDomain.OPERATING_SYSTEMS, 5.4, 12.0, 45.0, MasteryStatus.WEAKNESS
        );

        PlacementReadinessReport report = new PlacementReadinessReport(
                attemptId,
                userId,
                blueprintId,
                74.50,
                79.75,
                76.08,
                ReadinessBand.PLACEMENT_READY,
                true,
                Map.of(
                        TopicDomain.CORE_JAVA, javaMetric,
                        TopicDomain.DSA, dsaMetric,
                        TopicDomain.OPERATING_SYSTEMS, osMetric
                ),
                List.of(javaMetric),
                List.of(dsaMetric),
                List.of(osMetric),
                List.of(
                        new RemediationAction(TopicDomain.OPERATING_SYSTEMS, 45.0, 75.0, 30.0, MasteryStatus.WEAKNESS, "Review deadlocks and paging."),
                        new RemediationAction(TopicDomain.DSA, 70.0, 75.0, 5.0, MasteryStatus.DEVELOPING, "Drill graph shortest paths.")
                ),
                Map.of(
                        TraitAxis.ANALYTICAL_RIGOR, 88.0,
                        TraitAxis.OWNERSHIP, 92.0,
                        TraitAxis.SYSTEMS_THINKING, 74.0
                ),
                Set.of("Java 21", "PostgreSQL", "Redis"),
                List.of(
                        new ReviewEntry(
                                UUID.randomUUID(), QuestionType.MULTIPLE_CHOICE, TopicDomain.CORE_JAVA,
                                DifficultyTier.MEDIUM, "Virtual threads construct?", "A: Virtual Threads",
                                "A: Virtual Threads", 5.0, 5.0, true, false, 40,
                                "Virtual threads mount onto carrier threads.", MasteryStatus.STRENGTH
                        )
                )
        );

        List<PortfolioArtifact> artifacts = List.of(
                new PortfolioArtifact(
                        UUID.randomUUID(), userId, "Distributed Ledger", ProjectType.BACKEND_API,
                        "Java 21, PostgreSQL, Redis", "Double-entry ledger",
                        "https://github.com/aarav-sharma/ledger", "https://ledger.agrelius.dev",
                        "Load tested at 1,800 TPS.", 9, true, 88.5, Instant.now()
                )
        );

        Company stripe = new Company(
                UUID.randomUUID(), "Stripe", "TIER_1_FINTECH", "Payments Infrastructure", "2026 Campus", "Ledgers"
        );
        CompanyRole role = new CompanyRole(
                UUID.randomUUID(), stripe.id(), "Payments Systems Engineer", 86.0, 8.0,
                ProjectType.BACKEND_API, "Java, PostgreSQL", "36 - 44 LPA", "PostgreSQL SSI & Indexing"
        );
        List<CompanyRoleMatch> matches = List.of(
                new CompanyRoleMatch(
                        stripe, role, 76.08, 8.75, 9.92, 0.0, 10.0,
                        List.of(new TopicCutoffGap(TopicDomain.DSA, 82.0, 70.0, 12.0)),
                        true, false
                )
        );

        List<LeaderboardEntry> leaderboard = List.of(
                new LeaderboardEntry(1, UUID.randomUUID(), "CS2026-002", "Diya Nair", "CS-2026", "CS", 9.24, UUID.randomUUID(), 90.2, 93.0, 91.04, ReadinessBand.ELITE_READY, 2, 2),
                new LeaderboardEntry(2, userId, "CS2026-001", "Aarav Sharma", "CS-2026", "CS", 8.75, attemptId, 74.5, 79.75, 76.08, ReadinessBand.PLACEMENT_READY, 2, 1)
        );

        return new ReportExportBundle(candidate, report, artifacts, matches, leaderboard);
    }
}
