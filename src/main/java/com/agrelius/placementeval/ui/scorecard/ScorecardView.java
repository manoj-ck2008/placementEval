package com.agrelius.placementeval.ui.scorecard;

import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.TraitAxis;
import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import com.agrelius.placementeval.scoring.ReviewEntry;
import com.agrelius.placementeval.ui.components.FiveStatePane;
import com.agrelius.placementeval.ui.components.MetricGaugeCard;
import com.agrelius.placementeval.ui.components.TactileCopperButton;
import com.agrelius.placementeval.ui.shader.AmbientObsidianBackdrop;
import com.agrelius.placementeval.ui.shader.RefractiveGlassPane;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.Map;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

/**
 * Instant post-submission Scorecard displaying Hero Fraunces Composite PRI, Readiness Band,
 * weighted Test vs Portfolio pillars, 5-axis Trait Profile, and TopicMetricsView diagnostics.
 */
public class ScorecardView extends StackPane {

    private final AmbientObsidianBackdrop backdrop;
    private final RefractiveGlassPane heroGlass;
    private final FiveStatePane statePane = new FiveStatePane();
    private final Label priScoreLabel = new Label("0.0");
    private final Label readinessBandBadge = new Label("Pending");
    private final Label thresholdBadge = new Label("Blueprint Status");
    private final MetricGaugeCard testPillarCard =
            new MetricGaugeCard("Weighted Test Score", VectorIcons.IconId.QUIZ);
    private final MetricGaugeCard portfolioPillarCard =
            new MetricGaugeCard("Portfolio Proof Score", VectorIcons.IconId.PORTFOLIO);
    private final VBox traitBarsBox = new VBox(10);
    private final TopicMetricsView topicMetricsView = new TopicMetricsView();

    private Runnable onOpenSolutionReview;
    private Runnable onOpenCompanyMatcher;

    public ScorecardView() {
        this(null);
    }

    public ScorecardView(AmbientObsidianBackdrop backdrop) {
        this.backdrop = backdrop;
        this.heroGlass = new RefractiveGlassPane(backdrop, ObsidianCopperTokens.RADIUS_SHELL);
        this.heroGlass.setPadding(new Insets(22));
        getChildren().add(statePane);
        statePane.showEmpty(
                VectorIcons.IconId.DASHBOARD,
                "No Attempt Scorecard Selected",
                "Complete an Assessment Blueprint or select an attempt from History to view diagnostics.",
                null,
                null
        );
    }

    public void setOnOpenSolutionReview(Runnable onOpenSolutionReview) {
        this.onOpenSolutionReview = onOpenSolutionReview;
    }

    public void setOnOpenCompanyMatcher(Runnable onOpenCompanyMatcher) {
        this.onOpenCompanyMatcher = onOpenCompanyMatcher;
    }

    public void setReducedMotion(boolean reducedMotion) {
        statePane.setReducedMotion(reducedMotion);
        heroGlass.setReducedMotion(reducedMotion);
        testPillarCard.setReducedMotion(reducedMotion);
        portfolioPillarCard.setReducedMotion(reducedMotion);
    }

    public void startVisuals() {
        heroGlass.start();
    }

    public void render(PlacementReadinessReport report) {
        if (report == null) {
            statePane.showEmpty(
                    VectorIcons.IconId.DASHBOARD,
                    "No Attempt Scorecard Selected",
                    "Complete an Assessment Blueprint to generate your Placement Readiness Index.",
                    null,
                    null
            );
            return;
        }

        priScoreLabel.setText(String.format("%.1f", report.compositePri()));
        readinessBandBadge.setText(report.readinessBand().displayName());
        readinessBandBadge.getStyleClass().removeAll("badge-emerald", "badge-copper", "badge-amber", "badge-crimson");
        readinessBandBadge.getStyleClass().add(badgeClassForBand(report.readinessBand()));

        thresholdBadge.setText(report.passedBlueprintThreshold() ? "Blueprint Passed" : "Below Passing PRI");
        thresholdBadge.getStyleClass().removeAll("badge-emerald", "badge-amber");
        thresholdBadge.getStyleClass().add(report.passedBlueprintThreshold() ? "badge-emerald" : "badge-amber");

        int itemCount = report.reviewEntries().size();
        java.util.Set<com.agrelius.placementeval.domain.QuestionType> distinctFormats = new java.util.HashSet<>();
        for (ReviewEntry entry : report.reviewEntries()) {
            distinctFormats.add(entry.questionType());
        }
        long formatCount = distinctFormats.size();
        String testSub = itemCount == 0
                ? "Blueprint summary metrics reconstructed"
                : String.format("%d evaluated question%s across %d format%s",
                        itemCount, itemCount == 1 ? "" : "s",
                        formatCount, formatCount == 1 ? "" : "s");
        testPillarCard.setMetric(
                report.testScorePct(),
                100.0,
                "%",
                testSub,
                toneForScore(report.testScorePct())
        );
        portfolioPillarCard.setMetric(
                report.portfolioScorePct(),
                100.0,
                "%",
                report.masteredTechStacks().size() + " unique mastered tech stacks",
                toneForScore(report.portfolioScorePct())
        );

        renderTraitProfile(report.traitProfile());
        topicMetricsView.render(report);

        statePane.showPopulated(buildPopulatedLayout());
    }

    public String priScoreText() {
        return priScoreLabel.getText();
    }

    public String readinessBandText() {
        return readinessBandBadge.getText();
    }

    public void dispose() {
        statePane.dispose();
        heroGlass.dispose();
        testPillarCard.dispose();
        portfolioPillarCard.dispose();
    }

    private Node buildPopulatedLayout() {
        VBox content = new VBox(18);
        content.setPadding(new Insets(24));

        // Hero RefractiveGlassPane PRI Card
        Label heroKicker = new Label("PLACEMENT READINESS INDEX (PRI)");
        heroKicker.setFont(FontRegistry.mono(11.5, FontWeight.BOLD));
        heroKicker.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_HIGHLIGHT));

        priScoreLabel.setFont(FontRegistry.display(46.0, FontWeight.BOLD));
        priScoreLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

        Label outOfLbl = new Label("/ 100");
        outOfLbl.setFont(FontRegistry.mono(16.0, FontWeight.BOLD));
        outOfLbl.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));

        HBox scoreRow = new HBox(8, priScoreLabel, outOfLbl);
        scoreRow.setAlignment(Pos.BASELINE_LEFT);

        HBox badgeRow = new HBox(10, readinessBandBadge, thresholdBadge);
        badgeRow.setAlignment(Pos.CENTER_LEFT);

        VBox heroLeft = new VBox(8, heroKicker, scoreRow, badgeRow);

        TactileCopperButton reviewBtn =
                new TactileCopperButton("Open Solution Review", VectorIcons.IconId.REVIEW);
        reviewBtn.setOnAction(e -> {
            if (onOpenSolutionReview != null) {
                onOpenSolutionReview.run();
            }
        });

        TactileCopperButton matcherBtn =
                new TactileCopperButton("Company Cutoffs", VectorIcons.IconId.COMPANIES, TactileCopperButton.Variant.SECONDARY_GLASS);
        matcherBtn.setOnAction(e -> {
            if (onOpenCompanyMatcher != null) {
                onOpenCompanyMatcher.run();
            }
        });

        HBox heroActions = new HBox(10, reviewBtn, matcherBtn);
        heroActions.setAlignment(Pos.CENTER_RIGHT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox heroContent = new HBox(16, heroLeft, spacer, heroActions);
        heroContent.setAlignment(Pos.CENTER_LEFT);
        heroGlass.setContent(heroContent);

        // Pillars + 5-Axis Traits
        HBox.setHgrow(testPillarCard, Priority.ALWAYS);
        HBox.setHgrow(portfolioPillarCard, Priority.ALWAYS);
        HBox pillarsRow = new HBox(14, testPillarCard, portfolioPillarCard);

        VBox traitsCard = new VBox(12);
        traitsCard.getStyleClass().add("obsidian-card");
        Label traitsHeading = new Label("5-Axis Engineering & Behavioral Trait Profile");
        traitsHeading.getStyleClass().add("section-heading");
        traitsCard.getChildren().addAll(traitsHeading, traitBarsBox);

        content.getChildren().addAll(heroGlass, pillarsRow, traitsCard, topicMetricsView);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private void renderTraitProfile(Map<TraitAxis, Double> profile) {
        traitBarsBox.getChildren().clear();
        if (profile.isEmpty()) {
            Label none = new Label("No behavioral or architectural trait axes evaluated in this blueprint.");
            none.getStyleClass().add("ui-muted");
            traitBarsBox.getChildren().add(none);
            return;
        }
        for (TraitAxis axis : TraitAxis.values()) {
            Double score = profile.get(axis);
            Label nameLbl = new Label(axis.displayName());
            nameLbl.setPrefWidth(190);
            nameLbl.setMinWidth(160);
            nameLbl.setFont(FontRegistry.ui(13.0, FontWeight.SEMI_BOLD));
            nameLbl.setTextFill(ObsidianCopperTokens.color(
                    score != null ? ObsidianCopperTokens.TEXT_IVORY : ObsidianCopperTokens.TEXT_STONE));

            double pctRatio = score != null ? Math.max(0.0, Math.min(1.0, score / 100.0)) : 0.0;
            ProgressBar bar = new ProgressBar(pctRatio);
            bar.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(bar, Priority.ALWAYS);
            if (score != null) {
                bar.getStyleClass().add(score >= 75.0
                        ? ObsidianCopperTokens.TIMER_NORMAL_CLASS
                        : (score >= 50.0 ? ObsidianCopperTokens.TIMER_WARNING_CLASS : ObsidianCopperTokens.TIMER_CRITICAL_CLASS));
            } else {
                bar.setOpacity(0.35);
            }

            Label pctLbl = new Label(score != null ? String.format("%.1f%%", score) : "Not Tested");
            pctLbl.setMinWidth(74);
            pctLbl.setPrefWidth(74);
            pctLbl.setAlignment(Pos.CENTER_RIGHT);
            pctLbl.setFont(score != null ? FontRegistry.mono(13.0, FontWeight.BOLD) : FontRegistry.ui(11.5, FontWeight.NORMAL));
            pctLbl.setTextFill(ObsidianCopperTokens.color(
                    score != null ? ObsidianCopperTokens.COPPER_HIGHLIGHT : ObsidianCopperTokens.TEXT_STONE));

            HBox row = new HBox(12, nameLbl, bar, pctLbl);
            row.setAlignment(Pos.CENTER_LEFT);
            traitBarsBox.getChildren().add(row);
        }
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

    private static MetricGaugeCard.Tone toneForScore(double score) {
        if (score >= 75.0) {
            return MetricGaugeCard.Tone.EMERALD;
        }
        if (score >= 50.0) {
            return MetricGaugeCard.Tone.AMBER;
        }
        return MetricGaugeCard.Tone.CRIMSON;
    }
}
