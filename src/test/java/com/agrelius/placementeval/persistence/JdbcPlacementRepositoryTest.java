package com.agrelius.placementeval.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.Attempt;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.domain.Company;
import com.agrelius.placementeval.domain.CompanyRole;
import com.agrelius.placementeval.domain.DatabaseConnectionException;
import com.agrelius.placementeval.domain.DifficultyTier;
import com.agrelius.placementeval.domain.DuplicateAttemptException;
import com.agrelius.placementeval.domain.MasteryStatus;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.ProjectType;
import com.agrelius.placementeval.domain.QuestionOption;
import com.agrelius.placementeval.domain.QuestionType;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.RoleTopicCutoff;
import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.TopicMetric;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.domain.UserRole;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Comprehensive JUnit 5 JDBC tests verifying CRUD, explicit transaction rollback, FK integrity,
 * DENSE_RANK leaderboard queries, cohort heatmap aggregations, and SQL company cutoff matching.
 */
class JdbcPlacementRepositoryTest {

    private static final UUID AARAV_ID = UUID.fromString("10000000-0000-4000-8000-000000000002");
    private static final UUID DIYA_ID = UUID.fromString("10000000-0000-4000-8000-000000000003");
    private static final UUID BLUEPRINT_1_ID = UUID.fromString("40000000-0000-4000-8000-000000000001");
    private static final UUID AARAV_LATEST_ATTEMPT_ID = UUID.fromString("90000000-0000-4000-8000-000000000001");

    private JdbcConnectionPool pool;
    private JdbcPlacementRepository repository;

    @BeforeEach
    void setUp() {
        DatabaseConfig config = DatabaseConfig.h2InMemory("repo_test_" + System.nanoTime(), 4);
        pool = new JdbcConnectionPool(config);
        new SchemaMigrationRunner(pool).migrate();
        repository = new JdbcPlacementRepository(pool);
    }

    @AfterEach
    void tearDown() {
        if (pool != null) {
            pool.close();
        }
    }

    @Test
    void userCrudAndLookupByEmailOrRollNumber() {
        UserProfile demo = repository.findUserByEmailOrRollNumber("aarav.sharma@meridian.edu");
        assertNotNull(demo);
        assertEquals("CS2026-001", demo.rollNumber());

        UserProfile byRoll = repository.findUserByEmailOrRollNumber("ADMIN-001");
        assertNotNull(byRoll);
        assertEquals(UserRole.EVALUATOR, byRoll.role());

        UUID newId = UUID.randomUUID();
        UserProfile created = new UserProfile(
                newId,
                "priya.menon@meridian.edu",
                "CS2026-099",
                "Priya Menon",
                UserRole.CANDIDATE,
                "CS-2026",
                "Computer Science",
                8.95,
                "hashValue==",
                "saltValue==",
                Instant.now()
        );
        repository.createUser(created);

        UserProfile loaded = repository.findUserById(newId);
        assertNotNull(loaded);
        assertEquals("Priya Menon", loaded.fullName());
        assertEquals(8.95, loaded.cgpa(), 0.01);

        UserProfile updated = new UserProfile(
                newId,
                loaded.email(),
                loaded.rollNumber(),
                "Priya S. Menon",
                loaded.role(),
                loaded.batchCode(),
                "Information Science",
                9.12,
                loaded.passwordHash(),
                loaded.passwordSalt(),
                loaded.createdAt()
        );
        repository.updateUser(updated);

        UserProfile afterUpdate = repository.findUserByRollNumber("CS2026-099");
        assertNotNull(afterUpdate);
        assertEquals("Priya S. Menon", afterUpdate.fullName());
        assertEquals(9.12, afterUpdate.cgpa(), 0.01);

        assertThrows(DuplicateAttemptException.class, () -> repository.createUser(created));
    }

    @Test
    void questionCrudAndFiltersAcrossTypesTopicsAndOptions() throws Exception {
        List<AssessmentQuestion> seededAll = repository.findAllQuestions();
        assertEquals(61, seededAll.size());

        List<AssessmentQuestion> mcqDsa = repository.findQuestions(QuestionType.MULTIPLE_CHOICE, TopicDomain.DSA, true);
        assertEquals(2, mcqDsa.size());
        assertEquals(4, mcqDsa.get(0).options().size());

        UUID qId = UUID.randomUUID();
        UUID opt1 = UUID.randomUUID();
        UUID opt2 = UUID.randomUUID();
        AssessmentQuestion newQuestion = AssessmentQuestion.create(
                qId,
                QuestionType.MULTIPLE_CHOICE,
                TopicDomain.SYSTEM_DESIGN,
                "Kafka, PostgreSQL",
                DifficultyTier.HARD,
                5.0,
                1.25,
                "Which pattern guarantees atomic DB state update and event publishing?",
                null,
                "Transactional Outbox writes domain state and outbox event in one ACID commit.",
                true,
                Instant.now(),
                List.of(
                        new QuestionOption(opt1, qId, "A", "Transactional Outbox", 1.0, null, true, 1),
                        new QuestionOption(opt2, qId, "B", "Fire-and-forget async HTTP", 0.0, null, false, 2)
                )
        );
        repository.createQuestion(newQuestion);

        AssessmentQuestion loaded = repository.findQuestionById(qId);
        assertNotNull(loaded);
        assertEquals(2, loaded.options().size());
        assertEquals("Transactional Outbox", loaded.findOptimalOption().optionText());

        AssessmentQuestion updatedQuestion = AssessmentQuestion.create(
                qId,
                QuestionType.MULTIPLE_CHOICE,
                TopicDomain.SYSTEM_DESIGN,
                "Kafka, PostgreSQL, Debezium",
                DifficultyTier.HARD,
                6.0,
                1.5,
                "Updated prompt for Transactional Outbox",
                null,
                "Updated explanation",
                true,
                loaded.createdAt(),
                List.of(
                        new QuestionOption(opt1, qId, "A", "Transactional Outbox + CDC", 1.0, null, true, 1),
                        new QuestionOption(opt2, qId, "B", "Dual writes without saga", 0.0, null, false, 2)
                )
        );
        repository.updateQuestion(updatedQuestion);
        repository.setQuestionActive(qId, false);

        AssessmentQuestion reloaded = repository.findQuestionById(qId);
        assertNotNull(reloaded);
        assertFalse(reloaded.active());
        assertEquals(6.0, reloaded.baseWeight(), 0.01);
        assertEquals("Transactional Outbox + CDC", reloaded.options().get(0).optionText());

        assertTrue(repository.deleteQuestion(qId));
        assertNull(repository.findQuestionById(qId));
    }

    @Test
    void blueprintCrudAndOrderedQuestionRetrieval() {
        List<AssessmentBlueprint> blueprints = repository.findAllBlueprints(true);
        assertEquals(3, blueprints.size());

        List<AssessmentQuestion> bp1Questions = repository.findQuestionsForBlueprint(BLUEPRINT_1_ID);
        assertEquals(30, bp1Questions.size());

        List<AssessmentQuestion> bp3Questions = repository.findQuestionsForBlueprint(
                UUID.fromString("40000000-0000-4000-8000-000000000003"));
        assertEquals(25, bp3Questions.size());

        UUID bpId = UUID.randomUUID();
        List<UUID> ordered = List.of(
                UUID.fromString("20000000-0000-4000-8000-000000000014"),
                UUID.fromString("20000000-0000-4000-8000-000000000001"),
                UUID.fromString("20000000-0000-4000-8000-000000000032")
        );
        AssessmentBlueprint created = new AssessmentBlueprint(
                bpId,
                "Custom JDBC Sprint",
                "Focused 3-item blueprint",
                900,
                70.0,
                30.0,
                68.0,
                true,
                Instant.now(),
                ordered
        );
        repository.createBlueprint(created);

        List<AssessmentQuestion> loadedQuestions = repository.findQuestionsForBlueprint(bpId);
        assertEquals(3, loadedQuestions.size());
        assertEquals(ordered.get(0), loadedQuestions.get(0).id());
        assertEquals(ordered.get(1), loadedQuestions.get(1).id());
        assertEquals(ordered.get(2), loadedQuestions.get(2).id());

        List<UUID> reordered = List.of(ordered.get(2), ordered.get(0));
        repository.updateBlueprint(new AssessmentBlueprint(
                bpId,
                "Custom JDBC Sprint v2",
                "Updated description",
                1200,
                80.0,
                20.0,
                70.0,
                false,
                created.createdAt(),
                reordered
        ));

        AssessmentBlueprint reloaded = repository.findBlueprintById(bpId);
        assertNotNull(reloaded);
        assertFalse(reloaded.published());
        assertEquals(reordered, reloaded.questionIds());
        assertTrue(repository.deleteBlueprint(bpId));
    }

    @Test
    void saveSubmittedAttemptCommitsAtomicallyAndRollsBackOnInjectedFailureOrDuplicate() {
        UUID attemptId = UUID.randomUUID();
        UUID q1 = UUID.fromString("20000000-0000-4000-8000-000000000001");
        UUID q1Opt = UUID.fromString("30000000-0000-4000-8000-000000000002");
        UUID q14 = UUID.fromString("20000000-0000-4000-8000-000000000014");

        Attempt attempt = new Attempt(
                attemptId,
                AARAV_ID,
                BLUEPRINT_1_ID,
                Instant.now().minusSeconds(600),
                Instant.now(),
                600,
                false,
                88.0,
                80.0,
                85.6,
                ReadinessBand.ELITE_READY
        );
        List<AttemptResponse> responses = List.of(
                new AttemptResponse(UUID.randomUUID(), attemptId, q1, q1Opt, null, 5.0, 5.0, 40, false),
                new AttemptResponse(UUID.randomUUID(), attemptId, q14, null, "Stack", 3.0, 3.0, 25, true)
        );
        List<TopicMetric> metrics = List.of(
                new TopicMetric(UUID.randomUUID(), attemptId, TopicDomain.DSA, 8.0, 8.0, 100.0, MasteryStatus.STRENGTH)
        );

        // 1. Injected mid-transaction failure must roll back attempt header + responses + metrics
        UUID failedAttemptId = UUID.randomUUID();
        Attempt doomedAttempt = new Attempt(
                failedAttemptId, AARAV_ID, BLUEPRINT_1_ID,
                Instant.now().minusSeconds(100), Instant.now(), 100, false,
                50.0, 50.0, 50.0, ReadinessBand.DEVELOPING
        );
        List<AttemptResponse> doomedResponses = List.of(
                new AttemptResponse(UUID.randomUUID(), failedAttemptId, q1, q1Opt, null, 5.0, 5.0, 20, false)
        );
        List<TopicMetric> doomedMetrics = List.of(
                new TopicMetric(UUID.randomUUID(), failedAttemptId, TopicDomain.DSA, 5.0, 5.0, 100.0, MasteryStatus.STRENGTH)
        );

        JdbcPlacementRepository failingRepo = new JdbcPlacementRepository(pool, (conn, att) -> {
            throw new SQLException("Injected mid-transaction failure after responses insert");
        });
        assertThrows(DatabaseConnectionException.class,
                () -> failingRepo.saveSubmittedAttempt(doomedAttempt, doomedResponses, doomedMetrics));
        assertNull(repository.findAttemptById(failedAttemptId));
        assertTrue(repository.findResponsesByAttempt(failedAttemptId).isEmpty());
        assertTrue(repository.findTopicMetricsByAttempt(failedAttemptId).isEmpty());

        // 2. Duplicate response constraint violation must roll back header and wrap in DuplicateAttemptException
        UUID dupAttemptId = UUID.randomUUID();
        Attempt dupAttempt = new Attempt(
                dupAttemptId, AARAV_ID, BLUEPRINT_1_ID,
                Instant.now().minusSeconds(100), Instant.now(), 100, false,
                50.0, 50.0, 50.0, ReadinessBand.DEVELOPING
        );
        List<AttemptResponse> dupResponses = List.of(
                new AttemptResponse(UUID.randomUUID(), dupAttemptId, q1, q1Opt, null, 5.0, 5.0, 20, false),
                new AttemptResponse(UUID.randomUUID(), dupAttemptId, q1, q1Opt, null, 5.0, 5.0, 10, false)
        );
        assertThrows(DuplicateAttemptException.class,
                () -> repository.saveSubmittedAttempt(dupAttempt, dupResponses, List.of()));
        assertNull(repository.findAttemptById(dupAttemptId));

        // 3. Foreign-key integrity failure must wrap in DatabaseConnectionException and roll back
        UUID badFkAttemptId = UUID.randomUUID();
        Attempt badFkAttempt = new Attempt(
                badFkAttemptId, UUID.randomUUID(), BLUEPRINT_1_ID,
                Instant.now().minusSeconds(100), Instant.now(), 100, false,
                50.0, 50.0, 50.0, ReadinessBand.DEVELOPING
        );
        assertThrows(DatabaseConnectionException.class,
                () -> repository.saveSubmittedAttempt(badFkAttempt, List.of(), List.of()));

        // 4. Clean commit persists attempt, responses, and topic metrics atomically
        Attempt saved = repository.saveSubmittedAttempt(attempt, responses, metrics);
        assertEquals(attemptId, saved.id());
        assertEquals(2, repository.findResponsesByAttempt(attemptId).size());
        assertEquals(1, repository.findTopicMetricsByAttempt(attemptId).size());
        assertEquals(3, repository.findAttemptsByUser(AARAV_ID).size());
        assertEquals(attemptId, repository.findLatestAttemptByUser(AARAV_ID).id());

        repository.updateAttemptPortfolioAndPri(attemptId, 92.0, 89.2, ReadinessBand.ELITE_READY);
        Attempt updated = repository.findAttemptById(attemptId);
        assertNotNull(updated);
        assertEquals(92.0, updated.portfolioScorePct(), 0.01);
        assertEquals(89.2, updated.compositePri(), 0.01);
    }

    @Test
    void portfolioProjectCrudAndAdminVerification() {
        List<PortfolioArtifact> aaravProjects = repository.findPortfolioProjectsByUser(AARAV_ID);
        assertEquals(2, aaravProjects.size());

        UUID projectId = UUID.randomUUID();
        PortfolioArtifact artifact = new PortfolioArtifact(
                projectId,
                AARAV_ID,
                "Distributed Raft Cache",
                ProjectType.SYSTEMS_INFRA,
                "Java 21, Netty, RocksDB",
                "Replicated cache with leader election and WAL recovery.",
                "https://github.com/aarav-sharma/raft-cache",
                "https://raft.aarav.dev",
                "Passed 30 chaos partition tests.",
                9,
                false,
                81.5,
                Instant.now()
        );
        repository.createPortfolioProject(artifact);
        assertEquals(3, repository.findPortfolioProjectsByUser(AARAV_ID).size());

        repository.setPortfolioProjectVerified(projectId, true);
        PortfolioArtifact verified = repository.findPortfolioProjectById(projectId);
        assertNotNull(verified);
        assertTrue(verified.verifiedByEvaluator());

        PortfolioArtifact edited = new PortfolioArtifact(
                projectId,
                AARAV_ID,
                "Distributed Raft Cache v2",
                ProjectType.SYSTEMS_INFRA,
                "Java 21, Netty, RocksDB, Docker",
                "Updated summary",
                verified.repoUrl(),
                verified.liveDemoUrl(),
                verified.proofEvidence(),
                10,
                true,
                92.0,
                verified.createdAt()
        );
        repository.updatePortfolioProject(edited);
        assertEquals("Distributed Raft Cache v2", repository.findPortfolioProjectById(projectId).title());

        assertTrue(repository.deletePortfolioProject(projectId));
        assertNull(repository.findPortfolioProjectById(projectId));
    }

    @Test
    void companyRoleCrudAndSqlCutoffGapMatcherQuery() {
        assertEquals(10, repository.findAllCompanies().size());
        assertEquals(18, repository.findAllCompanyRoles().size());

        // Create new company + role with topic cutoffs and verify CRUD
        UUID compId = UUID.randomUUID();
        Company company = new Company(compId, "Databricks India", "TIER_1_DATA", "Data & AI", "2026 Campus", "Lakehouse platform.");
        repository.createCompany(company);

        UUID roleId = UUID.randomUUID();
        CompanyRole role = new CompanyRole(
                roleId,
                compId,
                "Distributed Query Intern",
                75.0,
                8.0,
                ProjectType.DATA_ML_PIPELINE,
                "Java, SQL, Spark",
                "25 LPA",
                "Query Optimization Lab",
                List.of(
                        new RoleTopicCutoff(UUID.randomUUID(), roleId, TopicDomain.DBMS, 75.0),
                        new RoleTopicCutoff(UUID.randomUUID(), roleId, TopicDomain.DSA, 75.0)
                )
        );
        repository.createCompanyRole(role);

        CompanyRole loadedRole = repository.findCompanyRoleById(roleId);
        assertNotNull(loadedRole);
        assertEquals(2, loadedRole.topicCutoffs().size());

        // Evaluate seeded Aarav Sharma (latest attempt PRI 76.08, CGPA 8.75, DSA=70, DBMS=80, SYS_DESIGN=45, OS=45)
        List<CompanyRoleMatch> matches = repository.evaluateCompanyCutoffsForUser(AARAV_ID, AARAV_LATEST_ATTEMPT_ID);
        assertEquals(19, matches.size());

        CompanyRoleMatch databricksMatch = null;
        for (CompanyRoleMatch m : matches) {
            if (m.role().id().equals(roleId)) {
                databricksMatch = m;
                break;
            }
        }
        assertNotNull(databricksMatch);
        assertEquals(0.0, databricksMatch.priGap(), 0.01);
        assertEquals(0.0, databricksMatch.cgpaGap(), 0.01);
        assertEquals(5.0, databricksMatch.maxTopicDeficitPct(), 0.01);
        assertFalse(databricksMatch.eligibleNow());

        // Infosys Digital Specialist Engineer (min_pri=55, min_cgpa=6.0, WEB_BACKEND=50, DBMS=50) should be Eligible Now!
        UUID infosysDseId = UUID.fromString("60000000-0000-4000-8000-000000000018");
        CompanyRoleMatch infosysMatch = null;
        for (CompanyRoleMatch m : matches) {
            if (m.role().id().equals(infosysDseId)) {
                infosysMatch = m;
                break;
            }
        }
        assertNotNull(infosysMatch);
        assertTrue(infosysMatch.eligibleNow());
        assertEquals(0.0, infosysMatch.maxTopicDeficitPct(), 0.01);

        // Cascade delete company removes role + cutoffs
        assertTrue(repository.deleteCompany(compId));
        assertNull(repository.findCompanyRoleById(roleId));
    }

    @Test
    void denseRankLeaderboardAndCohortTopicWeaknessQueries() {
        List<LeaderboardEntry> leaderboard = repository.findBatchLeaderboard("CS-2026");
        assertEquals(11, leaderboard.size());
        assertEquals(1, leaderboard.get(0).batchRank());
        assertEquals(DIYA_ID, leaderboard.get(0).userId());
        assertEquals(91.04, leaderboard.get(0).compositePri(), 0.01);
        assertEquals(2, leaderboard.get(0).verifiedProjectCount());

        // Inject tied PRI attempt for another user? Verify dense_rank tie behavior with a new candidate matching Diya's exact PRI & test & cgpa
        UUID tieUserId = UUID.randomUUID();
        repository.createUser(new UserProfile(
                tieUserId, "tie.peer@meridian.edu", "CS2026-098", "Tie Peer",
                UserRole.CANDIDATE, "CS-2026", "Computer Science", 9.24, "h", "s", Instant.now()
        ));
        UUID tieAttemptId = UUID.randomUUID();
        repository.saveSubmittedAttempt(
                new Attempt(tieAttemptId, tieUserId, BLUEPRINT_1_ID,
                        Instant.now().minusSeconds(200), Instant.now(), 200, false,
                        90.20, 93.00, 91.04, ReadinessBand.ELITE_READY),
                List.of(),
                List.of()
        );

        List<LeaderboardEntry> tiedBoard = repository.findBatchLeaderboard("CS-2026");
        assertEquals(12, tiedBoard.size());
        assertEquals(1, tiedBoard.get(0).batchRank());
        assertEquals(1, tiedBoard.get(1).batchRank());
        assertEquals(2, tiedBoard.get(2).batchRank()); // DENSE_RANK next rank is 2, not 3!

        List<CohortTopicWeakness> heatmap = repository.findCohortTopicWeakness("CS-2026");
        assertFalse(heatmap.isEmpty());
        CohortTopicWeakness sysDesign = null;
        for (CohortTopicWeakness w : heatmap) {
            if (w.topicDomain() == TopicDomain.SYSTEM_DESIGN) {
                sysDesign = w;
                break;
            }
        }
        assertNotNull(sysDesign);
        assertTrue(sysDesign.weaknessCount() >= 3);
        assertTrue(sysDesign.avgAccuracyPct() > 0.0);
    }
}
