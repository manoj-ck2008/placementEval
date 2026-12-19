package com.agrelius.placementeval.ui.portfolio;

import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.PortfolioValidationException;
import com.agrelius.placementeval.domain.ProjectType;
import com.agrelius.placementeval.scoring.PortfolioEvaluationSummary;
import com.agrelius.placementeval.service.CareerAndPortfolioService;
import com.agrelius.placementeval.ui.components.MetricGaugeCard;
import com.agrelius.placementeval.ui.components.TactileCopperButton;
import com.agrelius.placementeval.ui.components.ToastBanner;
import com.agrelius.placementeval.ui.shader.AmbientObsidianBackdrop;
import com.agrelius.placementeval.ui.shader.RefractiveGlassPane;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;
import javafx.util.StringConverter;

/**
 * Portfolio Proof-of-Work Hub enabling Candidate artifact CRUD, URL proof validation,
 * complexity scoring, and live Placement Readiness Index recalculation.
 */
public final class PortfolioHubView extends VBox {

    public interface PortfolioChangeListener {
        void onPortfolioChanged(PortfolioEvaluationSummary summary);
    }

    private final CareerAndPortfolioService careerService;
    private final MetricGaugeCard scoreGaugeCard;
    private final Label countsLabel = new Label("0 artifacts | 0 verified");
    private final FlowPane techStacksFlow = new FlowPane(8, 8);
    private final RefractiveGlassPane summaryGlassPane;
    private final ToastBanner toastBanner = new ToastBanner();
    private final VBox artifactsListBox = new VBox(12);

    private final ComboBox<ProjectType> projectTypeCombo = new ComboBox<>();
    private final TextField titleField = new TextField();
    private final TextField techStackField = new TextField();
    private final TextField repoUrlField = new TextField();
    private final TextField liveDemoUrlField = new TextField();
    private final TextArea summaryArea = new TextArea();
    private final TextArea proofEvidenceArea = new TextArea();
    private final Slider complexitySlider = new Slider(1, 10, 7);
    private final Label complexityReadout = new Label("7 / 10");
    private final Label inlineErrorLabel = new Label();
    private final Label formHeadingLabel = new Label("Add Proof-of-Work Artifact");
    private final TactileCopperButton saveButton =
            new TactileCopperButton("Save Artifact", VectorIcons.IconId.PLUS, TactileCopperButton.Variant.PRIMARY_COPPER);
    private final TactileCopperButton clearButton =
            new TactileCopperButton("Reset Form", VectorIcons.IconId.REFRESH, TactileCopperButton.Variant.GHOST);

    private UUID activeUserId;
    private PortfolioArtifact editingArtifact;
    private PortfolioEvaluationSummary currentSummary =
            new PortfolioEvaluationSummary(0.0, 0, 0, Collections.emptySet(), Collections.emptyList());
    private List<PortfolioArtifact> currentArtifacts = Collections.emptyList();
    private PortfolioChangeListener onPortfolioChanged;

    public PortfolioHubView(CareerAndPortfolioService careerService) {
        this(careerService, null);
    }

    public PortfolioHubView(CareerAndPortfolioService careerService, AmbientObsidianBackdrop backdrop) {
        super(16);
        this.careerService = Objects.requireNonNull(careerService, "careerService must not be null");
        setPadding(new Insets(20));

        Label title = new Label("Portfolio Proof-of-Work Hub");
        title.getStyleClass().add("display-title");
        title.setFont(FontRegistry.display(26.0, FontWeight.BOLD));

        this.scoreGaugeCard = new MetricGaugeCard("Portfolio Readiness Score", VectorIcons.IconId.PORTFOLIO);
        this.scoreGaugeCard.setPrefWidth(320);

        countsLabel.setFont(FontRegistry.mono(13.0, FontWeight.BOLD));
        countsLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

        Label stacksCaption = new Label("Verified & Active Tech Stack Footprint");
        stacksCaption.getStyleClass().add("ui-muted");

        VBox summaryMeta = new VBox(10, countsLabel, stacksCaption, techStacksFlow);
        summaryMeta.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(summaryMeta, Priority.ALWAYS);

        HBox summaryRow = new HBox(18, scoreGaugeCard, summaryMeta);
        summaryRow.setPadding(new Insets(14));
        summaryRow.setAlignment(Pos.CENTER_LEFT);

        this.summaryGlassPane = new RefractiveGlassPane(backdrop, ObsidianCopperTokens.RADIUS_CARD);
        this.summaryGlassPane.setContent(summaryRow);

        ScrollPane listScroll = new ScrollPane(artifactsListBox);
        listScroll.setFitToWidth(true);
        HBox.setHgrow(listScroll, Priority.ALWAYS);

        VBox formCard = buildFormCard();
        ScrollPane formScroll = new ScrollPane(formCard);
        formScroll.setFitToWidth(true);
        formScroll.setPrefWidth(410);
        formScroll.setMinWidth(330);

        HBox splitBody = new HBox(16, listScroll, formScroll);
        VBox.setVgrow(splitBody, Priority.ALWAYS);

        getChildren().addAll(title, summaryGlassPane, toastBanner, splitBody);
    }

    public void loadForUser(UUID userId) {
        this.activeUserId = Objects.requireNonNull(userId, "userId must not be null");
        refreshPortfolioState();
    }

    public void setOnPortfolioChanged(PortfolioChangeListener onPortfolioChanged) {
        this.onPortfolioChanged = onPortfolioChanged;
    }

    public PortfolioEvaluationSummary currentSummary() {
        return currentSummary;
    }

    public List<PortfolioArtifact> currentArtifacts() {
        return currentArtifacts;
    }

    public String inlineErrorText() {
        return inlineErrorLabel.isVisible() ? inlineErrorLabel.getText() : "";
    }

    public boolean submitFormValues(
            String title,
            ProjectType type,
            String techStack,
            String summary,
            String repoUrl,
            String liveDemoUrl,
            String proofEvidence,
            int complexity
    ) {
        titleField.setText(title == null ? "" : title);
        projectTypeCombo.setValue(type == null ? ProjectType.BACKEND_API : type);
        techStackField.setText(techStack == null ? "" : techStack);
        summaryArea.setText(summary == null ? "" : summary);
        repoUrlField.setText(repoUrl == null ? "" : repoUrl);
        liveDemoUrlField.setText(liveDemoUrl == null ? "" : liveDemoUrl);
        proofEvidenceArea.setText(proofEvidence == null ? "" : proofEvidence);
        complexitySlider.setValue(Math.max(1, Math.min(10, complexity)));
        return handleSaveAction();
    }

    public void editArtifact(PortfolioArtifact artifact) {
        Objects.requireNonNull(artifact, "artifact must not be null");
        this.editingArtifact = artifact;
        formHeadingLabel.setText("Edit Artifact: " + artifact.title());
        saveButton.setText("Update Artifact");
        projectTypeCombo.setValue(artifact.projectType());
        titleField.setText(artifact.title());
        techStackField.setText(artifact.techStack());
        repoUrlField.setText(artifact.repoUrl());
        liveDemoUrlField.setText(artifact.liveDemoUrl() == null ? "" : artifact.liveDemoUrl());
        summaryArea.setText(artifact.summary());
        proofEvidenceArea.setText(artifact.proofEvidence());
        complexitySlider.setValue(artifact.complexityScore());
        clearInlineError();
    }

    public void deleteArtifact(UUID projectId) {
        if (activeUserId == null || projectId == null) {
            return;
        }
        try {
            boolean deleted = careerService.deletePortfolioArtifact(activeUserId, projectId);
            if (deleted) {
                if (editingArtifact != null && editingArtifact.id().equals(projectId)) {
                    resetForm();
                }
                refreshPortfolioState();
                toastBanner.show(ToastBanner.Tone.INFO_COPPER, "Artifact Removed",
                        "Portfolio score and Placement Readiness Index recalculated.");
            }
        } catch (PortfolioValidationException ex) {
            showInlineError(ex.getMessage());
        } catch (RuntimeException ex) {
            showInlineError(ex.getMessage());
        }
    }

    public void startVisuals() {
        summaryGlassPane.start();
    }

    public void setReducedMotion(boolean reducedMotion) {
        summaryGlassPane.setReducedMotion(reducedMotion);
        scoreGaugeCard.setReducedMotion(reducedMotion);
        toastBanner.setReducedMotion(reducedMotion);
        saveButton.setReducedMotion(reducedMotion);
        clearButton.setReducedMotion(reducedMotion);
    }

    public void dispose() {
        summaryGlassPane.dispose();
        scoreGaugeCard.dispose();
        toastBanner.dispose();
        saveButton.dispose();
        clearButton.dispose();
    }

    private VBox buildFormCard() {
        VBox form = new VBox(10);
        form.getStyleClass().add("obsidian-card-elevated");
        form.setPadding(new Insets(18));

        formHeadingLabel.getStyleClass().add("section-heading");

        projectTypeCombo.getItems().setAll(ProjectType.values());
        projectTypeCombo.setValue(ProjectType.BACKEND_API);
        projectTypeCombo.setMaxWidth(Double.MAX_VALUE);
        projectTypeCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(ProjectType object) {
                return object == null ? "" : object.displayName();
            }

            @Override
            public ProjectType fromString(String string) {
                return ProjectType.BACKEND_API;
            }
        });

        titleField.setPromptText("Project title (e.g. Distributed Ledger Engine)");
        techStackField.setPromptText("Comma-separated stack (Java 21, PostgreSQL, Docker)");
        repoUrlField.setPromptText("https://github.com/username/repository");
        liveDemoUrlField.setPromptText("Optional https://demo.example.com");
        summaryArea.setPromptText("Concise engineering summary and architecture impact");
        summaryArea.setPrefRowCount(2);
        summaryArea.setWrapText(true);
        proofEvidenceArea.setPromptText("Benchmarks, test results, or production proof evidence");
        proofEvidenceArea.setPrefRowCount(2);
        proofEvidenceArea.setWrapText(true);

        complexitySlider.setMajorTickUnit(1);
        complexitySlider.setMinorTickCount(0);
        complexitySlider.setSnapToTicks(true);
        complexitySlider.valueProperty().addListener((obs, o, n) ->
                complexityReadout.setText(n.intValue() + " / 10"));
        complexityReadout.setFont(FontRegistry.mono(12.5, FontWeight.BOLD));
        complexityReadout.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_HIGHLIGHT));

        HBox sliderRow = new HBox(10, new Label("Complexity:"), complexitySlider, complexityReadout);
        sliderRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(complexitySlider, Priority.ALWAYS);

        inlineErrorLabel.setVisible(false);
        inlineErrorLabel.setManaged(false);
        inlineErrorLabel.setWrapText(true);
        inlineErrorLabel.getStyleClass().add("badge-crimson");

        saveButton.setMinWidth(Region.USE_PREF_SIZE);
        clearButton.setMinWidth(Region.USE_PREF_SIZE);
        saveButton.setOnAction(e -> handleSaveAction());
        clearButton.setOnAction(e -> resetForm());

        HBox actions = new HBox(10, saveButton, clearButton);

        form.getChildren().addAll(
                formHeadingLabel,
                labeledField("Project Type", projectTypeCombo),
                labeledField("Title", titleField),
                labeledField("Tech Stack", techStackField),
                labeledField("Repository URL", repoUrlField),
                labeledField("Live Demo URL (Optional)", liveDemoUrlField),
                labeledField("Summary", summaryArea),
                labeledField("Proof Evidence", proofEvidenceArea),
                sliderRow,
                inlineErrorLabel,
                actions
        );
        return form;
    }

    private boolean handleSaveAction() {
        if (activeUserId == null) {
            showInlineError("No active candidate loaded.");
            return false;
        }
        clearInlineError();
        try {
            int complexity = (int) Math.round(complexitySlider.getValue());
            if (editingArtifact == null) {
                careerService.addPortfolioArtifact(
                        activeUserId,
                        titleField.getText(),
                        projectTypeCombo.getValue(),
                        techStackField.getText(),
                        summaryArea.getText(),
                        repoUrlField.getText(),
                        liveDemoUrlField.getText(),
                        proofEvidenceArea.getText(),
                        complexity
                );
                toastBanner.show(ToastBanner.Tone.SUCCESS_EMERALD, "Artifact Added",
                        "Portfolio score and composite PRI updated.");
            } else {
                PortfolioArtifact updated = new PortfolioArtifact(
                        editingArtifact.id(),
                        activeUserId,
                        titleField.getText(),
                        projectTypeCombo.getValue(),
                        techStackField.getText(),
                        summaryArea.getText(),
                        repoUrlField.getText(),
                        liveDemoUrlField.getText(),
                        proofEvidenceArea.getText(),
                        complexity,
                        editingArtifact.verifiedByEvaluator(),
                        editingArtifact.computedScore(),
                        editingArtifact.createdAt()
                );
                careerService.updatePortfolioArtifact(updated);
                toastBanner.show(ToastBanner.Tone.SUCCESS_EMERALD, "Artifact Updated",
                        "Portfolio score and composite PRI recalculated.");
            }
            resetForm();
            refreshPortfolioState();
            return true;
        } catch (PortfolioValidationException ex) {
            showInlineError(ex.getMessage());
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Validation Failed", ex.getMessage());
            return false;
        } catch (RuntimeException ex) {
            showInlineError(ex.getMessage());
            return false;
        }
    }

    private void refreshPortfolioState() {
        this.currentArtifacts = careerService.listPortfolioArtifacts(activeUserId);
        try {
            this.currentSummary = careerService.evaluateCandidatePortfolio(activeUserId);
        } catch (PortfolioValidationException ex) {
            this.currentSummary = new PortfolioEvaluationSummary(
                    0.0,
                    currentArtifacts.size(),
                    0,
                    Collections.emptySet(),
                    Collections.emptyList()
            );
            showInlineError(ex.getMessage());
        }

        double score = currentSummary.portfolioScorePct();
        MetricGaugeCard.Tone tone = score >= 75.0 ? MetricGaugeCard.Tone.EMERALD
                : (score >= 50.0 ? MetricGaugeCard.Tone.COPPER : MetricGaugeCard.Tone.AMBER);
        scoreGaugeCard.setMetric(score, 100.0, "%", "Weighted Proof-of-Work Index", tone);
        countsLabel.setText(String.format(
                Locale.ROOT,
                "%d Portfolio Artifacts  |  %d Evaluator Verified",
                currentSummary.totalProjects(),
                currentSummary.verifiedProjects()
        ));

        techStacksFlow.getChildren().clear();
        for (String stack : currentSummary.uniqueTechStacks()) {
            Label chip = new Label(stack);
            chip.getStyleClass().add("badge-copper");
            techStacksFlow.getChildren().add(chip);
        }

        renderArtifactsList();
        if (onPortfolioChanged != null) {
            onPortfolioChanged.onPortfolioChanged(currentSummary);
        }
    }

    private void renderArtifactsList() {
        artifactsListBox.getChildren().clear();
        if (currentArtifacts.isEmpty()) {
            VBox empty = new VBox(8);
            empty.getStyleClass().add("obsidian-card");
            Label emptyHeading = new Label("No Portfolio Artifacts Submitted Yet");
            emptyHeading.getStyleClass().add("card-title");
            Label emptyHint = new Label("Submit a GitHub repository and proof metrics on the right to boost your PRI.");
            emptyHint.getStyleClass().add("ui-muted");
            empty.getChildren().addAll(emptyHeading, emptyHint);
            artifactsListBox.getChildren().add(empty);
            return;
        }

        for (PortfolioArtifact artifact : currentArtifacts) {
            artifactsListBox.getChildren().add(buildArtifactCard(artifact));
        }
    }

    private VBox buildArtifactCard(PortfolioArtifact artifact) {
        VBox card = new VBox(8);
        card.getStyleClass().add("obsidian-card");

        HBox topRow = new HBox(8);
        topRow.setAlignment(Pos.CENTER_LEFT);
        Label titleLbl = new Label(artifact.title());
        titleLbl.setFont(FontRegistry.ui(15.0, FontWeight.BOLD));
        titleLbl.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        titleLbl.setMinWidth(0);
        titleLbl.setWrapText(true);
        HBox.setHgrow(titleLbl, Priority.ALWAYS);

        Label typeBadge = new Label(artifact.projectType().displayName());
        typeBadge.getStyleClass().add("badge-copper");
        typeBadge.setMinWidth(Region.USE_PREF_SIZE);

        Label verifyBadge = new Label(artifact.verifiedByEvaluator() ? "VERIFIED" : "PENDING REVIEW");
        verifyBadge.setGraphic(VectorIcons.icon(
                artifact.verifiedByEvaluator() ? VectorIcons.IconId.VERIFIED : VectorIcons.IconId.TIMER,
                13.0,
                artifact.verifiedByEvaluator() ? ObsidianCopperTokens.EMERALD_SAFE : ObsidianCopperTokens.AMBER_WARN));
        verifyBadge.getStyleClass().add(artifact.verifiedByEvaluator() ? "badge-emerald" : "badge-amber");
        verifyBadge.setMinWidth(Region.USE_PREF_SIZE);

        topRow.getChildren().addAll(titleLbl, typeBadge, verifyBadge);

        Label summaryLbl = new Label(artifact.summary());
        summaryLbl.setWrapText(true);
        summaryLbl.getStyleClass().add("ui-label");

        Label proofLbl = new Label("Proof: " + artifact.proofEvidence() + "  |  Repo: " + artifact.repoUrl());
        proofLbl.setWrapText(true);
        proofLbl.getStyleClass().add("ui-muted");

        HBox footer = new HBox(10);
        footer.setAlignment(Pos.CENTER_LEFT);
        Label metaLbl = new Label(String.format(
                Locale.ROOT,
                "Complexity %d/10  |  Score %.1f%%  |  Stack: %s",
                artifact.complexityScore(), artifact.computedScore(), artifact.techStack()
        ));
        metaLbl.setFont(FontRegistry.mono(12.0, FontWeight.NORMAL));
        metaLbl.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_HIGHLIGHT));
        metaLbl.setMinWidth(0);
        metaLbl.setWrapText(true);
        HBox.setHgrow(metaLbl, Priority.ALWAYS);

        TactileCopperButton editBtn = new TactileCopperButton("Edit", VectorIcons.IconId.EDIT, TactileCopperButton.Variant.SECONDARY_GLASS);
        editBtn.setMinWidth(Region.USE_PREF_SIZE);
        editBtn.setOnAction(e -> editArtifact(artifact));

        TactileCopperButton delBtn = new TactileCopperButton("Delete", VectorIcons.IconId.TRASH, TactileCopperButton.Variant.DANGER);
        delBtn.setMinWidth(Region.USE_PREF_SIZE);
        delBtn.setOnAction(e -> deleteArtifact(artifact.id()));

        footer.getChildren().addAll(metaLbl, editBtn, delBtn);
        card.getChildren().addAll(topRow, summaryLbl, proofLbl, footer);
        return card;
    }

    private void resetForm() {
        editingArtifact = null;
        formHeadingLabel.setText("Add Proof-of-Work Artifact");
        saveButton.setText("Save Artifact");
        projectTypeCombo.setValue(ProjectType.BACKEND_API);
        titleField.clear();
        techStackField.clear();
        repoUrlField.clear();
        liveDemoUrlField.clear();
        summaryArea.clear();
        proofEvidenceArea.clear();
        complexitySlider.setValue(7);
        clearInlineError();
    }

    private void showInlineError(String message) {
        inlineErrorLabel.setText(message == null ? "Validation error" : message);
        inlineErrorLabel.setVisible(true);
        inlineErrorLabel.setManaged(true);
    }

    private void clearInlineError() {
        inlineErrorLabel.setText("");
        inlineErrorLabel.setVisible(false);
        inlineErrorLabel.setManaged(false);
    }

    private static VBox labeledField(String label, javafx.scene.Node field) {
        Label lbl = new Label(label);
        lbl.getStyleClass().add("ui-muted");
        return new VBox(4, lbl, field);
    }
}
