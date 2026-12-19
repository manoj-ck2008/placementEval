package com.agrelius.placementeval.ui.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.auth.AuthService;
import com.agrelius.placementeval.auth.SessionContext;
import com.agrelius.placementeval.auth.UnauthorizedRoleException;
import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.Company;
import com.agrelius.placementeval.domain.CompanyRole;
import com.agrelius.placementeval.domain.DifficultyTier;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.ProjectType;
import com.agrelius.placementeval.domain.QuestionOption;
import com.agrelius.placementeval.domain.QuestionType;
import com.agrelius.placementeval.domain.RoleTopicCutoff;
import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.domain.UserRole;
import com.agrelius.placementeval.persistence.DatabaseConfig;
import com.agrelius.placementeval.persistence.JdbcConnectionPool;
import com.agrelius.placementeval.persistence.JdbcPlacementRepository;
import com.agrelius.placementeval.persistence.SchemaMigrationRunner;
import com.agrelius.placementeval.service.AdminStudioService;
import com.agrelius.placementeval.service.AssessmentExecutionService;
import com.agrelius.placementeval.service.CareerAndPortfolioService;
import com.agrelius.placementeval.ui.FxToolkitSupport;
import com.agrelius.placementeval.ui.auth.LoginRegisterView;
import com.agrelius.placementeval.ui.components.FiveStatePane;
import com.agrelius.placementeval.ui.dashboard.DashboardOverviewView;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdminStudioAndAuthViewsTest {

    private JdbcConnectionPool pool;
    private JdbcPlacementRepository repository;
    private AuthService authService;
    private SessionContext sessionContext;
    private AdminStudioService adminService;
    private AssessmentExecutionService assessmentService;
    private CareerAndPortfolioService careerService;

    @BeforeAll
    static void initToolkit() {
        FxToolkitSupport.ensureStarted();
    }

    @BeforeEach
    void setUp() {
        DatabaseConfig config = DatabaseConfig.h2InMemory("admin_ui_" + System.nanoTime(), 4);
        pool = new JdbcConnectionPool(config);
        new SchemaMigrationRunner(pool).migrate();
        repository = new JdbcPlacementRepository(pool);
        authService = new AuthService(repository);
        sessionContext = new SessionContext();
        adminService = new AdminStudioService(repository, sessionContext);
        assessmentService = new AssessmentExecutionService(repository);
        careerService = new CareerAndPortfolioService(repository);
    }

    @AfterEach
    void tearDown() {
        if (pool != null) {
            pool.close();
        }
    }

    @Test
    void loginRegisterViewSupportsDemoSignInRegistrationAndInlineErrors() {
        AtomicReference<UserProfile> authenticated = new AtomicReference<>();
        LoginRegisterView view = new LoginRegisterView(authService, sessionContext, authenticated::set);

        assertFalse(view.attemptSignIn("nobody@meridian.edu", "wrongpass"));
        assertFalse(view.lastErrorMessage().isBlank());
        assertFalse(sessionContext.isSignedIn());

        assertTrue(view.signInDemoCandidate());
        assertNotNull(authenticated.get());
        assertEquals(UserRole.CANDIDATE, authenticated.get().role());
        assertTrue(sessionContext.isCandidate());

        sessionContext.clearSession();
        assertTrue(view.signInDemoEvaluator());
        assertEquals(UserRole.EVALUATOR, authenticated.get().role());
        assertTrue(sessionContext.isEvaluator());

        sessionContext.clearSession();
        assertTrue(view.attemptRegister(
                "new.candidate@meridian.edu",
                "22CSE999",
                "Kavya Nair",
                "CSE-2026",
                "CSE",
                "8.95",
                "SecurePass123"
        ));
        assertEquals("22CSE999", sessionContext.requireCandidate().rollNumber());
        view.dispose();
    }

    @Test
    void dashboardOverviewViewLoadsCandidateMetricsAndCompanySummary() {
        UserProfile candidate = authService.signInDemoCandidate();
        sessionContext.startSession(candidate);

        DashboardOverviewView dashboard = new DashboardOverviewView(
                sessionContext, assessmentService, careerService);
        dashboard.setReducedMotion(true);
        dashboard.refresh();

        assertEquals(FiveStatePane.ViewState.POPULATED, dashboard.statePane().getState());
        assertTrue(dashboard.latestCompositePri() >= 0.0);
        assertFalse(dashboard.latestReadinessBandLabel().isBlank());
        dashboard.dispose();
    }

    @Test
    void adminStudioViewEnforcesEvaluatorGuardAndExposesFiveSubTabs() {
        UserProfile candidate = authService.signInDemoCandidate();
        sessionContext.startSession(candidate);

        AdminStudioView adminView = new AdminStudioView(sessionContext, adminService);
        adminView.setReducedMotion(true);
        adminView.refresh();

        assertEquals(FiveStatePane.ViewState.ERROR, adminView.statePane().getState());
        assertTrue(adminView.lastErrorMessage().toLowerCase().contains("evaluator"));

        UserProfile evaluator = authService.signInDemoEvaluator();
        sessionContext.startSession(evaluator);
        adminView.refresh();

        assertEquals(FiveStatePane.ViewState.POPULATED, adminView.statePane().getState());
        assertEquals("questions", adminView.tabStrip().getSelectedTabId());
        assertTrue(adminView.questionCount() >= 36);
        assertTrue(adminView.blueprintCount() >= 2);
        assertTrue(adminView.companyCount() >= 10);
        assertTrue(adminView.portfolioCount() >= 1);
        assertNotNull(adminView.cohortSummary());
        adminView.dispose();
    }

    @Test
    void adminStudioCrudPersistsQuestionsBlueprintsCutoffsAndPortfolioVerification() throws Exception {
        sessionContext.startSession(authService.signInDemoEvaluator());
        AdminStudioView adminView = new AdminStudioView(sessionContext, adminService);
        adminView.setReducedMotion(true);
        adminView.refresh();

        // 1. Question Bank CRUD roundtrip
        UUID qId = UUID.randomUUID();
        AssessmentQuestion createdQ = AssessmentQuestion.create(
                qId,
                QuestionType.MULTIPLE_CHOICE,
                TopicDomain.CORE_JAVA,
                "Java 21",
                DifficultyTier.MEDIUM,
                4.0,
                1.0,
                "Which construct binds scoped immutable data cleanly across virtual threads?",
                null,
                "ScopedValue avoids ThreadLocal memory retention across virtual threads.",
                true,
                null,
                List.of(
                        new QuestionOption(UUID.randomUUID(), qId, "A", "ScopedValue", 1.0, null, true, 1),
                        new QuestionOption(UUID.randomUUID(), qId, "B", "ThreadLocal", 0.0, null, false, 2)
                )
        );
        adminView.saveQuestion(createdQ, true);
        assertTrue(containsQuestion(adminService.listQuestions(QuestionType.MULTIPLE_CHOICE, TopicDomain.CORE_JAVA, null), qId));

        adminView.toggleQuestionActive(qId, false);
        assertFalse(containsQuestion(adminService.listQuestions(QuestionType.MULTIPLE_CHOICE, TopicDomain.CORE_JAVA, true), qId));

        // 2. Blueprint 100% weight split invariant + persistence
        assertFalse(adminView.validateWeightSplit(60.0, 30.0));
        assertTrue(adminView.validateWeightSplit(70.0, 30.0));

        UUID bpId = UUID.randomUUID();
        AssessmentBlueprint bp = new AssessmentBlueprint(
                bpId,
                "Java 21 Systems Sprint",
                "Focused Core Java and Backend blueprint",
                900,
                70.0,
                30.0,
                70.0,
                true,
                null,
                List.of(qId)
        );
        adminView.saveBlueprint(bp, true);
        boolean blueprintFound = false;
        for (AssessmentBlueprint existing : adminService.listAllBlueprints()) {
            if (existing.id().equals(bpId)) {
                blueprintFound = true;
                break;
            }
        }
        assertTrue(blueprintFound);

        // 3. Company + Role + Cutoff creation
        UUID compId = UUID.randomUUID();
        Company company = new Company(compId, "Vertex Systems", "Tier-1", "Cloud Infrastructure", "2026", "Distributed storage");
        adminView.saveCompany(company, true);

        UUID roleId = UUID.randomUUID();
        CompanyRole role = new CompanyRole(
                roleId,
                compId,
                "Backend Systems Engineer",
                75.0,
                7.5,
                ProjectType.BACKEND_API,
                "Java, PostgreSQL",
                "18-24 LPA",
                "Designing Data-Intensive Applications",
                List.of(new RoleTopicCutoff(UUID.randomUUID(), roleId, TopicDomain.CORE_JAVA, 70.0))
        );
        adminView.saveCompanyRole(role, true);
        boolean roleFound = false;
        for (CompanyRole existing : adminService.listAllRoles()) {
            if (existing.id().equals(roleId)) {
                roleFound = true;
                break;
            }
        }
        assertTrue(roleFound);

        // 4. Portfolio verification toggle
        PortfolioArtifact sampleArtifact = adminService.listAllPortfolioArtifacts().get(0);
        boolean nextVerified = !sampleArtifact.verifiedByEvaluator();
        adminView.togglePortfolioVerification(sampleArtifact.id(), nextVerified);
        PortfolioArtifact updatedArtifact = null;
        for (PortfolioArtifact p : adminService.listAllPortfolioArtifacts()) {
            if (p.id().equals(sampleArtifact.id())) {
                updatedArtifact = p;
                break;
            }
        }
        assertNotNull(updatedArtifact);
        assertEquals(nextVerified, updatedArtifact.verifiedByEvaluator());

        // 5. Batch filter & direct-tab refresh sync
        assertTrue(adminService.listDistinctBatches().contains("CS-2026"));
        adminView.refresh(AdminStudioView.TAB_ANALYTICS);
        assertEquals(AdminStudioView.TAB_ANALYTICS, adminView.tabStrip().getSelectedTabId());

        // 6. Delete cleanup
        assertTrue(adminView.deleteBlueprint(bpId));
        assertTrue(adminView.deleteQuestion(qId));
        assertTrue(adminView.deleteCompanyRole(roleId));
        assertTrue(adminView.deleteCompany(compId));

        adminView.dispose();
    }

    private static boolean containsQuestion(List<AssessmentQuestion> questions, UUID qId) {
        for (AssessmentQuestion q : questions) {
            if (q.id().equals(qId)) {
                return true;
            }
        }
        return false;
    }
}
