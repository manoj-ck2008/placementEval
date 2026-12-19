package com.agrelius.placementeval.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.auth.AuthService;
import com.agrelius.placementeval.auth.SessionContext;
import com.agrelius.placementeval.auth.UnauthorizedRoleException;
import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.Attempt;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.PortfolioValidationException;
import com.agrelius.placementeval.domain.ProjectType;
import com.agrelius.placementeval.domain.QuestionType;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.persistence.CohortTopicWeakness;
import com.agrelius.placementeval.persistence.DatabaseConfig;
import com.agrelius.placementeval.persistence.JdbcConnectionPool;
import com.agrelius.placementeval.persistence.JdbcPlacementRepository;
import com.agrelius.placementeval.persistence.LeaderboardEntry;
import com.agrelius.placementeval.persistence.SchemaMigrationRunner;
import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import com.agrelius.placementeval.scoring.ReviewEntry;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * End-to-end service orchestration tests against H2 MODE=PostgreSQL covering:
 * assessment execution -> scoring -> portfolio CRUD -> company cutoff matching -> admin verification.
 */
class ServiceOrchestrationIntegrationTest {

    private static final UUID BLUEPRINT_2_ID = UUID.fromString("40000000-0000-4000-8000-000000000002");
    private static final UUID AARAV_LATEST_ATTEMPT_ID = UUID.fromString("90000000-0000-4000-8000-000000000001");

    private JdbcConnectionPool pool;
    private JdbcPlacementRepository repository;
    private AuthService authService;
    private SessionContext sessionContext;
    private AssessmentExecutionService assessmentService;
    private CareerAndPortfolioService careerService;
    private AdminStudioService adminService;

    @BeforeEach
    void setUp() {
        DatabaseConfig config = DatabaseConfig.h2InMemory("service_e2e_" + System.nanoTime(), 4);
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
    void fullCandidateAndEvaluatorWorkflowEndToEnd() throws Exception {
        // 1. Register a fresh Candidate and verify AdminStudioService blocks Candidate access
        UserProfile candidate = authService.registerCandidate(
                "ishaan.kapoor@meridian.edu",
                "CS2026-077",
                "Ishaan Kapoor",
                "CS-2026",
                "Computer Science",
                8.85,
                "Meridian#2026"
        );
        sessionContext.startSession(candidate);
        assertThrows(UnauthorizedRoleException.class, () -> adminService.getCohortAnalyticsSummary("CS-2026"));

        // 2. Add a validated PortfolioArtifact (and verify invalid URL throws PortfolioValidationException)
        assertThrows(PortfolioValidationException.class, () -> careerService.addPortfolioArtifact(
                candidate.id(),
                "Bad URL Project",
                ProjectType.BACKEND_API,
                "Java, PostgreSQL",
                "Summary",
                "ftp://invalid-url",
                null,
                "Proof notes with sufficient detail",
                8
        ));

        PortfolioArtifact artifact = careerService.addPortfolioArtifact(
                candidate.id(),
                "Distributed Rate Limiter",
                ProjectType.BACKEND_API,
                "Java 21, PostgreSQL, Redis, Docker",
                "Sliding window distributed rate limiter using atomic Lua and Postgres audit log.",
                "https://github.com/ishaan-k/rate-limiter",
                "https://ratelimit.ishaan.dev",
                "Sustained 12,000 req/sec in k6 load benchmarks with zero 5xx errors.",
                9
        );
        assertFalse(artifact.verifiedByEvaluator());
        assertTrue(artifact.computedScore() > 70.0);

        // 3. Load Blueprint 2 questions and submit optimal responses through AssessmentExecutionService
        List<AssessmentBlueprint> blueprints = assessmentService.listPublishedBlueprints();
        assertEquals(3, blueprints.size());

        List<AssessmentQuestion> questions = assessmentService.loadOrderedQuestions(BLUEPRINT_2_ID);
        assertEquals(14, questions.size());

        List<AttemptResponse> responses = new ArrayList<>();
        for (AssessmentQuestion q : questions) {
            if (q.acceptedAnswer() != null) {
                responses.add(new AttemptResponse(
                        UUID.randomUUID(), UUID.randomUUID(), q.id(),
                        null, q.acceptedAnswer(), 0.0, 0.0, 25, false
                ));
            } else {
                UUID optId = q.findOptimalOption().id();
                responses.add(new AttemptResponse(
                        UUID.randomUUID(), UUID.randomUUID(), q.id(),
                        optId, null, 0.0, 0.0, 25, false
                ));
            }
        }

        AssessmentExecutionService.SubmittedAttemptOutcome outcome = assessmentService.submitAttempt(
                candidate.id(),
                BLUEPRINT_2_ID,
                Instant.now().minusSeconds(400),
                Instant.now(),
                400,
                false,
                responses
        );
        assertEquals(100.0, outcome.report().testScorePct(), 0.01);
        assertEquals(ReadinessBand.ELITE_READY, outcome.attempt().readinessBand());

        // 4. Reconstruct report and chronological TreeMap history
        TreeMap<Instant, Attempt> history = assessmentService.getChronologicalAttemptHistory(candidate.id());
        assertEquals(1, history.size());

        PlacementReadinessReport reconstructed = assessmentService.reconstructReport(outcome.attempt().id());
        assertNotNull(reconstructed);
        assertEquals(outcome.report().compositePri(), reconstructed.compositePri(), 0.01);
        assertEquals(14, reconstructed.reviewEntries().size());

        // 5. Evaluate CompanyRoleMatch buckets and Leaderboard
        CareerAndPortfolioService.CompanyEligibilityDashboard dashboard =
                careerService.evaluateCompanyMatches(candidate.id(), outcome.attempt().id());
        assertFalse(dashboard.eligibleNow().isEmpty());

        TreeSet<LeaderboardEntry> leaderboard = careerService.getBatchLeaderboard("CS-2026");
        boolean candidateOnBoard = false;
        for (LeaderboardEntry entry : leaderboard) {
            if (entry.userId().equals(candidate.id())) {
                candidateOnBoard = true;
                break;
            }
        }
        assertTrue(candidateOnBoard);

        // 6. Evaluator signs in, verifies portfolio artifact -> candidate's PRI increases!
        double priBeforeVerify = repository.findAttemptById(outcome.attempt().id()).compositePri();
        UserProfile evaluator = authService.signInDemoEvaluator();
        sessionContext.startSession(evaluator);

        adminService.setPortfolioVerified(artifact.id(), true);
        double priAfterVerify = repository.findAttemptById(outcome.attempt().id()).compositePri();
        assertTrue(priAfterVerify > priBeforeVerify, "Verifying portfolio artifact should boost latest PRI");

        AdminStudioService.CohortAnalyticsSummary analytics = adminService.getCohortAnalyticsSummary("CS-2026");
        assertTrue(analytics.candidateCount() >= 12);
        assertFalse(analytics.topicHeatmap().isEmpty());
        boolean hasSysDesign = false;
        for (CohortTopicWeakness w : analytics.topicHeatmap()) {
            if (w.topicDomain() == TopicDomain.SYSTEM_DESIGN) {
                hasSysDesign = true;
                break;
            }
        }
        assertTrue(hasSysDesign);
    }

    @Test
    void reconstructsSeededHistoricalAttemptForDemoStudent() {
        PlacementReadinessReport report = assessmentService.reconstructReport(AARAV_LATEST_ATTEMPT_ID);
        assertNotNull(report);
        assertEquals(74.50, report.testScorePct(), 0.01);
        assertEquals(79.75, report.portfolioScorePct(), 0.01);
        assertEquals(76.08, report.compositePri(), 0.01);
        assertEquals(ReadinessBand.PLACEMENT_READY, report.readinessBand());
        assertFalse(report.strengths().isEmpty());
        assertFalse(report.weaknesses().isEmpty());
        assertEquals(15, report.reviewEntries().size());
        Set<QuestionType> seenTypes = new HashSet<>();
        for (ReviewEntry entry : report.reviewEntries()) {
            seenTypes.add(entry.questionType());
        }
        assertEquals(7, seenTypes.size());
        assertTrue(report.traitProfile().size() >= 4);

        UUID earlierAttemptId = UUID.fromString("90000000-0000-4000-8000-000000000012");
        PlacementReadinessReport earlier = assessmentService.reconstructReport(earlierAttemptId);
        assertNotNull(earlier);
        assertEquals(14, earlier.reviewEntries().size());
        assertEquals(65.75, earlier.compositePri(), 0.01);
    }

    @Test
    void oopSyllabusBlueprintExecutesAndGradesAcrossAllFiveUnits() throws Exception {
        UUID oopBlueprintId = UUID.fromString("40000000-0000-4000-8000-000000000003");
        AssessmentBlueprint blueprint = assessmentService.findBlueprint(oopBlueprintId);
        assertNotNull(blueprint);
        assertTrue(blueprint.title().contains("26CS3PCOOP"));

        List<AssessmentQuestion> questions = assessmentService.loadOrderedQuestions(oopBlueprintId);
        assertEquals(25, questions.size());
        for (int unit = 1; unit <= 5; unit++) {
            String prefix = "Unit " + unit + ":";
            int count = 0;
            for (AssessmentQuestion q : questions) {
                if (q.techStack().startsWith(prefix)) {
                    count++;
                }
            }
            assertEquals(5, count, "Expected 5 questions for " + prefix);
        }

        UserProfile demoStudent = authService.signInDemoCandidate();
        List<AttemptResponse> responses = new ArrayList<>();
        for (AssessmentQuestion q : questions) {
            if (q.acceptedAnswer() != null) {
                responses.add(new AttemptResponse(
                        UUID.randomUUID(), UUID.randomUUID(), q.id(),
                        null, q.acceptedAnswer(), 0.0, 0.0, 20, false
                ));
            } else {
                UUID optId = q.findOptimalOption().id();
                responses.add(new AttemptResponse(
                        UUID.randomUUID(), UUID.randomUUID(), q.id(),
                        optId, null, 0.0, 0.0, 20, false
                ));
            }
        }

        AssessmentExecutionService.SubmittedAttemptOutcome outcome = assessmentService.submitAttempt(
                demoStudent.id(),
                oopBlueprintId,
                Instant.now().minusSeconds(600),
                Instant.now(),
                600,
                false,
                responses
        );
        assertEquals(100.0, outcome.report().testScorePct(), 0.01);
        assertEquals(25, outcome.report().reviewEntries().size());
    }
}
