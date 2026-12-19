package com.agrelius.placementeval.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.auth.AuthService;
import com.agrelius.placementeval.concurrency.AutosaveSnapshot;
import com.agrelius.placementeval.domain.Attempt;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.ProjectType;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.io.HtmlCsvReportExporter;
import com.agrelius.placementeval.io.PdfReportExporter;
import com.agrelius.placementeval.persistence.DatabaseConfig;
import com.agrelius.placementeval.persistence.JdbcConnectionPool;
import com.agrelius.placementeval.persistence.JdbcPlacementRepository;
import com.agrelius.placementeval.persistence.SchemaMigrationRunner;
import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import com.agrelius.placementeval.scoring.PortfolioEvaluationSummary;
import com.agrelius.placementeval.service.AssessmentExecutionService;
import com.agrelius.placementeval.service.CareerAndPortfolioService;
import com.agrelius.placementeval.service.CareerAndPortfolioService.MatchBucket;
import com.agrelius.placementeval.ui.companies.CompanyMatcherView;
import com.agrelius.placementeval.ui.history.AttemptHistoryView;
import com.agrelius.placementeval.ui.leaderboard.BatchLeaderboardView;
import com.agrelius.placementeval.ui.portfolio.PortfolioHubView;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Headless-safe JavaFX integration tests for CompanyMatcherView, PortfolioHubView,
 * BatchLeaderboardView, and AttemptHistoryView.
 */
class CareerAndReportViewsModelTest {

    private static final UUID AARAV_LATEST_ATTEMPT_ID = UUID.fromString("90000000-0000-4000-8000-000000000001");

    @TempDir
    File tempDir;

    private JdbcConnectionPool pool;
    private JdbcPlacementRepository repository;
    private AuthService authService;
    private AssessmentExecutionService executionService;
    private CareerAndPortfolioService careerService;
    private UserProfile aarav;

    @BeforeAll
    static void initToolkit() {
        FxToolkitSupport.ensureStarted();
    }

    @BeforeEach
    void setUp() {
        DatabaseConfig config = DatabaseConfig.h2InMemory("career_ui_" + System.nanoTime(), 4);
        pool = new JdbcConnectionPool(config);
        new SchemaMigrationRunner(pool).migrate();
        repository = new JdbcPlacementRepository(pool);
        authService = new AuthService(repository);
        executionService = new AssessmentExecutionService(repository);
        careerService = new CareerAndPortfolioService(repository);
        aarav = authService.signInDemoCandidate();
    }

    @AfterEach
    void tearDown() {
        if (pool != null) {
            pool.close();
        }
    }

    @Test
    void companyMatcherViewClassifiesAndFiltersRoles() {
        CompanyMatcherView view = new CompanyMatcherView(careerService);
        view.loadForUser(aarav.id(), AARAV_LATEST_ATTEMPT_ID);

        assertFalse(view.currentDashboard().eligibleNow().isEmpty());
        assertFalse(view.currentDashboard().targetRoadmap().isEmpty());

        view.selectBucket(MatchBucket.ELIGIBLE_NOW);
        assertEquals(view.currentDashboard().eligibleNow().size(), view.visibleRecommendations().size());
        assertNotNull(view.selectedRecommendation());

        view.selectBucket(MatchBucket.TARGET_ROADMAP);
        assertEquals(view.currentDashboard().targetRoadmap().size(), view.visibleRecommendations().size());
        view.dispose();
    }

    @Test
    void portfolioHubViewValidatesAndRecalculatesPriOnMutation() {
        PortfolioHubView view = new PortfolioHubView(careerService);
        AtomicInteger changeEvents = new AtomicInteger(0);
        AtomicReference<PortfolioEvaluationSummary> latestSummary = new AtomicReference<>();
        view.setOnPortfolioChanged(summary -> {
            changeEvents.incrementAndGet();
            latestSummary.set(summary);
        });

        view.loadForUser(aarav.id());
        assertEquals(2, view.currentArtifacts().size());

        boolean rejected = view.submitFormValues(
                "Invalid Project",
                ProjectType.BACKEND_API,
                "Java, SQL",
                "Summary",
                "not-a-valid-url",
                null,
                "Detailed proof evidence text.",
                8
        );
        assertFalse(rejected);
        assertFalse(view.inlineErrorText().isBlank());

        boolean added = view.submitFormValues(
                "Telemetry Streamer",
                ProjectType.SYSTEMS_INFRA,
                "Java 21, Kafka, PostgreSQL, Docker",
                "High-throughput telemetry ingestion pipeline.",
                "https://github.com/aarav-sharma/telemetry-streamer",
                "https://telemetry.aarav.dev",
                "Benchmarked at 9,000 events/sec with automated chaos tests.",
                9
        );
        assertTrue(added);
        assertEquals(3, view.currentArtifacts().size());
        assertTrue(changeEvents.get() >= 2);
        assertEquals(3, latestSummary.get().totalProjects());

        PortfolioArtifact created = null;
        for (PortfolioArtifact a : view.currentArtifacts()) {
            if ("Telemetry Streamer".equals(a.title())) {
                created = a;
                break;
            }
        }
        assertNotNull(created);
        view.deleteArtifact(created.id());
        assertEquals(2, view.currentArtifacts().size());
        view.dispose();
    }

    @Test
    void batchLeaderboardViewLoadsAndFiltersSeededCandidates() {
        BatchLeaderboardView view = new BatchLeaderboardView(careerService);
        view.loadLeaderboard(aarav.id(), "CS-2026");

        assertEquals(11, view.displayedEntries().size());
        assertEquals(1, view.displayedEntries().get(0).batchRank());
        assertEquals("Diya Nair", view.displayedEntries().get(0).fullName());

        view.filterByBatch(BatchLeaderboardView.ALL_BATCHES);
        assertEquals(11, view.displayedEntries().size());
        view.dispose();
    }

    @Test
    void attemptHistoryViewExportsPdfHtmlCsvSnapshotsAndOpensReview() throws Exception {
        AttemptHistoryView view = new AttemptHistoryView(executionService, careerService);
        AtomicReference<PlacementReadinessReport> openedReport = new AtomicReference<>();
        view.setOnOpenSolutionReview(openedReport::set);

        view.loadForUser(aarav);
        TreeMap<Instant, Attempt> timeline = view.historyTimeline();
        assertEquals(2, timeline.size());
        assertNotNull(view.selectedAttempt());

        File pdfPath = view.exportSelectedAttempt(new PdfReportExporter(), new File(tempDir, "report.pdf"));
        byte[] pdfBytes = readBytes(pdfPath);
        assertTrue(new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII).startsWith("%PDF-"));

        File htmlPath = view.exportSelectedAttempt(
                new HtmlCsvReportExporter(HtmlCsvReportExporter.OutputFormat.HTML),
                new File(tempDir, "report.html"));
        String html = new String(readBytes(htmlPath), StandardCharsets.UTF_8);
        assertTrue(html.contains("Aarav Sharma"));

        File csvPath = view.exportSelectedAttempt(
                new HtmlCsvReportExporter(HtmlCsvReportExporter.OutputFormat.CSV),
                new File(tempDir, "report.csv"));
        String csv = new String(readBytes(csvPath), StandardCharsets.UTF_8);
        assertTrue(csv.contains("CS2026-001"));

        File snapPath = view.saveSelectedSnapshot(new File(tempDir, "attempt.mpe"));
        AutosaveSnapshot loaded = view.loadSnapshot(snapPath);
        assertEquals(view.selectedAttempt().id(), loaded.attemptId());
        assertFalse(view.toastMessage().isBlank());

        PlacementReadinessReport report = executionService.reconstructReport(view.selectedAttempt().id());
        assertNotNull(report);
        view.dispose();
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
}
