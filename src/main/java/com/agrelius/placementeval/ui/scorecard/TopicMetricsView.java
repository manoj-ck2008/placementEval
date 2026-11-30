package com.agrelius.placementeval.ui.scorecard;

import com.agrelius.placementeval.domain.TopicMetric;
import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import com.agrelius.placementeval.scoring.RemediationAction;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.List;
import java.util.PriorityQueue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

/**
 * Separates topic diagnostics into Strengths (>= 75%), Developing (50% to 74.99%),
 * and Weaknesses (< 50%), paired with the PriorityQueue study remediation roadmap.
 */
public class TopicMetricsView extends VBox {

    private final HBox bucketsRow = new HBox(14);
    private final VBox strengthsBox = new VBox(10);
    private final VBox developingBox = new VBox(10);
    private final VBox weaknessesBox = new VBox(10);
    private final VBox roadmapBox = new VBox(10);

    private int strengthCount;
    private int developingCount;
    private int weaknessCount;
    private int remediationCount;

    public TopicMetricsView() {
        super(18);

        VBox strengthsPanel = buildBucketPanel("Strengths (>= 75%)", VectorIcons.IconId.CHECK,
                ObsidianCopperTokens.EMERALD_SAFE, strengthsBox);
        VBox developingPanel = buildBucketPanel("Developing (50% - 74.9%)", VectorIcons.IconId.WARN,
                ObsidianCopperTokens.AMBER_WARN, developingBox);
        VBox weaknessesPanel = buildBucketPanel("Weaknesses (< 50%)", VectorIcons.IconId.ALERT,
                ObsidianCopperTokens.CRIMSON_ALERT, weaknessesBox);

        HBox.setHgrow(strengthsPanel, Priority.ALWAYS);
        HBox.setHgrow(developingPanel, Priority.ALWAYS);
        HBox.setHgrow(weaknessesPanel, Priority.ALWAYS);
        bucketsRow.getChildren().addAll(strengthsPanel, developingPanel, weaknessesPanel);

        VBox roadmapCard = new VBox(12);
        roadmapCard.getStyleClass().add("obsidian-card");
        Label roadmapTitle = new Label("Prioritized Remediation Roadmap");
        roadmapTitle.getStyleClass().add("section-heading");
        Label roadmapSubtitle = new Label("Ordered by largest accuracy deficit against the 75% Strength benchmark.");
        roadmapSubtitle.getStyleClass().add("ui-muted");
        roadmapCard.getChildren().addAll(roadmapTitle, roadmapSubtitle, roadmapBox);

        getChildren().addAll(bucketsRow, roadmapCard);
    }

    public void render(PlacementReadinessReport report) {
        strengthsBox.getChildren().clear();
        developingBox.getChildren().clear();
        weaknessesBox.getChildren().clear();
        roadmapBox.getChildren().clear();

        if (report == null) {
            strengthCount = 0;
            developingCount = 0;
            weaknessCount = 0;
            remediationCount = 0;
            return;
        }

        List<TopicMetric> strengths = report.strengths();
        List<TopicMetric> developing = report.developing();
        List<TopicMetric> weaknesses = report.weaknesses();

        this.strengthCount = strengths.size();
        this.developingCount = developing.size();
        this.weaknessCount = weaknesses.size();

        populateTopicCards(strengthsBox, strengths, ObsidianCopperTokens.EMERALD_SAFE,
                ObsidianCopperTokens.TIMER_NORMAL_CLASS, "No topics at Strength level yet.");
        populateTopicCards(developingBox, developing, ObsidianCopperTokens.AMBER_WARN,
                ObsidianCopperTokens.TIMER_WARNING_CLASS, "No topics in Developing range.");
        populateTopicCards(weaknessesBox, weaknesses, ObsidianCopperTokens.CRIMSON_ALERT,
                ObsidianCopperTokens.TIMER_CRITICAL_CLASS, "Zero weak topics recorded.");

        PriorityQueue<RemediationAction> queue = report.remediationQueue();
        this.remediationCount = queue.size();
        if (queue.isEmpty()) {
            Label emptyLbl = new Label("Every evaluated topic meets the Strength threshold (>= 75%).");
            emptyLbl.getStyleClass().add("ui-muted");
            roadmapBox.getChildren().add(emptyLbl);
            return;
        }
        int step = 1;
        while (!queue.isEmpty()) {
            roadmapBox.getChildren().add(buildRemediationRow(step++, queue.poll()));
        }
    }

    public int strengthCount() {
        return strengthCount;
    }

    public int developingCount() {
        return developingCount;
    }

    public int weaknessCount() {
        return weaknessCount;
    }

    public int remediationCount() {
        return remediationCount;
    }

    private static VBox buildBucketPanel(
            String title,
            VectorIcons.IconId iconId,
            String accentHex,
            VBox itemsContainer
    ) {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("obsidian-card");

        HBox header = new HBox(8, VectorIcons.icon(iconId, 18.0, accentHex));
        header.setAlignment(Pos.CENTER_LEFT);
        Label titleLbl = new Label(title);
        titleLbl.setFont(FontRegistry.display(15.5, FontWeight.BOLD));
        titleLbl.setTextFill(ObsidianCopperTokens.color(accentHex));
        header.getChildren().add(titleLbl);

        panel.getChildren().addAll(header, itemsContainer);
        return panel;
    }

    private static void populateTopicCards(
            VBox container,
            List<TopicMetric> metrics,
            String accentHex,
            String progressCssClass,
            String emptyMessage
    ) {
        if (metrics.isEmpty()) {
            Label empty = new Label(emptyMessage);
            empty.getStyleClass().add("ui-muted");
            empty.setWrapText(true);
            container.getChildren().add(empty);
            return;
        }
        for (TopicMetric metric : metrics) {
            VBox row = new VBox(6);
            row.getStyleClass().add("obsidian-card-elevated");

            Label name = new Label(metric.topicDomain().displayName());
            name.setFont(FontRegistry.ui(13.0, FontWeight.BOLD));
            name.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

            Label pct = new Label(String.format("%.1f%%", metric.accuracyPct()));
            pct.setFont(FontRegistry.mono(13.0, FontWeight.BOLD));
            pct.setTextFill(ObsidianCopperTokens.color(accentHex));

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox top = new HBox(8, name, spacer, pct);
            top.setAlignment(Pos.CENTER_LEFT);

            ProgressBar bar = new ProgressBar(Math.max(0.0, Math.min(1.0, metric.accuracyPct() / 100.0)));
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.getStyleClass().add(progressCssClass);

            Label pts = new Label(String.format("%.2f / %.2f pts", metric.earnedPoints(), metric.maxPoints()));
            pts.getStyleClass().add("ui-muted");

            row.getChildren().addAll(top, bar, pts);
            container.getChildren().add(row);
        }
    }

    private static Node buildRemediationRow(int rank, RemediationAction action) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("obsidian-card-elevated");

        Label rankLbl = new Label("#" + rank);
        rankLbl.setFont(FontRegistry.mono(13.0, FontWeight.BOLD));
        rankLbl.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_HIGHLIGHT));

        Label topicLbl = new Label(action.topicDomain().displayName());
        topicLbl.setFont(FontRegistry.ui(13.5, FontWeight.BOLD));
        topicLbl.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

        Label focusLbl = new Label(action.recommendedFocus());
        focusLbl.getStyleClass().add("ui-muted");
        focusLbl.setWrapText(true);

        VBox textCol = new VBox(3, topicLbl, focusLbl);
        HBox.setHgrow(textCol, Priority.ALWAYS);

        Label deficitBadge = new Label(String.format("-%.1f%% gap (%.1f%% / %.0f%%)",
                action.deficitPct(), action.currentAccuracyPct(), action.targetAccuracyPct()));
        deficitBadge.getStyleClass().add(
                action.deficitPct() >= 25.0 ? "badge-crimson" : "badge-amber");

        row.getChildren().addAll(rankLbl, textCol, deficitBadge);
        return row;
    }
}
