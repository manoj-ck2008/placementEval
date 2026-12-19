package com.agrelius.placementeval.ui.dashboard;

import com.agrelius.placementeval.auth.SessionContext;
import com.agrelius.placementeval.domain.Attempt;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.scoring.PortfolioEvaluationSummary;
import com.agrelius.placementeval.service.AssessmentExecutionService;
import com.agrelius.placementeval.service.CareerAndPortfolioService;
import com.agrelius.placementeval.ui.components.FiveStatePane;
import com.agrelius.placementeval.ui.components.MetricGaugeCard;
import com.agrelius.placementeval.ui.components.TactileCopperButton;
import com.agrelius.placementeval.ui.nav.NavDestination;
import com.agrelius.placementeval.ui.shader.AmbientObsidianBackdrop;
import com.agrelius.placementeval.ui.shader.RefractiveGlassPane;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

/**
 * Candidate Readiness Hub overview presenting Composite PRI, latest attempt summary,
 * portfolio proof metrics, and top eligible company cutoffs.
 */
public class DashboardOverviewView extends VBox {

    public interface DestinationListener {
        void onNavigate(NavDestination destination);
    }

    public interface ReviewListener {
        void onOpenReview(UUID attemptId);
    }

    private static final DateTimeFormatter TS_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm").withZone(ZoneId.systemDefault());

    private final SessionContext sessionContext;
    private final AssessmentExecutionService assessmentService;
    private final CareerAndPortfolioService careerService;
    private final AmbientObsidianBackdrop backdrop;
    private final FiveStatePane statePane = new FiveStatePane();

    private Runnable onLaunchAssessment;
    private DestinationListener onNavigate;
    private ReviewListener onOpenReview;

    private RefractiveGlassPane heroGlass;
    private final java.util.List<MetricGaugeCard> activeMetricCards = new java.util.ArrayList<>();
    private boolean reducedMotion = false;
    private double latestCompositePri = 0.0;
    private String latestReadinessBandLabel = "Needs Assessment";

    public DashboardOverviewView(
            SessionContext sessionContext,
            AssessmentExecutionService assessmentService,
            CareerAndPortfolioService careerService
    ) {
        this(sessionContext, assessmentService, careerService, null);
    }

    public DashboardOverviewView(
            SessionContext sessionContext,
            AssessmentExecutionService assessmentService,
            CareerAndPortfolioService careerService,
            AmbientObsidianBackdrop backdrop
    ) {
        this.sessionContext = Objects.requireNonNull(sessionContext, "sessionContext must not be null");
        this.assessmentService = Objects.requireNonNull(assessmentService, "assessmentService must not be null");
        this.careerService = Objects.requireNonNull(careerService, "careerService must not be null");
        this.backdrop = backdrop;

        setFillWidth(true);
        VBox.setVgrow(statePane, Priority.ALWAYS);
        getChildren().add(statePane);
    }

    public void setOnLaunchAssessment(Runnable onLaunchAssessment) {
        this.onLaunchAssessment = onLaunchAssessment;
    }

    public void setOnNavigate(DestinationListener onNavigate) {
        this.onNavigate = onNavigate;
    }

    public void setOnOpenReview(ReviewListener onOpenReview) {
        this.onOpenReview = onOpenReview;
    }

    public FiveStatePane statePane() {
        return statePane;
    }

    public double latestCompositePri() {
        return latestCompositePri;
    }

    public String latestReadinessBandLabel() {
        return latestReadinessBandLabel;
    }

    public void setReducedMotion(boolean reducedMotion) {
        this.reducedMotion = reducedMotion;
        statePane.setReducedMotion(reducedMotion);
        if (heroGlass != null) {
            heroGlass.setReducedMotion(reducedMotion);
        }
        for (MetricGaugeCard card : activeMetricCards) {
            card.setReducedMotion(reducedMotion);
        }
    }

    public void startVisuals() {
        if (heroGlass != null && !reducedMotion) {
            heroGlass.start();
        }
    }

    public void refresh() {
        disposeHeroAndCards();
        statePane.showLoading("Synchronizing Candidate Readiness", 4);
        try {
            UserProfile user = sessionContext.requireSignedIn();
            TreeMap<java.time.Instant, Attempt> history = assessmentService.getChronologicalAttemptHistory(user.id());
            Attempt latest = history.isEmpty() ? null : history.lastEntry().getValue();
            PortfolioEvaluationSummary portfolio = careerService.evaluateCandidatePortfolio(user.id());
            CareerAndPortfolioService.CompanyEligibilityDashboard companies =
                    careerService.evaluateCompanyMatches(user.id(), latest != null ? latest.id() : null);

            this.latestCompositePri = latest != null ? latest.compositePri() : portfolio.portfolioScorePct() * 0.30;
            this.latestReadinessBandLabel = latest != null
                    ? latest.readinessBand().displayName()
                    : ReadinessBand.fromPri(latestCompositePri).displayName();

            statePane.showPopulated(buildPopulatedContent(user, latest, history.size(), portfolio, companies));
            startVisuals();
        } catch (Exception ex) {
            statePane.showError("Unable to Load Readiness Hub", ex.getMessage(), new Runnable() {
                @Override
                public void run() {
                    refresh();
                }
            });
        }
    }

    public void dispose() {
        disposeHeroAndCards();
        statePane.dispose();
    }

    private void disposeHeroAndCards() {
        if (heroGlass != null) {
            heroGlass.dispose();
            heroGlass = null;
        }
        for (MetricGaugeCard card : activeMetricCards) {
            card.dispose();
        }
        activeMetricCards.clear();
    }

    private ScrollPane buildPopulatedContent(
            UserProfile user,
            Attempt latest,
            int totalAttempts,
            PortfolioEvaluationSummary portfolio,
            CareerAndPortfolioService.CompanyEligibilityDashboard companies
    ) {
        VBox root = new VBox(20);
        root.setPadding(new Insets(8, 8, 24, 8));

        // Hero Greeting & Launch Card inside RefractiveGlassPane
        heroGlass = new RefractiveGlassPane(backdrop, ObsidianCopperTokens.RADIUS_SHELL);
        heroGlass.setReducedMotion(reducedMotion);

        Label kicker = new Label("CANDIDATE READINESS HUB  |  " + user.rollNumber() + "  |  " + user.batchCode());
        kicker.setFont(FontRegistry.mono(11.0, FontWeight.BOLD));
        kicker.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_PRIMARY));

        Label heading = new Label("Welcome back, " + user.fullName());
        heading.setFont(FontRegistry.display(26.0, FontWeight.BOLD));
        heading.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

        Label bandPill = new Label(latestReadinessBandLabel);
        bandPill.getStyleClass().add(badgeClassForBand(latest != null ? latest.readinessBand() : ReadinessBand.fromPri(latestCompositePri)));

        String attemptMeta = latest != null
                ? "Latest submission on " + TS_FORMAT.format(latest.submittedAt() != null ? latest.submittedAt() : latest.startedAt())
                        + "  |  Total attempts: " + totalAttempts
                : "No submitted attempts yet. Launch your baseline evaluation to unlock full topic diagnostics.";
        Label metaLabel = new Label(attemptMeta);
        metaLabel.setFont(FontRegistry.ui(13.0, FontWeight.NORMAL));
        metaLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));
        metaLabel.setWrapText(true);

        TactileCopperButton launchBtn = new TactileCopperButton("Launch Assessment", VectorIcons.IconId.QUIZ);
        launchBtn.setOnAction(e -> {
            if (onLaunchAssessment != null) {
                onLaunchAssessment.run();
            } else if (onNavigate != null) {
                onNavigate.onNavigate(NavDestination.ASSESSMENT_ARENA);
            }
        });

        HBox heroActions = new HBox(12, launchBtn);
        if (latest != null) {
            TactileCopperButton reviewBtn = new TactileCopperButton(
                    "Review Latest Attempt", VectorIcons.IconId.REVIEW, TactileCopperButton.Variant.SECONDARY_GLASS);
            reviewBtn.setOnAction(e -> {
                if (onOpenReview != null) {
                    onOpenReview.onOpenReview(latest.id());
                } else if (onNavigate != null) {
                    onNavigate.onNavigate(NavDestination.SOLUTION_REVIEW);
                }
            });
            heroActions.getChildren().add(reviewBtn);
        }

        HBox titleRow = new HBox(12, heading, bandPill);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        VBox heroContent = new VBox(10, kicker, titleRow, metaLabel, heroActions);
        heroContent.setPadding(new Insets(22));
        heroGlass.setContent(heroContent);

        // 4 KPI Metric Cards (equal width sharing so titles never truncate at 1140x740)
        MetricGaugeCard priCard = new MetricGaugeCard("Composite PRI", VectorIcons.IconId.DASHBOARD);
        priCard.setMetric(latestCompositePri, 100.0, "", latestReadinessBandLabel, MetricGaugeCard.Tone.COPPER);

        double testPct = latest != null ? latest.testScorePct() : 0.0;
        MetricGaugeCard testCard = new MetricGaugeCard("Weighted Test Score", VectorIcons.IconId.TIMER);
        testCard.setMetric(testPct, 100.0, "%", latest != null ? "Latest Attempt" : "Awaiting Attempt",
                testPct >= 75.0 ? MetricGaugeCard.Tone.EMERALD : MetricGaugeCard.Tone.AMBER);

        MetricGaugeCard portfolioCard = new MetricGaugeCard("Portfolio Proof Score", VectorIcons.IconId.PORTFOLIO);
        portfolioCard.setMetric(portfolio.portfolioScorePct(), 100.0, "%",
                "Live: " + portfolio.verifiedProjects() + " of " + portfolio.totalProjects() + " verified",
                portfolio.portfolioScorePct() >= 70.0 ? MetricGaugeCard.Tone.EMERALD : MetricGaugeCard.Tone.COPPER);

        int eligibleCount = companies.eligibleNow().size();
        int totalRoles = eligibleCount + companies.withinReach().size() + companies.targetRoadmap().size();
        MetricGaugeCard roleCard = new MetricGaugeCard("Eligible Company Roles", VectorIcons.IconId.COMPANIES);
        roleCard.setIntegerMetric(eligibleCount, Math.max(1, totalRoles), "",
                companies.withinReach().size() + " additional roles within reach",
                eligibleCount > 0 ? MetricGaugeCard.Tone.EMERALD : MetricGaugeCard.Tone.AMBER);

        HBox kpiRow = new HBox(14, priCard, testCard, portfolioCard, roleCard);
        for (Node node : kpiRow.getChildren()) {
            if (node instanceof MetricGaugeCard) {
                MetricGaugeCard card = (MetricGaugeCard) node;
                card.setPrefWidth(0);
                card.setMinWidth(155);
                card.setMaxWidth(Double.MAX_VALUE);
                card.setReducedMotion(reducedMotion);
                activeMetricCards.add(card);
            }
            HBox.setHgrow(node, Priority.ALWAYS);
        }

        // Bottom 2-column summary: Top Eligible Companies & Portfolio Highlights
        VBox companiesBox = buildCompanySummaryCard(companies);
        VBox portfolioBox = buildPortfolioSummaryCard(portfolio);
        companiesBox.setPrefWidth(0);
        portfolioBox.setPrefWidth(0);
        HBox.setHgrow(companiesBox, Priority.ALWAYS);
        HBox.setHgrow(portfolioBox, Priority.ALWAYS);
        HBox lowerRow = new HBox(16, companiesBox, portfolioBox);

        root.getChildren().addAll(heroGlass, kpiRow, lowerRow);
        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private VBox buildCompanySummaryCard(CareerAndPortfolioService.CompanyEligibilityDashboard companies) {
        VBox card = new VBox(12);
        card.getStyleClass().add("obsidian-card");

        Label title = new Label("Target Company Cutoff Snapshot");
        title.setFont(FontRegistry.display(18.0, FontWeight.SEMI_BOLD));
        title.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

        VBox list = new VBox(8);
        List<CareerAndPortfolioService.CompanyRecommendation> preview = !companies.eligibleNow().isEmpty()
                ? companies.eligibleNow()
                : companies.withinReach();

        if (preview.isEmpty()) {
            Label empty = new Label("Complete an assessment and add projects to evaluate company eligibility.");
            empty.setFont(FontRegistry.ui(12.5, FontWeight.NORMAL));
            empty.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));
            empty.setWrapText(true);
            list.getChildren().add(empty);
        } else {
            int limit = Math.min(4, preview.size());
            for (int i = 0; i < limit; i++) {
                CareerAndPortfolioService.CompanyRecommendation rec = preview.get(i);
                Label name = new Label(rec.match().company().name() + " - " + rec.match().role().roleTitle());
                name.setFont(FontRegistry.ui(13.0, FontWeight.BOLD));
                name.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
                name.setMinWidth(0);
                name.setWrapText(true);
                HBox.setHgrow(name, Priority.ALWAYS);

                Label status = new Label(rec.bucket() == CareerAndPortfolioService.MatchBucket.ELIGIBLE_NOW
                        ? "Eligible Now"
                        : String.format("Delta %.1f%%", rec.match().maxOverallDeficitPct()));
                status.getStyleClass().add(rec.bucket() == CareerAndPortfolioService.MatchBucket.ELIGIBLE_NOW
                        ? "badge-emerald" : "badge-amber");
                status.setMinWidth(Region.USE_PREF_SIZE);

                HBox row = new HBox(10, name, spacer(), status);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(9, 12, 9, 12));
                row.setStyle("-fx-background-color: #1D1C24; -fx-background-radius: 10px; "
                        + "-fx-border-color: rgba(244, 239, 230, 0.08); -fx-border-radius: 10px;");
                list.getChildren().add(row);
            }
        }

        TactileCopperButton openMatcher = new TactileCopperButton(
                "Explore Company Cutoffs", VectorIcons.IconId.COMPANIES, TactileCopperButton.Variant.GHOST);
        openMatcher.setOnAction(e -> {
            if (onNavigate != null) {
                onNavigate.onNavigate(NavDestination.COMPANY_MATCHER);
            }
        });

        card.getChildren().addAll(title, list, openMatcher);
        return card;
    }

    private VBox buildPortfolioSummaryCard(PortfolioEvaluationSummary portfolio) {
        VBox card = new VBox(12);
        card.getStyleClass().add("obsidian-card");

        Label title = new Label("Portfolio Proof-of-Work");
        title.setFont(FontRegistry.display(18.0, FontWeight.SEMI_BOLD));
        title.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

        Label stats = new Label(String.format(
                "%d projects  |  %d Evaluator-verified  |  %d unique stacks",
                portfolio.totalProjects(),
                portfolio.verifiedProjects(),
                portfolio.uniqueTechStacks().size()));
        stats.setFont(FontRegistry.mono(12.0, FontWeight.NORMAL));
        stats.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_HIGHLIGHT));
        stats.setWrapText(true);

        String stackLine = portfolio.uniqueTechStacks().isEmpty()
                ? "No tech stack tags recorded yet."
                : "Stacks: " + String.join(", ", portfolio.uniqueTechStacks());
        Label stacks = new Label(stackLine);
        stacks.setFont(FontRegistry.ui(12.5, FontWeight.NORMAL));
        stacks.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));
        stacks.setWrapText(true);

        TactileCopperButton openPortfolio = new TactileCopperButton(
                "Manage Portfolio Artifacts", VectorIcons.IconId.PORTFOLIO, TactileCopperButton.Variant.GHOST);
        openPortfolio.setOnAction(e -> {
            if (onNavigate != null) {
                onNavigate.onNavigate(NavDestination.PORTFOLIO_HUB);
            }
        });

        card.getChildren().addAll(title, stats, stacks, spacerV(), openPortfolio);
        return card;
    }

    private static String badgeClassForBand(ReadinessBand band) {
        switch (band) {
            case ELITE_READY:
                return "badge-emerald";
            case PLACEMENT_READY:
                return "badge-copper";
            case DEVELOPING:
                return "badge-amber";
            case NEEDS_INTERVENTION:
            default:
                return "badge-crimson";
        }
    }

    private static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    private static Region spacerV() {
        Region r = new Region();
        VBox.setVgrow(r, Priority.ALWAYS);
        return r;
    }
}
