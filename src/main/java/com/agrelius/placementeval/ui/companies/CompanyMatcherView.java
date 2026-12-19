package com.agrelius.placementeval.ui.companies;

import com.agrelius.placementeval.persistence.CompanyRoleMatch;
import com.agrelius.placementeval.persistence.TopicCutoffGap;
import com.agrelius.placementeval.service.CareerAndPortfolioService;
import com.agrelius.placementeval.service.CareerAndPortfolioService.CompanyEligibilityDashboard;
import com.agrelius.placementeval.service.CareerAndPortfolioService.CompanyRecommendation;
import com.agrelius.placementeval.service.CareerAndPortfolioService.MatchBucket;
import com.agrelius.placementeval.ui.nav.GooeyTabStrip;
import com.agrelius.placementeval.ui.shader.AmbientObsidianBackdrop;
import com.agrelius.placementeval.ui.shader.RefractiveGlassPane;
import com.agrelius.placementeval.ui.theme.ConcentricRadius;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

/**
 * Placement Cutoffs & Company Matcher view grouping SQL role matches into Eligible Now,
 * Within Reach, and Target Roadmap with exact per-topic gap deltas and course guidance.
 */
public final class CompanyMatcherView extends VBox {

    private static final String TAB_ELIGIBLE = "eligible";
    private static final String TAB_REACH = "reach";
    private static final String TAB_ROADMAP = "roadmap";

    private final CareerAndPortfolioService careerService;
    private final GooeyTabStrip bucketTabs;
    private final VBox roleListBox = new VBox(10);
    private final RefractiveGlassPane detailGlassPane;
    private final VBox detailContentBox = new VBox(14);
    private final Label summaryBannerLabel = new Label("Evaluate your latest readiness against hiring cutoffs.");

    private CompanyEligibilityDashboard dashboard = new CompanyEligibilityDashboard(
            Collections.emptyList(),
            Collections.emptyList(),
            Collections.emptyList()
    );
    private MatchBucket activeBucket = MatchBucket.ELIGIBLE_NOW;
    private CompanyRecommendation selectedRecommendation;

    public CompanyMatcherView(CareerAndPortfolioService careerService) {
        this(careerService, null);
    }

    public CompanyMatcherView(CareerAndPortfolioService careerService, AmbientObsidianBackdrop backdrop) {
        super(16);
        this.careerService = Objects.requireNonNull(careerService, "careerService must not be null");
        setPadding(new Insets(20));

        Label title = new Label("Company Cutoff Matcher");
        title.getStyleClass().add("display-title");
        title.setFont(FontRegistry.display(26.0, FontWeight.BOLD));

        summaryBannerLabel.setFont(FontRegistry.ui(13.0, FontWeight.NORMAL));
        summaryBannerLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));

        VBox headerBox = new VBox(4, title, summaryBannerLabel);

        this.bucketTabs = new GooeyTabStrip(backdrop, buildTabSpecs(0, 0, 0));
        this.bucketTabs.setOnTabSelected(tabId -> {
            switch (tabId) {
                case TAB_REACH:
                    activeBucket = MatchBucket.WITHIN_REACH;
                    break;
                case TAB_ROADMAP:
                    activeBucket = MatchBucket.TARGET_ROADMAP;
                    break;
                default:
                    activeBucket = MatchBucket.ELIGIBLE_NOW;
                    break;
            }
            renderActiveBucket();
        });

        ScrollPane listScroll = new ScrollPane(roleListBox);
        listScroll.setFitToWidth(true);
        listScroll.setPrefWidth(360);
        listScroll.setMinWidth(290);

        detailContentBox.setPadding(new Insets(18));
        ScrollPane detailScroll = new ScrollPane(detailContentBox);
        detailScroll.setFitToWidth(true);

        this.detailGlassPane = new RefractiveGlassPane(backdrop, ObsidianCopperTokens.RADIUS_CARD);
        this.detailGlassPane.setContent(detailScroll);
        HBox.setHgrow(this.detailGlassPane, Priority.ALWAYS);

        HBox splitPane = new HBox(16, listScroll, detailGlassPane);
        VBox.setVgrow(splitPane, Priority.ALWAYS);

        getChildren().addAll(headerBox, bucketTabs, splitPane);
    }

    public void loadForUser(UUID userId, UUID attemptId) {
        Objects.requireNonNull(userId, "userId must not be null");
        this.dashboard = careerService.evaluateCompanyMatches(userId, attemptId);

        int eligibleCount = dashboard.eligibleNow().size();
        int reachCount = dashboard.withinReach().size();
        int roadmapCount = dashboard.targetRoadmap().size();

        summaryBannerLabel.setText(String.format(
                Locale.ROOT,
                "%d Eligible Now  |  %d Within Reach (<= 15%% deficit)  |  %d Target Roadmap",
                eligibleCount, reachCount, roadmapCount
        ));

        bucketTabs.setTabs(buildTabSpecs(eligibleCount, reachCount, roadmapCount));
        if (eligibleCount > 0) {
            selectBucket(MatchBucket.ELIGIBLE_NOW);
        } else if (reachCount > 0) {
            selectBucket(MatchBucket.WITHIN_REACH);
        } else {
            selectBucket(MatchBucket.TARGET_ROADMAP);
        }
    }

    public void selectBucket(MatchBucket bucket) {
        this.activeBucket = bucket == null ? MatchBucket.ELIGIBLE_NOW : bucket;
        String tabId;
        switch (this.activeBucket) {
            case ELIGIBLE_NOW:
                tabId = TAB_ELIGIBLE;
                break;
            case WITHIN_REACH:
                tabId = TAB_REACH;
                break;
            case TARGET_ROADMAP:
            default:
                tabId = TAB_ROADMAP;
                break;
        }
        bucketTabs.selectTab(tabId);
        renderActiveBucket();
    }

    public CompanyEligibilityDashboard currentDashboard() {
        return dashboard;
    }

    public List<CompanyRecommendation> visibleRecommendations() {
        switch (activeBucket) {
            case ELIGIBLE_NOW:
                return dashboard.eligibleNow();
            case WITHIN_REACH:
                return dashboard.withinReach();
            case TARGET_ROADMAP:
            default:
                return dashboard.targetRoadmap();
        }
    }

    public CompanyRecommendation selectedRecommendation() {
        return selectedRecommendation;
    }

    public void startVisuals() {
        bucketTabs.start();
        detailGlassPane.start();
    }

    public void setReducedMotion(boolean reducedMotion) {
        bucketTabs.setReducedMotion(reducedMotion);
        detailGlassPane.setReducedMotion(reducedMotion);
    }

    public void dispose() {
        bucketTabs.stop();
        detailGlassPane.dispose();
    }

    private void renderActiveBucket() {
        List<CompanyRecommendation> items = visibleRecommendations();
        roleListBox.getChildren().clear();

        if (items.isEmpty()) {
            selectedRecommendation = null;
            VBox emptyCard = new VBox(8);
            emptyCard.getStyleClass().add("obsidian-card");
            Label emptyTitle = new Label("No roles in this eligibility tier");
            emptyTitle.getStyleClass().add("card-title");
            Label emptyHint = new Label("Switch tabs or strengthen weak topics and portfolio proofs to unlock additional roles.");
            emptyHint.getStyleClass().add("ui-muted");
            emptyHint.setWrapText(true);
            emptyCard.getChildren().addAll(emptyTitle, emptyHint);
            roleListBox.getChildren().add(emptyCard);
            renderDetailCard(null);
            return;
        }

        if (selectedRecommendation == null || !items.contains(selectedRecommendation)) {
            selectedRecommendation = items.get(0);
        }

        for (CompanyRecommendation rec : items) {
            roleListBox.getChildren().add(buildRoleSummaryCard(rec));
        }
        renderDetailCard(selectedRecommendation);
    }

    private VBox buildRoleSummaryCard(CompanyRecommendation rec) {
        CompanyRoleMatch match = rec.match();
        boolean isSelected = rec.equals(selectedRecommendation);

        VBox card = new VBox(8);
        card.getStyleClass().add(isSelected ? "obsidian-card-elevated" : "obsidian-card");
        double cardRadius = ConcentricRadius.inner(ObsidianCopperTokens.RADIUS_CARD, 2.0);
        if (isSelected) {
            card.setStyle("-fx-background-radius: " + String.format(Locale.ROOT, "%.1fpx", cardRadius)
                    + "; -fx-border-color: " + ObsidianCopperTokens.COPPER_PRIMARY
                    + "; -fx-border-radius: " + String.format(Locale.ROOT, "%.1fpx", cardRadius) + ";");
        }

        HBox topRow = new HBox(8);
        topRow.setAlignment(Pos.CENTER_LEFT);
        Label companyName = new Label(match.company().name());
        companyName.setFont(FontRegistry.ui(14.0, FontWeight.BOLD));
        companyName.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        companyName.setMinWidth(0);
        companyName.setWrapText(true);
        HBox.setHgrow(companyName, Priority.ALWAYS);

        Label statusBadge = new Label(formatBucketBadgeText(rec));
        statusBadge.setMinWidth(Region.USE_PREF_SIZE);
        statusBadge.getStyleClass().add(badgeClassForBucket(rec.bucket()));
        topRow.getChildren().addAll(companyName, statusBadge);

        Label roleTitle = new Label(match.role().roleTitle() + "  (" + match.role().ctcBand() + ")");
        roleTitle.setWrapText(true);
        roleTitle.setFont(FontRegistry.ui(13.0, FontWeight.SEMI_BOLD));
        roleTitle.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_HIGHLIGHT));

        Label metaLine = new Label(String.format(
                Locale.ROOT,
                "Min PRI %.1f  |  Min CGPA %.2f  |  %s",
                match.role().minPri(), match.role().minCgpa(), match.company().tier().replace('_', ' ')
        ));
        metaLine.setWrapText(true);
        metaLine.setFont(FontRegistry.mono(11.5, FontWeight.NORMAL));
        metaLine.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));

        card.getChildren().addAll(topRow, roleTitle, metaLine);
        card.setCursor(javafx.scene.Cursor.HAND);
        card.setOnMouseClicked(e -> {
            selectedRecommendation = rec;
            renderActiveBucket();
        });
        return card;
    }

    private void renderDetailCard(CompanyRecommendation rec) {
        detailContentBox.getChildren().clear();
        if (rec == null) {
            Label prompt = new Label("Select a company role to inspect cutoff gaps and preparation roadmap.");
            prompt.getStyleClass().add("ui-muted");
            detailContentBox.getChildren().add(prompt);
            return;
        }

        CompanyRoleMatch match = rec.match();

        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.TOP_LEFT);
        Label roleHeading = new Label(match.company().name() + " - " + match.role().roleTitle());
        roleHeading.setWrapText(true);
        roleHeading.setMinWidth(0);
        roleHeading.setFont(FontRegistry.display(21.0, FontWeight.BOLD));
        roleHeading.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        HBox.setHgrow(roleHeading, Priority.ALWAYS);
        Label ctcBadge = new Label(match.role().ctcBand());
        ctcBadge.setMinWidth(Region.USE_PREF_SIZE);
        ctcBadge.getStyleClass().add("badge-copper");
        headerRow.getChildren().addAll(roleHeading, ctcBadge);

        Label overview = new Label(match.company().overview() + " (" + match.company().industry() + ")");
        overview.setWrapText(true);
        overview.getStyleClass().add("ui-muted");

        VBox priStat = buildStatPill("Candidate PRI", String.format(Locale.ROOT, "%.1f / %.1f", match.candidatePri(), match.role().minPri()),
                match.priGap() <= 0.0001);
        VBox cgpaStat = buildStatPill("CGPA", String.format(Locale.ROOT, "%.2f / %.2f", match.candidateCgpa(), match.role().minCgpa()),
                match.cgpaGap() <= 0.0001);
        VBox pfStat = buildStatPill("Preferred Artifact", match.role().preferredProjectType().displayName(),
                match.preferredProjectMatched());
        VBox[] stats = { priStat, cgpaStat, pfStat };
        for (VBox stat : stats) {
            stat.setPrefWidth(0);
            stat.setMinWidth(105);
            stat.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(stat, Priority.ALWAYS);
        }
        HBox metricsRow = new HBox(10, priStat, cgpaStat, pfStat);

        Label topicSectionTitle = new Label("Per-Topic Cutoff Breakdown");
        topicSectionTitle.getStyleClass().add("section-heading");
        VBox topicRows = new VBox(8);
        for (TopicCutoffGap gap : match.topicGaps()) {
            topicRows.getChildren().add(buildTopicGapRow(gap));
        }
        if (match.topicGaps().isEmpty()) {
            Label noTopicCutoffs = new Label("No topic-specific cutoffs configured for this role.");
            noTopicCutoffs.getStyleClass().add("ui-muted");
            topicRows.getChildren().add(noTopicCutoffs);
        }

        Label stackTitle = new Label("Required Tech Stack");
        stackTitle.getStyleClass().add("card-title");
        FlowPane stackFlow = new FlowPane(8, 8);
        for (String stack : match.role().requiredStack().split(",")) {
            String trimmed = stack.trim();
            if (!trimmed.isEmpty()) {
                Label chip = new Label(trimmed);
                chip.getStyleClass().add("badge-copper");
                stackFlow.getChildren().add(chip);
            }
        }

        Label roadmapTitle = new Label("Personalized Improvement Roadmap");
        roadmapTitle.getStyleClass().add("section-heading");
        VBox roadmapBox = new VBox(6);
        for (String action : rec.actionItems()) {
            HBox row = new HBox(8);
            row.setAlignment(Pos.TOP_LEFT);
            row.getChildren().add(VectorIcons.icon(VectorIcons.IconId.CHECK, 14.0, ObsidianCopperTokens.COPPER_PRIMARY));
            Label actionLbl = new Label(action);
            actionLbl.setWrapText(true);
            actionLbl.getStyleClass().add("ui-label");
            row.getChildren().add(actionLbl);
            roadmapBox.getChildren().add(row);
        }

        detailContentBox.getChildren().addAll(
                headerRow, overview, metricsRow, topicSectionTitle, topicRows, stackTitle, stackFlow, roadmapTitle, roadmapBox
        );
    }

    private static VBox buildStatPill(String title, String value, boolean met) {
        VBox box = new VBox(4);
        box.getStyleClass().add("obsidian-card-elevated");
        box.setPadding(new Insets(10, 12, 10, 12));
        Label lblTitle = new Label(title);
        lblTitle.getStyleClass().add("ui-muted");
        lblTitle.setWrapText(true);
        Label lblValue = new Label(value);
        lblValue.setFont(FontRegistry.mono(13.0, FontWeight.BOLD));
        lblValue.setTextFill(ObsidianCopperTokens.color(
                met ? ObsidianCopperTokens.EMERALD_SAFE : ObsidianCopperTokens.AMBER_WARN));
        lblValue.setWrapText(true);
        box.getChildren().addAll(lblTitle, lblValue);
        return box;
    }

    private static HBox buildTopicGapRow(TopicCutoffGap gap) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("obsidian-card");
        row.setPadding(new Insets(10, 12, 10, 12));

        Label topicName = new Label(gap.topicDomain().displayName());
        topicName.setFont(FontRegistry.ui(13.0, FontWeight.SEMI_BOLD));
        topicName.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        topicName.setMinWidth(0);
        topicName.setWrapText(true);
        HBox.setHgrow(topicName, Priority.ALWAYS);

        Label scoreLbl = new Label(String.format(
                Locale.ROOT, "%.1f%% / %.1f%%", gap.candidateAccuracyPct(), gap.minTopicPct()));
        scoreLbl.setFont(FontRegistry.mono(12.5, FontWeight.BOLD));
        scoreLbl.setMinWidth(Region.USE_PREF_SIZE);

        Label deltaLbl = new Label(gap.met()
                ? "CUTOFF MET"
                : String.format(Locale.ROOT, "-%.1f%% GAP", gap.deficitPct()));
        deltaLbl.setMinWidth(Region.USE_PREF_SIZE);
        deltaLbl.getStyleClass().add(gap.met() ? "badge-emerald"
                : (gap.deficitPct() <= 15.0 ? "badge-amber" : "badge-crimson"));

        row.getChildren().addAll(topicName, scoreLbl, deltaLbl);
        return row;
    }

    private static List<GooeyTabStrip.TabSpec> buildTabSpecs(int eligible, int reach, int roadmap) {
        return Arrays.asList(
                new GooeyTabStrip.TabSpec(TAB_ELIGIBLE, "Eligible (" + eligible + ")", VectorIcons.IconId.CHECK),
                new GooeyTabStrip.TabSpec(TAB_REACH, "Within Reach (" + reach + ")", VectorIcons.IconId.WARN),
                new GooeyTabStrip.TabSpec(TAB_ROADMAP, "Roadmap (" + roadmap + ")", VectorIcons.IconId.COMPANIES)
        );
    }

    private static String formatBucketBadgeText(CompanyRecommendation rec) {
        switch (rec.bucket()) {
            case ELIGIBLE_NOW:
                return "ELIGIBLE NOW";
            case WITHIN_REACH:
                return String.format(Locale.ROOT, "GAP %.1f%%", rec.match().maxOverallDeficitPct());
            case TARGET_ROADMAP:
            default:
                return String.format(Locale.ROOT, "DEFICIT %.1f%%", rec.match().maxOverallDeficitPct());
        }
    }

    private static String badgeClassForBucket(MatchBucket bucket) {
        switch (bucket) {
            case ELIGIBLE_NOW:
                return "badge-emerald";
            case WITHIN_REACH:
                return "badge-amber";
            case TARGET_ROADMAP:
            default:
                return "badge-copper";
        }
    }
}
