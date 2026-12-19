package com.agrelius.placementeval.e2e;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.auth.AuthService;
import com.agrelius.placementeval.auth.SessionContext;
import com.agrelius.placementeval.auth.UnauthorizedRoleException;
import com.agrelius.placementeval.concurrency.AutosaveSnapshot;
import com.agrelius.placementeval.concurrency.AutosaveSyncThread;
import com.agrelius.placementeval.concurrency.CountdownTimerThread;
import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.AssessmentTimeExpiredException;
import com.agrelius.placementeval.domain.Attempt;
import com.agrelius.placementeval.domain.Company;
import com.agrelius.placementeval.domain.CompanyRole;
import com.agrelius.placementeval.domain.DifficultyTier;
import com.agrelius.placementeval.domain.FillInBlankQuestion;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.ProjectType;
import com.agrelius.placementeval.domain.QuestionOption;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.RoleTopicCutoff;
import com.agrelius.placementeval.domain.TechStackCaseQuestion;
import com.agrelius.placementeval.domain.TimerUrgencyState;
import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.domain.UserRole;
import com.agrelius.placementeval.io.HtmlCsvReportExporter;
import com.agrelius.placementeval.io.OfflineSnapshotStore;
import com.agrelius.placementeval.io.PdfReportExporter;
import com.agrelius.placementeval.io.ReportExportBundle;
import com.agrelius.placementeval.persistence.CompanyRoleMatch;
import com.agrelius.placementeval.persistence.DatabaseConfig;
import com.agrelius.placementeval.persistence.JdbcConnectionPool;
import com.agrelius.placementeval.persistence.JdbcPlacementRepository;
import com.agrelius.placementeval.persistence.LeaderboardEntry;
import com.agrelius.placementeval.persistence.PlacementRepository;
import com.agrelius.placementeval.persistence.SchemaMigrationRunner;
import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import com.agrelius.placementeval.scoring.RemediationAction;
import com.agrelius.placementeval.scoring.ReviewEntry;
import com.agrelius.placementeval.scoring.ReviewFilterMode;
import com.agrelius.placementeval.scoring.SolutionReviewFilter;
import com.agrelius.placementeval.service.AdminStudioService;
import com.agrelius.placementeval.service.AssessmentExecutionService;
import com.agrelius.placementeval.service.CareerAndPortfolioService;
import com.agrelius.placementeval.ui.arena.ArenaSessionModel;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Zero-mock end-to-end integration test exercising the complete Meridian Placement Eval
 * workflow across H2 PostgreSQL mode, authentication, concurrency, scoring, streams, and Admin Studio.
 */
class EndToEndPlacementJourneyTest {

    private static final UUID FULL_STACK_BLUEPRINT_ID =
            UUID.fromString("40000000-0000-4000-8000-000000000001");

    private JdbcConnectionPool pool;
    private PlacementRepository repository;
    private AuthService authService;
    private SessionContext sessionContext;
    private AssessmentExecutionService assessmentService;
    private CareerAndPortfolioService careerService;
    private AdminStudioService adminService;

    @BeforeEach
    void setUp() {
        DatabaseConfig config = DatabaseConfig.h2InMemory("e2e_journey_" + System.nanoTime(), 4);
        pool = new JdbcConnectionPool(config);
        new SchemaMigrationRunner(pool).migrate();

        repository = new JdbcPlacementRepository(pool);
        authService = new AuthService(repository);
        sessionContext = new SessionContext();
        assessmentService = new AssessmentExecutionService(repository);
        careerService = new CareerAndPortfolioService(repository);
        adminService = new AdminStudioService(repository, sessionContext);
    }

    @AfterEach
    void tearDown() {
        if (pool != null) {
            pool.close();
        }
    }

    @Test
    void fullCandidateAndEvaluatorJourneyEndToEnd(@TempDir File tempDir) throws Exception {
        // 1. Verify Demo Student sign-in & RBAC guard blocking Candidate from Admin Studio
        UserProfile demoStudent = authService.signInDemoCandidate();
        assertEquals(UserRole.CANDIDATE, demoStudent.role());
        sessionContext.startSession(demoStudent);
        assertThrows(UnauthorizedRoleException.class, () -> adminService.listAllBlueprints());

        // Register and sign in a new Candidate in CS-2026
        UserProfile registered = authService.registerCandidate(
                "priya.sen@meridian.edu",
                "CS2026-099",
                "Priya Sen",
                "CS-2026",
                "Computer Science",
                8.90,
                "PriyaPass@2026"
        );
        UserProfile signedIn = authService.signIn("CS2026-099", "PriyaPass@2026");
        assertEquals(registered.id(), signedIn.id());
        sessionContext.startSession(signedIn);

        // 2. Load 30-item blueprint spanning all 7 question formats
        AssessmentBlueprint blueprint = assessmentService.findBlueprint(FULL_STACK_BLUEPRINT_ID);
        assertNotNull(blueprint);
        List<AssessmentQuestion> questions = assessmentService.loadOrderedQuestions(blueprint.id());
        assertEquals(30, questions.size());

        ArenaSessionModel arenaModel = new ArenaSessionModel(blueprint, questions);
        OfflineSnapshotStore snapshotStore = new OfflineSnapshotStore();
        File snapshotFile = new File(tempDir, "live_autosave.bin");

        CountDownLatch autosaveLatch = new CountDownLatch(1);
        AutosaveSyncThread autosaveThread = new AutosaveSyncThread(
                "e2e-autosave",
                snap -> {
                    try {
                        snapshotStore.writeSnapshot(snapshotFile, snap);
                        autosaveLatch.countDown();
                    } catch (IOException ex) {
                        throw new RuntimeException(ex);
                    }
                },
                err -> { }
        );
        autosaveThread.start();

        // Answer questions across all 7 types (mix of optimal, wrong, and flagged to create Weaknesses & Strengths)
        for (int i = 0; i < questions.size(); i++) {
            AssessmentQuestion q = questions.get(i);
            arenaModel.selectQuestion(i);
            if (q instanceof FillInBlankQuestion) {
                // Correct for first 3 FIBs, wrong for the rest
                String answer = i < 16 ? q.acceptedAnswer() : "WrongAnswer";
                arenaModel.recordTextAnswer(q.id(), answer);
            } else if (!q.options().isEmpty()) {
                boolean pickWrong = q.topicDomain() == TopicDomain.OPERATING_SYSTEMS
                        || q.topicDomain() == TopicDomain.SYSTEM_DESIGN;
                QuestionOption chosen = q.options().get(0);
                if (pickWrong) {
                    for (QuestionOption opt : q.options()) {
                        if (!opt.optimal()) {
                            chosen = opt;
                            break;
                        }
                    }
                } else {
                    QuestionOption optimal = q.findOptimalOption();
                    if (optimal != null) {
                        chosen = optimal;
                    }
                }
                arenaModel.recordOptionSelection(q.id(), chosen.id());
            }
            if (i % 5 == 0) {
                arenaModel.toggleFlag(q.id());
            }
        }

        // Verify QuestionNavigationStack backtrack history
        assertFalse(arenaModel.navigationStack().isEmpty());
        assertTrue(arenaModel.goBack() >= 0);

        UUID provisionalAttemptId = UUID.randomUUID();
        autosaveThread.enqueue(arenaModel.buildSnapshot(provisionalAttemptId, signedIn.id(), 45));
        assertTrue(autosaveLatch.await(3, TimeUnit.SECONDS));
        autosaveThread.stopAndJoin();
        assertFalse(autosaveThread.isAlive());
        assertTrue(snapshotFile.exists());

        AutosaveSnapshot restoredSnapshot = snapshotStore.readSnapshot(snapshotFile);
        assertEquals(30, restoredSnapshot.responses().size());

        // 3. CountdownTimerThread urgency transitions + AssessmentTimeExpiredException + clean join()
        List<TimerUrgencyState> urgencies = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch expiredLatch = new CountDownLatch(1);
        AtomicReference<AssessmentTimeExpiredException> expiredRef = new AtomicReference<>();

        CountdownTimerThread timerThread = new CountdownTimerThread(
                "e2e-timer",
                62,
                4L,
                (rem, elapsed, urgency) -> urgencies.add(urgency),
                ex -> {
                    expiredRef.set(ex);
                    expiredLatch.countDown();
                }
        );
        timerThread.start();
        assertTrue(expiredLatch.await(3, TimeUnit.SECONDS));
        timerThread.stopAndJoin();
        assertFalse(timerThread.isAlive());
        assertNotNull(expiredRef.get());
        assertTrue(urgencies.contains(TimerUrgencyState.AMBER));
        assertTrue(urgencies.contains(TimerUrgencyState.CRIMSON));

        // 4. Submit attempt atomically & verify PlacementReadinessReport + TopicMetrics + SolutionReviewFilter
        AssessmentExecutionService.SubmittedAttemptOutcome outcome = assessmentService.submitAttempt(
                signedIn.id(),
                blueprint.id(),
                arenaModel.startedAt(),
                Instant.now(),
                62,
                true,
                arenaModel.buildSubmissionResponses(provisionalAttemptId)
        );
        assertTrue(outcome.attempt().autoSubmitted());
        assertTrue(Modifier.isFinal(PlacementReadinessReport.class.getModifiers()));

        PlacementReadinessReport report = outcome.report();
        assertFalse(report.strengths().isEmpty());
        assertFalse(report.weaknesses().isEmpty());

        PriorityQueue<RemediationAction> roadmapQueue = report.remediationQueue();
        assertFalse(roadmapQueue.isEmpty());
        RemediationAction topAction = roadmapQueue.poll();
        if (!roadmapQueue.isEmpty()) {
            assertTrue(topAction.deficitPct() >= roadmapQueue.peek().deficitPct());
        }

        SolutionReviewFilter reviewFilter = new SolutionReviewFilter();
        List<ReviewEntry> allReview = reviewFilter.filter(report.reviewEntries(), ReviewFilterMode.ALL, report.weakTopics());
        List<ReviewEntry> flaggedReview = reviewFilter.filter(report.reviewEntries(), ReviewFilterMode.FLAGGED, report.weakTopics());
        List<ReviewEntry> weakReview = reviewFilter.filter(report.reviewEntries(), ReviewFilterMode.WEAK_TOPICS, report.weakTopics());
        assertEquals(30, allReview.size());
        assertFalse(flaggedReview.isEmpty());
        assertFalse(weakReview.isEmpty());

        // Chronological TreeMap history & report reconstruction
        TreeMap<Instant, Attempt> history = assessmentService.getChronologicalAttemptHistory(signedIn.id());
        assertEquals(1, history.size());
        PlacementReadinessReport reconstructed = assessmentService.reconstructReport(outcome.attempt().id());
        assertNotNull(reconstructed);
        assertEquals(report.compositePri(), reconstructed.compositePri(), 0.01);

        // 5. Add Candidate PortfolioArtifact, check CompanyRoleMatch & DENSE_RANK Leaderboard
        double priBeforePortfolio = outcome.attempt().compositePri();
        PortfolioArtifact artifact = careerService.addPortfolioArtifact(
                signedIn.id(),
                "Distributed Rate Limiter",
                ProjectType.BACKEND_API,
                "Java 21, PostgreSQL, Redis",
                "Sliding-window token bucket gateway with idempotent settlement.",
                "https://github.com/priya-sen/rate-limiter",
                "https://ratelimiter.agrelius.dev",
                "Benchmarked at 12,000 req/s with JUnit 5 chaos tests.",
                9
        );
        assertFalse(artifact.verifiedByEvaluator());

        Attempt afterPortfolioAdd = repository.findAttemptById(outcome.attempt().id());
        assertNotNull(afterPortfolioAdd);
        assertTrue(afterPortfolioAdd.portfolioScorePct() > 70.0);
        assertTrue(afterPortfolioAdd.compositePri() > priBeforePortfolio);

        CareerAndPortfolioService.CompanyEligibilityDashboard matcher =
                careerService.evaluateCompanyMatches(signedIn.id(), afterPortfolioAdd.id());
        assertTrue(matcher.eligibleNow().size() + matcher.withinReach().size() + matcher.targetRoadmap().size() >= 18);

        TreeSet<LeaderboardEntry> leaderboard = careerService.getBatchLeaderboard("CS-2026");
        boolean foundPriya = false;
        for (LeaderboardEntry entry : leaderboard) {
            if ("CS2026-099".equals(entry.rollNumber())) {
                foundPriya = true;
                break;
            }
        }
        assertTrue(foundPriya);

        // 6. Export multi-page PDF (%PDF-), HTML, and CSV via buffered streams
        List<CompanyRoleMatch> allMatches = repository.evaluateCompanyCutoffsForUser(signedIn.id(), afterPortfolioAdd.id());
        ReportExportBundle bundle = new ReportExportBundle(
                signedIn,
                reconstructed,
                careerService.listPortfolioArtifacts(signedIn.id()),
                allMatches,
                new ArrayList<>(leaderboard)
        );

        PdfReportExporter pdfExporter = new PdfReportExporter();
        File pdfOut = new File(tempDir, pdfExporter.suggestFileName(bundle));
        pdfExporter.export(bundle, pdfOut);
        byte[] pdfBytes = readBytes(pdfOut);
        assertTrue(pdfBytes.length > 1500);
        assertArrayEquals("%PDF-".getBytes(StandardCharsets.US_ASCII), new byte[]{
                pdfBytes[0], pdfBytes[1], pdfBytes[2], pdfBytes[3], pdfBytes[4]
        });

        HtmlCsvReportExporter htmlExporter = new HtmlCsvReportExporter(HtmlCsvReportExporter.OutputFormat.HTML);
        File htmlOut = new File(tempDir, htmlExporter.suggestFileName(bundle));
        htmlExporter.export(bundle, htmlOut);
        String html = new String(readBytes(htmlOut), StandardCharsets.UTF_8);
        assertTrue(html.contains("Priya Sen"));
        assertTrue(html.contains("Distributed Rate Limiter"));

        HtmlCsvReportExporter csvExporter = new HtmlCsvReportExporter(HtmlCsvReportExporter.OutputFormat.CSV);
        File csvOut = new File(tempDir, csvExporter.suggestFileName(bundle));
        csvExporter.export(bundle, csvOut);
        String csv = new String(readBytes(csvOut), StandardCharsets.UTF_8);
        assertTrue(csv.contains("CS2026-099"));
        assertTrue(csv.contains("REMEDIATION_ROADMAP"));

        // 7. Evaluator workflow: verify portfolio artifact, boost PRI, create TechStack question & CompanyRole, check Cohort Heatmap
        UserProfile evaluator = authService.signInDemoEvaluator();
        assertEquals(UserRole.EVALUATOR, evaluator.role());
        sessionContext.startSession(evaluator);

        adminService.setPortfolioVerified(artifact.id(), true);
        PortfolioArtifact verifiedArtifact = repository.findPortfolioProjectById(artifact.id());
        assertNotNull(verifiedArtifact);
        assertTrue(verifiedArtifact.verifiedByEvaluator());

        Attempt afterVerify = repository.findAttemptById(outcome.attempt().id());
        assertNotNull(afterVerify);
        assertTrue(afterVerify.portfolioScorePct() > afterPortfolioAdd.portfolioScorePct());
        assertTrue(afterVerify.compositePri() > afterPortfolioAdd.compositePri());
        assertEquals(ReadinessBand.fromPri(afterVerify.compositePri()), afterVerify.readinessBand());

        UUID newQId = UUID.randomUUID();
        AssessmentQuestion createdQ = adminService.createQuestion(new TechStackCaseQuestion(
                newQId,
                TopicDomain.SYSTEM_DESIGN,
                "Java 21, Kafka, PostgreSQL",
                DifficultyTier.HARD,
                5.0,
                "How do you prevent duplicate event processing in an outbox consumer?",
                "Use an idempotency key table inside the consumer DB transaction.",
                List.of(
                        new QuestionOption(UUID.randomUUID(), newQId, "A", "Idempotent outbox deduplication table", 1.0, "SYSTEMS_THINKING", true, 1),
                        new QuestionOption(UUID.randomUUID(), newQId, "B", "Ignore retries completely", 0.0, "SYSTEMS_THINKING", false, 2)
                )
        ));
        assertNotNull(repository.findQuestionById(createdQ.id()));

        Company firstCompany = adminService.listCompanies().get(0);
        UUID newRoleId = UUID.randomUUID();
        CompanyRole createdRole = adminService.createCompanyRole(new CompanyRole(
                newRoleId,
                firstCompany.id(),
                "Distributed Systems Graduate Engineer",
                78.0,
                7.5,
                ProjectType.BACKEND_API,
                "Java 21, PostgreSQL, Redis",
                "30 - 38 LPA",
                "Outbox Pattern & SSI Lab",
                List.of(new RoleTopicCutoff(UUID.randomUUID(), newRoleId, TopicDomain.SYSTEM_DESIGN, 75.0))
        ));
        assertNotNull(repository.findCompanyRoleById(createdRole.id()));

        AdminStudioService.CohortAnalyticsSummary analytics = adminService.getCohortAnalyticsSummary("CS-2026");
        assertTrue(analytics.candidateCount() >= 12);
        assertFalse(analytics.topicHeatmap().isEmpty());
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
