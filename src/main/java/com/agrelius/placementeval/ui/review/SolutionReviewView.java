package com.agrelius.placementeval.ui.review;

import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import com.agrelius.placementeval.scoring.ReviewEntry;
import com.agrelius.placementeval.scoring.ReviewFilterMode;
import com.agrelius.placementeval.collections.SolutionReviewFilter;
import com.agrelius.placementeval.ui.components.FiveStatePane;
import com.agrelius.placementeval.ui.components.TactileCopperButton;
import com.agrelius.placementeval.ui.nav.GooeyTabStrip;
import com.agrelius.placementeval.ui.shader.AmbientObsidianBackdrop;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.Arrays;
import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

/**
 * Interactive post-submission Solution Review workspace powered by SolutionReviewFilter
 * (explicit Iterator traversal) and GooeyTabStrip filter tabs.
 */
public class SolutionReviewView extends StackPane {

    private final FiveStatePane statePane = new FiveStatePane();
    private final SolutionReviewFilter reviewFilter = new SolutionReviewFilter();
    private final GooeyTabStrip filterTabs;
    private final VBox entriesList = new VBox(12);
    private final Label summaryLabel = new Label("0 items shown");

    private PlacementReadinessReport currentReport;
    private ReviewFilterMode currentMode = ReviewFilterMode.ALL;
    private int visibleEntryCount;
    private boolean syncingFilterTab;
    private Runnable onBackToScorecard;

    public SolutionReviewView() {
        this(null);
    }

    public SolutionReviewView(AmbientObsidianBackdrop backdrop) {
        this.filterTabs = new GooeyTabStrip(backdrop, Arrays.asList(
                new GooeyTabStrip.TabSpec(ReviewFilterMode.ALL.name(), "All", VectorIcons.IconId.REVIEW),
                new GooeyTabStrip.TabSpec(ReviewFilterMode.INCORRECT.name(), "Incorrect", VectorIcons.IconId.ALERT),
                new GooeyTabStrip.TabSpec(ReviewFilterMode.FLAGGED.name(), "Flagged", VectorIcons.IconId.FLAG),
                new GooeyTabStrip.TabSpec(ReviewFilterMode.WEAK_TOPICS.name(), "Weak Topics", VectorIcons.IconId.WARN)
        ));
        this.filterTabs.setOnTabSelected(tabId -> {
            if (!syncingFilterTab) {
                applyFilter(ReviewFilterMode.valueOf(tabId));
            }
        });

        getChildren().add(statePane);
        statePane.showEmpty(
                VectorIcons.IconId.REVIEW,
                "No Attempt Selected for Solution Review",
                "Submit an assessment or choose a historical attempt to inspect question-by-question rationales.",
                null,
                null
        );
    }

    public void setOnBackToScorecard(Runnable onBackToScorecard) {
        this.onBackToScorecard = onBackToScorecard;
    }

    public void setReducedMotion(boolean reducedMotion) {
        statePane.setReducedMotion(reducedMotion);
        filterTabs.setReducedMotion(reducedMotion);
    }

    public void startVisuals() {
        filterTabs.start();
    }

    public void render(PlacementReadinessReport report) {
        this.currentReport = report;
        if (report == null || report.reviewEntries().isEmpty()) {
            this.visibleEntryCount = 0;
            statePane.showEmpty(
                    VectorIcons.IconId.REVIEW,
                    "No Solution Review Items",
                    "This attempt has no recorded question responses to inspect.",
                    null,
                    null
            );
            return;
        }
        statePane.showPopulated(buildPopulatedLayout());
        applyFilter(ReviewFilterMode.ALL);
    }

    public void applyFilter(ReviewFilterMode mode) {
        this.currentMode = mode != null ? mode : ReviewFilterMode.ALL;
        if (!this.currentMode.name().equals(filterTabs.getSelectedTabId())) {
            syncingFilterTab = true;
            try {
                filterTabs.selectTab(this.currentMode.name());
            } finally {
                syncingFilterTab = false;
            }
        }
        refreshEntries();
    }

    public int visibleEntryCount() {
        return visibleEntryCount;
    }

    public void dispose() {
        statePane.dispose();
        filterTabs.stop();
    }

    private Node buildPopulatedLayout() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(24));

        Label heading = new Label("Solution Review");
        heading.getStyleClass().add("display-title");
        summaryLabel.getStyleClass().add("ui-muted");

        TactileCopperButton backBtn =
                new TactileCopperButton("Back to Scorecard", VectorIcons.IconId.BACK, TactileCopperButton.Variant.SECONDARY_GLASS);
        backBtn.setOnAction(e -> {
            if (onBackToScorecard != null) {
                onBackToScorecard.run();
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topTitleRow = new HBox(12, new VBox(4, heading, summaryLabel), spacer, backBtn);
        topTitleRow.setAlignment(Pos.CENTER_LEFT);

        VBox headerBox = new VBox(12, topTitleRow, filterTabs);
        BorderPane.setMargin(headerBox, new Insets(0, 0, 14, 0));
        root.setTop(headerBox);

        ScrollPane scroll = new ScrollPane(entriesList);
        scroll.setFitToWidth(true);
        root.setCenter(scroll);
        return root;
    }

    private void refreshEntries() {
        entriesList.getChildren().clear();
        if (currentReport == null) {
            visibleEntryCount = 0;
            return;
        }

        List<ReviewEntry> filtered = reviewFilter.filter(
                currentReport.reviewEntries(),
                currentMode,
                currentReport.weakTopics()
        );
        this.visibleEntryCount = filtered.size();
        summaryLabel.setText(String.format("Showing %d of %d evaluated items (%s)",
                filtered.size(), currentReport.reviewEntries().size(), currentMode.label()));

        if (filtered.isEmpty()) {
            Label empty = new Label("No items match the '" + currentMode.label() + "' filter.");
            empty.getStyleClass().add("ui-muted");
            entriesList.getChildren().add(empty);
            return;
        }

        for (int i = 0; i < filtered.size(); i++) {
            entriesList.getChildren().add(buildReviewCard(i + 1, filtered.get(i)));
        }
    }

    private static Node buildReviewCard(int index, ReviewEntry entry) {
        VBox card = new VBox(10);
        card.getStyleClass().add("obsidian-card");

        Label idxBadge = new Label("#" + index);
        idxBadge.getStyleClass().add("badge-copper");
        Label topicBadge = new Label(entry.topicDomain().displayName());
        topicBadge.getStyleClass().add("badge-copper");
        Label formatBadge = new Label(entry.questionType().displayName());
        formatBadge.getStyleClass().add("badge-amber");

        Label scoreBadge = new Label(String.format("%.2f / %.2f pts", entry.earnedWeight(), entry.maxWeight()));
        scoreBadge.setFont(FontRegistry.mono(12.5, FontWeight.BOLD));
        scoreBadge.getStyleClass().add(entry.correct() ? "badge-emerald" : "badge-crimson");

        HBox topRow = new HBox(8, idxBadge, topicBadge, formatBadge);
        if (entry.flagged()) {
            Label flagPill = new Label("Flagged",
                    VectorIcons.icon(VectorIcons.IconId.FLAG, 12.0, ObsidianCopperTokens.AMBER_WARN));
            flagPill.setGraphicTextGap(5.0);
            flagPill.getStyleClass().add("badge-amber");
            topRow.getChildren().add(flagPill);
        }
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        topRow.getChildren().addAll(spacer, scoreBadge);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label promptLbl = new Label(entry.prompt());
        promptLbl.setFont(FontRegistry.display(15.5, FontWeight.SEMI_BOLD));
        promptLbl.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        promptLbl.setWrapText(true);

        VBox candidateBox = answerBox("Your Answer", entry.candidateAnswerDisplay(),
                entry.correct() ? ObsidianCopperTokens.EMERALD_SAFE : ObsidianCopperTokens.CRIMSON_ALERT);
        VBox optimalBox = answerBox("Optimal Answer", entry.optimalAnswerDisplay(), ObsidianCopperTokens.EMERALD_SAFE);
        HBox.setHgrow(candidateBox, Priority.ALWAYS);
        HBox.setHgrow(optimalBox, Priority.ALWAYS);
        HBox answersRow = new HBox(12, candidateBox, optimalBox);

        VBox rationaleBox = new VBox(4);
        rationaleBox.getStyleClass().add("obsidian-card-elevated");
        Label rationaleTitle = new Label("Diagnostic Rationale");
        rationaleTitle.setFont(FontRegistry.ui(12.0, FontWeight.BOLD));
        rationaleTitle.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_HIGHLIGHT));
        Label rationaleText = new Label(entry.explanation());
        rationaleText.getStyleClass().add("ui-muted");
        rationaleText.setWrapText(true);
        rationaleBox.getChildren().addAll(rationaleTitle, rationaleText);

        card.getChildren().addAll(topRow, promptLbl, answersRow, rationaleBox);
        return card;
    }

    private static VBox answerBox(String caption, String value, String accentHex) {
        VBox box = new VBox(4);
        box.getStyleClass().add("obsidian-card-elevated");
        Label cap = new Label(caption);
        cap.setFont(FontRegistry.ui(11.5, FontWeight.BOLD));
        cap.setTextFill(ObsidianCopperTokens.color(accentHex));
        Label val = new Label(value);
        val.setFont(FontRegistry.ui(13.0, FontWeight.NORMAL));
        val.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        val.setWrapText(true);
        box.getChildren().addAll(cap, val);
        return box;
    }
}
