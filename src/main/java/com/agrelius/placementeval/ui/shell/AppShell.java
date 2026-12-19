package com.agrelius.placementeval.ui.shell;

import com.agrelius.placementeval.auth.SessionContext;
import com.agrelius.placementeval.domain.Attempt;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.persistence.DatabaseConfig;
import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import com.agrelius.placementeval.service.AdminStudioService;
import com.agrelius.placementeval.service.AssessmentExecutionService;
import com.agrelius.placementeval.service.CareerAndPortfolioService;
import com.agrelius.placementeval.ui.admin.AdminStudioView;
import com.agrelius.placementeval.ui.arena.AssessmentArenaView;
import com.agrelius.placementeval.ui.companies.CompanyMatcherView;
import com.agrelius.placementeval.ui.components.FiveStatePane;
import com.agrelius.placementeval.ui.components.TactileCopperButton;
import com.agrelius.placementeval.ui.dashboard.DashboardOverviewView;
import com.agrelius.placementeval.ui.history.AttemptHistoryView;
import com.agrelius.placementeval.ui.leaderboard.BatchLeaderboardView;
import com.agrelius.placementeval.ui.nav.GooeyNavRail;
import com.agrelius.placementeval.ui.nav.NavDestination;
import com.agrelius.placementeval.ui.portfolio.PortfolioHubView;
import com.agrelius.placementeval.ui.review.SolutionReviewView;
import com.agrelius.placementeval.ui.scorecard.ScorecardView;
import com.agrelius.placementeval.ui.shader.AmbientObsidianBackdrop;
import com.agrelius.placementeval.ui.shader.RefractiveGlassPane;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.time.Instant;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

/**
 * Primary Meridian Placement Eval desktop shell hosting AmbientObsidianBackdrop,
 * GooeyNavRail inside RefractiveGlassPane, live DB mode badge, and FiveStatePane view routing.
 */
public class AppShell extends StackPane {

    private final DatabaseConfig.AdapterMode databaseMode;
    private final SessionContext sessionContext;
    private final AssessmentExecutionService assessmentService;
    private final CareerAndPortfolioService careerService;
    private final AdminStudioService adminService;
    private final String initialBatchFilter;
    private final Runnable onSignOut;

    private final AmbientObsidianBackdrop backdrop = new AmbientObsidianBackdrop();
    private final GooeyNavRail navRail;
    private final RefractiveGlassPane topBarGlass;
    private final FiveStatePane contentHost = new FiveStatePane();

    private final Label routeTitleLabel = new Label("Readiness Hub");
    private final Label dbModePill = new Label();
    private final Label userProfilePill = new Label();
    private final TactileCopperButton reducedMotionBtn = new TactileCopperButton(
            "Motion: Live", VectorIcons.IconId.EYE, TactileCopperButton.Variant.GHOST);
    private final TactileCopperButton signOutBtn = new TactileCopperButton(
            "Sign Out", VectorIcons.IconId.LOGOUT, TactileCopperButton.Variant.GHOST);

    private final DashboardOverviewView dashboardView;
    private final AssessmentArenaView arenaView;
    private final ScorecardView scorecardView;
    private final SolutionReviewView solutionReviewView;
    private final CompanyMatcherView companyMatcherView;
    private final PortfolioHubView portfolioHubView;
    private final BatchLeaderboardView leaderboardView;
    private final AttemptHistoryView historyView;
    private final AdminStudioView adminStudioView;

    private NavDestination currentDestination;
    private PlacementReadinessReport activeReport;
    private UUID activeAttemptId;
    private boolean reducedMotion = false;
    private boolean syncingRailSelection = false;

    public AppShell(
            DatabaseConfig.AdapterMode databaseMode,
            SessionContext sessionContext,
            AssessmentExecutionService assessmentService,
            CareerAndPortfolioService careerService,
            AdminStudioService adminService,
            String initialBatchFilter,
            Runnable onSignOut
    ) {
        this.databaseMode = Objects.requireNonNull(databaseMode, "databaseMode must not be null");
        this.sessionContext = Objects.requireNonNull(sessionContext, "sessionContext must not be null");
        this.assessmentService = Objects.requireNonNull(assessmentService, "assessmentService must not be null");
        this.careerService = Objects.requireNonNull(careerService, "careerService must not be null");
        this.adminService = Objects.requireNonNull(adminService, "adminService must not be null");
        this.initialBatchFilter = initialBatchFilter;
        this.onSignOut = onSignOut;

        this.navRail = new GooeyNavRail(backdrop, sessionContext.isEvaluator());
        this.topBarGlass = new RefractiveGlassPane(backdrop, ObsidianCopperTokens.RADIUS_CARD);

        this.dashboardView = new DashboardOverviewView(sessionContext, assessmentService, careerService, backdrop);
        this.arenaView = new AssessmentArenaView(
                assessmentService,
                () -> sessionContext.requireSignedIn().id(),
                backdrop,
                null,
                null);
        this.scorecardView = new ScorecardView(backdrop);
        this.solutionReviewView = new SolutionReviewView(backdrop);
        this.companyMatcherView = new CompanyMatcherView(careerService, backdrop);
        this.portfolioHubView = new PortfolioHubView(careerService, backdrop);
        this.leaderboardView = new BatchLeaderboardView(careerService, backdrop);
        this.historyView = new AttemptHistoryView(assessmentService, careerService, backdrop);
        this.adminStudioView = new AdminStudioView(sessionContext, adminService, backdrop);

        buildLayout();
        wireViewCallbacks();
    }

    private void buildLayout() {
        getStyleClass().add("obsidian-shell");

        routeTitleLabel.setFont(FontRegistry.display(20.0, FontWeight.BOLD));
        routeTitleLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

        boolean isPostgres = databaseMode == DatabaseConfig.AdapterMode.POSTGRES;
        dbModePill.setText(isPostgres ? "Supabase PostgreSQL" : "H2 Offline");
        dbModePill.getStyleClass().add(isPostgres ? "badge-emerald" : "badge-amber");
        dbModePill.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);

        userProfilePill.getStyleClass().add("badge-copper");
        userProfilePill.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);

        reducedMotionBtn.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        signOutBtn.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        reducedMotionBtn.setOnAction(e -> setReducedMotion(!reducedMotion));
        signOutBtn.setOnAction(e -> triggerSignOut());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topBarContent = new HBox(12, routeTitleLabel, spacer, dbModePill, userProfilePill, reducedMotionBtn, signOutBtn);
        topBarContent.setAlignment(Pos.CENTER_LEFT);
        topBarContent.setPadding(new Insets(9, 16, 9, 16));
        topBarGlass.setContent(topBarContent);

        VBox mainColumn = new VBox(14, topBarGlass, contentHost);
        VBox.setVgrow(contentHost, Priority.ALWAYS);

        BorderPane workspace = new BorderPane();
        workspace.setPadding(new Insets(14));
        workspace.setLeft(navRail);
        BorderPane.setMargin(navRail, new Insets(0, 14, 0, 0));
        workspace.setCenter(mainColumn);

        getChildren().addAll(backdrop, workspace);
    }

    private void wireViewCallbacks() {
        navRail.setOnDestinationSelected(dest -> {
            if (!syncingRailSelection) {
                navigateTo(dest);
            }
        });

        dashboardView.setOnLaunchAssessment(() -> navigateTo(NavDestination.ASSESSMENT_ARENA));
        dashboardView.setOnNavigate(new DashboardOverviewView.DestinationListener() {
            @Override
            public void onNavigate(NavDestination destination) {
                navigateTo(destination);
            }
        });
        dashboardView.setOnOpenReview(attemptId -> openAttemptInReview(attemptId));

        arenaView.setOnAttemptSubmitted(outcome -> {
            this.activeReport = outcome.report();
            this.activeAttemptId = outcome.attempt().id();
            scorecardView.render(activeReport);
            solutionReviewView.render(activeReport);
            refreshCandidateProjections();
            navigateTo(NavDestination.SCORECARD);
        });

        scorecardView.setOnOpenSolutionReview(() -> navigateTo(NavDestination.SOLUTION_REVIEW));
        scorecardView.setOnOpenCompanyMatcher(() -> navigateTo(NavDestination.COMPANY_MATCHER));
        solutionReviewView.setOnBackToScorecard(() -> navigateTo(NavDestination.SCORECARD));

        portfolioHubView.setOnPortfolioChanged(summary -> {
            refreshCandidateProjections();
            if (activeAttemptId != null) {
                PlacementReadinessReport rebuilt = assessmentService.reconstructReport(activeAttemptId);
                if (rebuilt != null) {
                    this.activeReport = rebuilt;
                    scorecardView.render(rebuilt);
                    solutionReviewView.render(rebuilt);
                }
            }
        });

        historyView.setOnOpenSolutionReview(report -> {
            this.activeReport = report;
            this.activeAttemptId = report != null ? report.attemptId() : null;
            scorecardView.render(report);
            solutionReviewView.render(report);
            navigateTo(NavDestination.SOLUTION_REVIEW);
        });
    }

    public void activateForSession(UserProfile user) {
        Objects.requireNonNull(user, "user must not be null");
        boolean evaluator = user.role().isEvaluator();
        userProfilePill.setText(user.fullName() + " (" + user.rollNumber() + ")");

        syncingRailSelection = true;
        try {
            navRail.setEvaluatorMode(evaluator);
        } finally {
            syncingRailSelection = false;
        }

        if (evaluator) {
            navigateTo(NavDestination.ADMIN_STUDIO);
            return;
        }

        preloadLatestCandidateReport(user.id());
        navigateTo(NavDestination.DASHBOARD);
    }

    public void navigateTo(NavDestination destination) {
        if (destination == null) {
            return;
        }
        if (this.currentDestination == NavDestination.ASSESSMENT_ARENA
                && destination != NavDestination.ASSESSMENT_ARENA) {
            arenaView.cancelActiveSessionIfAny();
        }
        this.currentDestination = destination;
        routeTitleLabel.setText(destination.label());

        if (navRail.getSelectedDestination() != destination && navRail.destinations().contains(destination)) {
            syncingRailSelection = true;
            try {
                navRail.select(destination);
            } finally {
                syncingRailSelection = false;
            }
        }

        UserProfile user = sessionContext.currentUser();
        if (user == null) {
            contentHost.showError("Session Expired", "Please sign in to access Meridian Placement Eval.", new Runnable() {
                @Override
                public void run() {
                    triggerSignOut();
                }
            });
            return;
        }

        Node targetView;
        switch (destination) {
            case DASHBOARD:
                dashboardView.refresh();
                targetView = dashboardView;
                break;
            case ASSESSMENT_ARENA:
                arenaView.loadBlueprintSelector();
                targetView = arenaView;
                break;
            case SCORECARD:
                scorecardView.render(activeReport);
                targetView = scorecardView;
                break;
            case SOLUTION_REVIEW:
                solutionReviewView.render(activeReport);
                targetView = solutionReviewView;
                break;
            case COMPANY_MATCHER:
                companyMatcherView.loadForUser(user.id(), activeAttemptId);
                targetView = companyMatcherView;
                break;
            case PORTFOLIO_HUB:
                portfolioHubView.loadForUser(user.id());
                targetView = portfolioHubView;
                break;
            case LEADERBOARD:
                String batch = initialBatchFilter != null ? initialBatchFilter : user.batchCode();
                leaderboardView.loadLeaderboard(user.id(), user.role().isEvaluator() ? BatchLeaderboardView.ALL_BATCHES : batch);
                targetView = leaderboardView;
                break;
            case ATTEMPT_HISTORY:
                historyView.loadForUser(user);
                targetView = historyView;
                break;
            case ADMIN_STUDIO:
                adminStudioView.refresh(AdminStudioView.TAB_QUESTIONS);
                targetView = adminStudioView;
                break;
            case ADMIN_HEATMAP:
                adminStudioView.refresh(AdminStudioView.TAB_ANALYTICS);
                targetView = adminStudioView;
                break;
            case ADMIN_VERIFICATION:
            default:
                adminStudioView.refresh(AdminStudioView.TAB_PORTFOLIO);
                targetView = adminStudioView;
                break;
        }

        contentHost.showPopulated(targetView);
        startDestinationVisuals(destination);
    }

    public void triggerSignOut() {
        sessionContext.clearSession();
        dispose();
        if (onSignOut != null) {
            onSignOut.run();
        }
    }

    public void setReducedMotion(boolean reducedMotion) {
        this.reducedMotion = reducedMotion;
        reducedMotionBtn.setText(reducedMotion ? "Motion: Reduced" : "Motion: Live");
        backdrop.setReducedMotion(reducedMotion);
        navRail.setReducedMotion(reducedMotion);
        topBarGlass.setReducedMotion(reducedMotion);
        contentHost.setReducedMotion(reducedMotion);
        reducedMotionBtn.setReducedMotion(reducedMotion);
        signOutBtn.setReducedMotion(reducedMotion);
        dashboardView.setReducedMotion(reducedMotion);
        arenaView.setReducedMotion(reducedMotion);
        scorecardView.setReducedMotion(reducedMotion);
        solutionReviewView.setReducedMotion(reducedMotion);
        companyMatcherView.setReducedMotion(reducedMotion);
        portfolioHubView.setReducedMotion(reducedMotion);
        leaderboardView.setReducedMotion(reducedMotion);
        historyView.setReducedMotion(reducedMotion);
        adminStudioView.setReducedMotion(reducedMotion);
    }

    public void startVisuals() {
        backdrop.start();
        navRail.start();
        topBarGlass.start();
        if (currentDestination != null) {
            startDestinationVisuals(currentDestination);
        }
    }

    private void startDestinationVisuals(NavDestination destination) {
        if (reducedMotion || destination == null) {
            return;
        }
        switch (destination) {
            case DASHBOARD:
                dashboardView.startVisuals();
                break;
            case ASSESSMENT_ARENA:
                arenaView.startVisuals();
                break;
            case SCORECARD:
                scorecardView.startVisuals();
                break;
            case SOLUTION_REVIEW:
                solutionReviewView.startVisuals();
                break;
            case COMPANY_MATCHER:
                companyMatcherView.startVisuals();
                break;
            case PORTFOLIO_HUB:
                portfolioHubView.startVisuals();
                break;
            case LEADERBOARD:
                leaderboardView.startVisuals();
                break;
            case ATTEMPT_HISTORY:
                historyView.startVisuals();
                break;
            case ADMIN_STUDIO:
            case ADMIN_HEATMAP:
            case ADMIN_VERIFICATION:
                adminStudioView.startVisuals();
                break;
            default:
                break;
        }
    }

    public void dispose() {
        backdrop.stop();
        navRail.dispose();
        topBarGlass.dispose();
        contentHost.dispose();
        reducedMotionBtn.dispose();
        signOutBtn.dispose();
        dashboardView.dispose();
        arenaView.dispose();
        scorecardView.dispose();
        solutionReviewView.dispose();
        companyMatcherView.dispose();
        portfolioHubView.dispose();
        leaderboardView.dispose();
        historyView.dispose();
        adminStudioView.dispose();
    }

    public GooeyNavRail navRail() {
        return navRail;
    }

    public FiveStatePane contentHost() {
        return contentHost;
    }

    public NavDestination currentDestination() {
        return currentDestination;
    }

    public String activeDbModeLabel() {
        return dbModePill.getText();
    }

    public String activeUserLabel() {
        return userProfilePill.getText();
    }

    public PlacementReadinessReport activeReport() {
        return activeReport;
    }

    private void preloadLatestCandidateReport(UUID userId) {
        TreeMap<Instant, Attempt> history = assessmentService.getChronologicalAttemptHistory(userId);
        if (!history.isEmpty()) {
            Attempt latest = history.lastEntry().getValue();
            this.activeAttemptId = latest.id();
            PlacementReadinessReport report = assessmentService.reconstructReport(latest.id());
            if (report != null) {
                this.activeReport = report;
            }
        }
    }

    private void openAttemptInReview(UUID attemptId) {
        if (attemptId == null) {
            return;
        }
        PlacementReadinessReport report = assessmentService.reconstructReport(attemptId);
        if (report != null) {
            this.activeAttemptId = attemptId;
            this.activeReport = report;
            scorecardView.render(report);
            solutionReviewView.render(report);
            navigateTo(NavDestination.SOLUTION_REVIEW);
        }
    }

    private void refreshCandidateProjections() {
        UserProfile user = sessionContext.currentUser();
        if (user != null) {
            dashboardView.refresh();
            companyMatcherView.loadForUser(user.id(), activeAttemptId);
            historyView.loadForUser(user);
            leaderboardView.loadLeaderboard(user.id(), initialBatchFilter != null ? initialBatchFilter : user.batchCode());
        }
    }
}
