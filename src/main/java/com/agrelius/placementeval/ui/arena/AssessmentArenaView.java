package com.agrelius.placementeval.ui.arena;

import com.agrelius.placementeval.concurrency.AutosaveSnapshot;
import com.agrelius.placementeval.concurrency.AutosaveSyncThread;
import com.agrelius.placementeval.concurrency.CountdownTimerThread;
import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.domain.FillInBlankQuestion;
import com.agrelius.placementeval.domain.InvalidRubricWeightException;
import com.agrelius.placementeval.domain.LikertAgreementQuestion;
import com.agrelius.placementeval.domain.PortfolioValidationException;
import com.agrelius.placementeval.domain.QuestionOption;
import com.agrelius.placementeval.domain.TrueFalseQuestion;
import com.agrelius.placementeval.io.OfflineSnapshotStore;
import com.agrelius.placementeval.service.AssessmentExecutionService;
import com.agrelius.placementeval.ui.components.FiveStatePane;
import com.agrelius.placementeval.ui.components.TactileCopperButton;
import com.agrelius.placementeval.ui.components.ToastBanner;
import com.agrelius.placementeval.ui.shader.AmbientObsidianBackdrop;
import com.agrelius.placementeval.ui.shader.RefractiveGlassPane;
import com.agrelius.placementeval.ui.theme.ConcentricRadius;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

/**
 * Timed 7-format Assessment Arena with question palette, QuestionNavigationStack Back button,
 * Flag toggle, AutosaveSyncThread background persistence, and synchronized auto-submit.
 */
public class AssessmentArenaView extends StackPane {

    public interface UserIdProvider {
        UUID getActiveUserId();
    }

    public interface SubmissionListener {
        void onAttemptSubmitted(AssessmentExecutionService.SubmittedAttemptOutcome outcome);
    }

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final AssessmentExecutionService executionService;
    private final UserIdProvider activeUserIdSupplier;
    private final OfflineSnapshotStore snapshotStore;
    private final Path autosaveSnapshotPath;
    private final AmbientObsidianBackdrop backdrop;

    private final FiveStatePane statePane = new FiveStatePane();
    private final ToastBanner toastBanner = new ToastBanner();
    private final DynamicCountdownHeader countdownHeader;

    private SubmissionListener onAttemptSubmitted;

    private ArenaSessionModel sessionModel;
    private UUID activeAttemptId;
    private int totalDurationSeconds;
    private volatile boolean submitting;

    private CountdownTimerThread timerThread;
    private AutosaveSyncThread autosaveThread;

    private FlowPane paletteGrid;
    private VBox questionHost;
    private RefractiveGlassPane questionGlass;
    private boolean reducedMotion = false;
    private TactileCopperButton backButton;
    private TactileCopperButton flagButton;
    private TactileCopperButton prevButton;
    private TactileCopperButton nextButton;

    public AssessmentArenaView(
            AssessmentExecutionService executionService,
            UserIdProvider activeUserIdSupplier
    ) {
        this(executionService, activeUserIdSupplier, null,
                new OfflineSnapshotStore(), Path.of("exports", "active_attempt_snapshot.bin"));
    }

    public AssessmentArenaView(
            AssessmentExecutionService executionService,
            UserIdProvider activeUserIdSupplier,
            AmbientObsidianBackdrop backdrop,
            OfflineSnapshotStore snapshotStore,
            Path autosaveSnapshotPath
    ) {
        this.executionService = Objects.requireNonNull(executionService, "executionService must not be null");
        this.activeUserIdSupplier = Objects.requireNonNull(activeUserIdSupplier, "activeUserIdSupplier must not be null");
        this.backdrop = backdrop;
        this.snapshotStore = snapshotStore != null ? snapshotStore : new OfflineSnapshotStore();
        this.autosaveSnapshotPath = autosaveSnapshotPath != null
                ? autosaveSnapshotPath
                : Path.of("exports", "active_attempt_snapshot.bin");
        this.countdownHeader = new DynamicCountdownHeader(backdrop);

        StackPane.setAlignment(toastBanner, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(toastBanner, new Insets(0, 24, 24, 0));
        getChildren().addAll(statePane, toastBanner);

        loadBlueprintSelector();
    }

    public void setOnAttemptSubmitted(SubmissionListener callback) {
        this.onAttemptSubmitted = callback;
    }

    public final void loadBlueprintSelector() {
        stopBackgroundThreads();
        statePane.showLoading("Loading Published Assessment Blueprints", 3);
        try {
            List<AssessmentBlueprint> blueprints = executionService.listPublishedBlueprints();
            if (blueprints.isEmpty()) {
                statePane.showEmpty(
                        VectorIcons.IconId.QUIZ,
                        "No Published Blueprints",
                        "An Evaluator must publish at least one Assessment Blueprint before starting.",
                        "Refresh Blueprints",
                        reloadBlueprintAction()
                );
                return;
            }
            statePane.showPopulated(buildBlueprintPickerView(blueprints));
        } catch (RuntimeException ex) {
            statePane.showError("Unable to Load Blueprints", ex.getMessage(), reloadBlueprintAction());
        }
    }

    public void startBlueprint(UUID blueprintId) {
        startBlueprint(blueprintId, null, 1000L);
    }

    public void startBlueprint(UUID blueprintId, Integer durationOverrideSeconds, long tickIntervalMillis) {
        stopBackgroundThreads();
        submitting = false;
        try {
            AssessmentBlueprint blueprint = executionService.findBlueprint(blueprintId);
            if (blueprint == null) {
                throw new IllegalArgumentException("Blueprint not found: " + blueprintId);
            }
            List<AssessmentQuestion> questions = executionService.loadOrderedQuestions(blueprintId);
            if (questions.isEmpty()) {
                statePane.showEmpty(
                        VectorIcons.IconId.QUIZ,
                        "Empty Blueprint",
                        "This Assessment Blueprint has no assigned questions.",
                        "Back to Blueprints",
                        reloadBlueprintAction()
                );
                return;
            }

            this.sessionModel = new ArenaSessionModel(blueprint, questions);
            this.activeAttemptId = UUID.randomUUID();
            this.totalDurationSeconds = durationOverrideSeconds != null
                    ? Math.max(5, durationOverrideSeconds)
                    : blueprint.durationSeconds();

            countdownHeader.configureSession(blueprint.title(), totalDurationSeconds, questions.size());
            countdownHeader.setOnFastDemoRequested(() -> switchToFastDemoCountdown());

            BorderPane arenaLayout = buildArenaWorkspace();
            statePane.showPopulated(arenaLayout);
            renderCurrentQuestion();
            refreshPalette();

            startWorkers(totalDurationSeconds, tickIntervalMillis);
        } catch (RuntimeException ex) {
            statePane.showError("Unable to Start Assessment", ex.getMessage(), reloadBlueprintAction());
        }
    }

    private Runnable reloadBlueprintAction() {
        return new Runnable() {
            @Override
            public void run() {
                loadBlueprintSelector();
            }
        };
    }

    public void startVisuals() {
        countdownHeader.start();
        if (questionGlass != null && !reducedMotion) {
            questionGlass.start();
        }
    }

    public void setReducedMotion(boolean reducedMotion) {
        this.reducedMotion = reducedMotion;
        statePane.setReducedMotion(reducedMotion);
        toastBanner.setReducedMotion(reducedMotion);
        countdownHeader.setReducedMotion(reducedMotion);
        if (questionGlass != null) {
            questionGlass.setReducedMotion(reducedMotion);
        }
    }

    public boolean hasActiveAttempt() {
        return sessionModel != null && !submitting;
    }

    public void cancelActiveSessionIfAny() {
        stopBackgroundThreads();
        countdownHeader.stop();
        if (questionGlass != null) {
            questionGlass.dispose();
        }
        sessionModel = null;
    }

    public void dispose() {
        stopBackgroundThreads();
        countdownHeader.dispose();
        if (questionGlass != null) {
            questionGlass.dispose();
            questionGlass = null;
        }
        statePane.dispose();
        toastBanner.dispose();
    }

    private Node buildBlueprintPickerView(List<AssessmentBlueprint> blueprints) {
        VBox root = new VBox(18);
        root.setPadding(new Insets(24));

        Label heading = new Label("Timed Assessment Arena");
        heading.getStyleClass().add("display-title");
        Label subtitle = new Label(
                "Select a published Assessment Blueprint to begin a weighted 7-format evaluation session.");
        subtitle.getStyleClass().add("ui-muted");

        VBox listBox = new VBox(14);
        boolean hasOopSyllabus = false;
        for (AssessmentBlueprint bp : blueprints) {
            if (bp.title() != null && bp.title().contains("26CS3PCOOP")) {
                hasOopSyllabus = true;
            }
            listBox.getChildren().add(buildBlueprintCard(bp));
        }
        if (hasOopSyllabus) {
            HBox syllabusBar = new HBox(12);
            syllabusBar.getStyleClass().add("obsidian-elevated");
            syllabusBar.setPadding(new Insets(12, 16, 12, 16));
            syllabusBar.setAlignment(Pos.CENTER_LEFT);

            Label tag = new Label("26CS3PCOOP");
            tag.getStyleClass().add("badge-copper");
            tag.setMinWidth(Region.USE_PREF_SIZE);

            Label units = new Label("U1 Basics & Classes  |  U2 Inheritance & Interfaces  |  U3 Exceptions & Strings  |  U4 Threads, I/O & Enums  |  U5 Generics & Collections");
            units.setFont(FontRegistry.mono(11.5, FontWeight.NORMAL));
            units.setTextFill(ObsidianCopperTokens.color("#B6AEA2"));
            units.setWrapText(true);
            HBox.setHgrow(units, Priority.ALWAYS);

            syllabusBar.getChildren().addAll(tag, units);
            listBox.getChildren().add(syllabusBar);
        }

        ScrollPane scroll = new ScrollPane(listBox);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        root.getChildren().addAll(heading, subtitle, scroll);
        return root;
    }

    private Node buildBlueprintCard(AssessmentBlueprint bp) {
        boolean isOopFeatured = bp.title() != null && bp.title().contains("26CS3PCOOP");
        VBox card = new VBox(10);
        card.getStyleClass().add(isOopFeatured ? "obsidian-card-elevated" : "obsidian-card");

        Label title = new Label(bp.title());
        title.setFont(FontRegistry.display(18.0, FontWeight.BOLD));
        title.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

        Label desc = new Label(bp.description());
        desc.getStyleClass().add("ui-muted");
        desc.setWrapText(true);

        HBox metaRow = new HBox(10);
        metaRow.setAlignment(Pos.CENTER_LEFT);
        metaRow.getChildren().addAll(
                badge((bp.durationSeconds() / 60) + " min", "badge-copper"),
                badge(bp.questionIds().size() + " Questions", "badge-emerald"),
                badge(String.format("%.0f%% Test / %.0f%% Portfolio", bp.testWeightPct(), bp.portfolioWeightPct()), "badge-copper"),
                badge(String.format("Passing PRI %.0f", bp.passingPri()), "badge-amber")
        );

        TactileCopperButton startBtn = new TactileCopperButton("Begin Assessment", VectorIcons.IconId.QUIZ);
        startBtn.setOnAction(e -> startBlueprint(bp.id()));

        HBox footer = new HBox(metaRow, new Region(), startBtn);
        HBox.setHgrow(footer.getChildren().get(1), Priority.ALWAYS);
        footer.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(title, desc, footer);
        return card;
    }

    private BorderPane buildArenaWorkspace() {
        BorderPane workspace = new BorderPane();
        workspace.setPadding(new Insets(16));

        BorderPane.setMargin(countdownHeader, new Insets(0, 0, 14, 0));
        workspace.setTop(countdownHeader);

        // Left Question Palette Sidebar
        VBox sidebar = new VBox(12);
        sidebar.setPrefWidth(240);
        sidebar.setMinWidth(220);
        sidebar.getStyleClass().add("obsidian-card");

        Label paletteTitle = new Label("Question Palette");
        paletteTitle.getStyleClass().add("card-title");

        paletteGrid = new FlowPane(8, 8);
        paletteGrid.setPrefWrapLength(200);

        VBox legend = new VBox(6,
                legendRow("Current", ObsidianCopperTokens.COPPER_PRIMARY),
                legendRow("Answered", ObsidianCopperTokens.EMERALD_SAFE),
                legendRow("Flagged", ObsidianCopperTokens.AMBER_WARN),
                legendRow("Unanswered", ObsidianCopperTokens.TEXT_STONE)
        );
        legend.setPadding(new Insets(10, 0, 0, 0));

        TactileCopperButton exitBtn = new TactileCopperButton(
                "Abort Session", VectorIcons.IconId.CLOSE, TactileCopperButton.Variant.GHOST);
        exitBtn.setMaxWidth(Double.MAX_VALUE);
        exitBtn.setOnAction(e -> loadBlueprintSelector());

        Region sideSpacer = new Region();
        VBox.setVgrow(sideSpacer, Priority.ALWAYS);

        sidebar.getChildren().addAll(paletteTitle, paletteGrid, legend, sideSpacer, exitBtn);
        BorderPane.setMargin(sidebar, new Insets(0, 14, 0, 0));
        workspace.setLeft(sidebar);

        // Center Question Card inside RefractiveGlassPane
        questionHost = new VBox(16);
        questionHost.setPadding(new Insets(22));

        ScrollPane questionScroll = new ScrollPane(questionHost);
        questionScroll.setFitToWidth(true);

        if (questionGlass != null) {
            questionGlass.dispose();
        }
        questionGlass = new RefractiveGlassPane(backdrop, ObsidianCopperTokens.RADIUS_CARD);
        questionGlass.setReducedMotion(reducedMotion);
        questionGlass.setContent(questionScroll);
        workspace.setCenter(questionGlass);
        startVisuals();

        // Bottom Navigation & Submit Bar
        backButton = new TactileCopperButton("Back (Stack)", VectorIcons.IconId.BACK, TactileCopperButton.Variant.GHOST);
        backButton.setMinWidth(Region.USE_PREF_SIZE);
        backButton.setOnAction(e -> handleBackStack());

        flagButton = new TactileCopperButton("Flag", VectorIcons.IconId.FLAG, TactileCopperButton.Variant.SECONDARY_GLASS);
        flagButton.setMinWidth(Region.USE_PREF_SIZE);
        flagButton.setOnAction(e -> handleToggleFlag());

        prevButton = new TactileCopperButton("Previous", VectorIcons.IconId.BACK, TactileCopperButton.Variant.SECONDARY_GLASS);
        prevButton.setMinWidth(Region.USE_PREF_SIZE);
        prevButton.setOnAction(e -> navigateTo(sessionModel.currentIndex() - 1));

        nextButton = new TactileCopperButton("Next", VectorIcons.IconId.FORWARD, TactileCopperButton.Variant.SECONDARY_GLASS);
        nextButton.setMinWidth(Region.USE_PREF_SIZE);
        nextButton.setOnAction(e -> navigateTo(sessionModel.currentIndex() + 1));

        TactileCopperButton submitButton = new TactileCopperButton("Submit Assessment", VectorIcons.IconId.CHECK);
        submitButton.setMinWidth(Region.USE_PREF_SIZE);
        submitButton.setOnAction(e -> submitActiveAttempt(false));

        Region footerSpacer = new Region();
        HBox.setHgrow(footerSpacer, Priority.ALWAYS);

        HBox footer = new HBox(10, backButton, flagButton, prevButton, nextButton, footerSpacer, submitButton);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setPadding(new Insets(14, 0, 0, 0));
        workspace.setBottom(footer);

        return workspace;
    }

    private void renderCurrentQuestion() {
        if (sessionModel == null || questionHost == null) {
            return;
        }
        AssessmentQuestion q = sessionModel.currentQuestion();
        int idx = sessionModel.currentIndex();
        int total = sessionModel.questions().size();

        questionHost.getChildren().clear();

        HBox badges = new HBox(8,
                badge("Q" + (idx + 1) + " of " + total, "badge-copper"),
                badge(q.topicDomain().displayName(), "badge-copper"),
                badge(q.questionType().displayName(), "badge-emerald"),
                badge(q.difficultyTier().displayName() + " (" + String.format("%.2fx", q.difficultyTier().multiplier()) + ")", "badge-amber")
        );
        badges.setAlignment(Pos.CENTER_LEFT);

        Label techLabel = new Label("Stack: " + q.techStack()
                + "  |  Max Weight: " + String.format("%.2f pts", q.maxWeightedScore())
                + (q.negativePenalty() > 0.0 ? String.format("  |  Wrong Penalty: -%.2f pts", q.weightedPenalty()) : ""));
        techLabel.getStyleClass().add("ui-muted");

        Label promptLabel = new Label(q.prompt());
        promptLabel.setFont(FontRegistry.display(17.5, FontWeight.SEMI_BOLD));
        promptLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        promptLabel.setWrapText(true);

        questionHost.getChildren().addAll(badges, techLabel, promptLabel, buildAnswerControl(q));

        backButton.setDisable(sessionModel.navigationStack().isEmpty());
        prevButton.setDisable(idx <= 0);
        nextButton.setDisable(idx >= total - 1);
        flagButton.setText(sessionModel.isFlagged(q.id()) ? "Unflag" : "Flag");
    }

    private Node buildAnswerControl(AssessmentQuestion q) {
        if (q instanceof FillInBlankQuestion) {
            TextField input = new TextField(sessionModel.textAnswer(q.id()));
            input.setPromptText("Type your concise technical answer...");
            input.setFont(FontRegistry.mono(14.0, FontWeight.NORMAL));
            input.textProperty().addListener((obs, oldV, newV) -> {
                sessionModel.recordTextAnswer(q.id(), newV);
                onAnswerUpdated();
            });
            return new VBox(8, new Label("Your Answer:"), input);
        }

        if (q instanceof LikertAgreementQuestion) {
            HBox likertBar = new HBox(10);
            likertBar.setAlignment(Pos.CENTER_LEFT);
            for (QuestionOption opt : q.options()) {
                Node card = buildOptionCard(q, opt, true);
                if (card instanceof VBox) {
                    VBox vCard = (VBox) card;
                    vCard.setPrefWidth(0);
                    vCard.setMaxWidth(Double.MAX_VALUE);
                }
                HBox.setHgrow(card, Priority.ALWAYS);
                likertBar.getChildren().add(card);
            }
            return likertBar;
        }

        if (q instanceof TrueFalseQuestion) {
            HBox tfRow = new HBox(14);
            tfRow.setAlignment(Pos.CENTER_LEFT);
            for (QuestionOption opt : q.options()) {
                Node card = buildOptionCard(q, opt, false);
                if (card instanceof VBox) {
                    VBox vCard = (VBox) card;
                    vCard.setPrefWidth(0);
                    vCard.setMaxWidth(Double.MAX_VALUE);
                }
                HBox.setHgrow(card, Priority.ALWAYS);
                tfRow.getChildren().add(card);
            }
            return tfRow;
        }

        VBox optionsList = new VBox(10);
        for (QuestionOption opt : q.options()) {
            optionsList.getChildren().add(buildOptionCard(q, opt, false));
        }
        return optionsList;
    }

    private Node buildOptionCard(AssessmentQuestion question, QuestionOption option, boolean compact) {
        UUID selectedId = sessionModel.selectedOptionId(question.id());
        boolean isSelected = option.id().equals(selectedId);

        double radius = ConcentricRadius.inner(ObsidianCopperTokens.RADIUS_CARD, 4.0);
        String radiusCss = String.format("%.1fpx", radius);

        VBox card = new VBox(4);
        card.setPadding(compact ? new Insets(10, 14, 10, 14) : new Insets(12, 16, 12, 16));
        card.setStyle(optionCardStyle(isSelected, radiusCss));

        Label labelBadge = new Label(option.optionLabel());
        labelBadge.setFont(FontRegistry.mono(12.5, FontWeight.BOLD));
        labelBadge.setTextFill(ObsidianCopperTokens.color(
                isSelected ? ObsidianCopperTokens.BG_VOID : ObsidianCopperTokens.COPPER_HIGHLIGHT));
        labelBadge.setPadding(new Insets(2, 8, 2, 8));
        labelBadge.setStyle("-fx-background-color: "
                + (isSelected ? ObsidianCopperTokens.COPPER_PRIMARY : ObsidianCopperTokens.SURFACE_ELEVATED)
                + "; -fx-background-radius: 6px;");

        Label textLbl = new Label(option.optionText());
        textLbl.setFont(FontRegistry.ui(13.0, isSelected ? FontWeight.BOLD : FontWeight.NORMAL));
        textLbl.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        textLbl.setWrapText(true);

        if (compact) {
            card.setAlignment(Pos.CENTER);
            textLbl.setAlignment(Pos.CENTER);
            textLbl.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
            card.getChildren().addAll(labelBadge, textLbl);
        } else {
            HBox row = new HBox(12, labelBadge, textLbl);
            row.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(textLbl, Priority.ALWAYS);
            card.getChildren().add(row);
        }

        card.setOnMouseEntered(e -> {
            if (!isSelected) {
                card.setStyle(optionCardHoverStyle(radiusCss));
            }
        });
        card.setOnMouseExited(e -> {
            if (!isSelected) {
                card.setStyle(optionCardStyle(false, radiusCss));
            }
        });
        card.setOnMouseClicked(e -> {
            sessionModel.recordOptionSelection(question.id(), option.id());
            onAnswerUpdated();
            renderCurrentQuestion();
        });
        return card;
    }

    private void onAnswerUpdated() {
        countdownHeader.updateAnsweredCount(sessionModel.answeredCount(), sessionModel.questions().size());
        refreshPalette();
        queueAutosave();
    }

    private void navigateTo(int targetIndex) {
        if (sessionModel == null) {
            return;
        }
        sessionModel.selectQuestion(targetIndex);
        renderCurrentQuestion();
        refreshPalette();
    }

    private void handleBackStack() {
        if (sessionModel != null && sessionModel.goBack() >= 0) {
            renderCurrentQuestion();
            refreshPalette();
        }
    }

    private void handleToggleFlag() {
        if (sessionModel == null) {
            return;
        }
        sessionModel.toggleFlag(sessionModel.currentQuestion().id());
        renderCurrentQuestion();
        refreshPalette();
        queueAutosave();
    }

    private void refreshPalette() {
        if (paletteGrid == null || sessionModel == null) {
            return;
        }
        paletteGrid.getChildren().clear();
        List<AssessmentQuestion> questions = sessionModel.questions();
        for (int i = 0; i < questions.size(); i++) {
            final int targetIdx = i;
            AssessmentQuestion q = questions.get(i);
            boolean isCurrent = i == sessionModel.currentIndex();
            boolean isFlagged = sessionModel.isFlagged(q.id());
            boolean isAnswered = sessionModel.isAnswered(q.id());

            Button pill = new Button(String.valueOf(i + 1));
            pill.setMinSize(36, 32);
            pill.setPrefSize(36, 32);
            pill.setFont(FontRegistry.mono(12.0, FontWeight.BOLD));

            String borderHex = isCurrent ? ObsidianCopperTokens.COPPER_PRIMARY
                    : (isFlagged ? ObsidianCopperTokens.AMBER_WARN
                    : (isAnswered ? ObsidianCopperTokens.EMERALD_SAFE : "rgba(168,160,149,0.28)"));
            String bgHex = isCurrent ? "rgba(217, 138, 78, 0.25)"
                    : (isAnswered ? "rgba(61, 214, 140, 0.14)" : ObsidianCopperTokens.BG_ELEVATED);
            pill.setStyle("-fx-background-color: " + bgHex + "; -fx-border-color: " + borderHex
                    + "; -fx-border-width: 1.5px; -fx-background-radius: 8px; -fx-border-radius: 8px; -fx-padding: 0;");
            pill.setOnAction(e -> navigateTo(targetIdx));
            paletteGrid.getChildren().add(pill);
        }
    }

    private void startWorkers(int seconds, long tickIntervalMillis) {
        autosaveThread = new AutosaveSyncThread(
                "arena-autosave",
                snapshot -> {
                    try {
                        snapshotStore.writeSnapshot(autosaveSnapshotPath, snapshot);
                        countdownHeader.updateAutosaveStatus("Synced " + TIME_FMT.format(LocalTime.now()));
                    } catch (IOException ex) {
                        countdownHeader.updateAutosaveStatus("Snapshot Pending");
                    }
                },
                err -> countdownHeader.updateAutosaveStatus("Autosave Error")
        );
        autosaveThread.start();

        timerThread = new CountdownTimerThread(
                "arena-countdown",
                seconds,
                tickIntervalMillis,
                (remaining, elapsed, urgency) -> countdownHeader.updateTimer(
                        remaining, totalDurationSeconds, urgency,
                        sessionModel.answeredCount(), sessionModel.questions().size()),
                expiredException -> handleTimerExpired()
        );
        timerThread.start();
    }

    private void switchToFastDemoCountdown() {
        if (sessionModel == null) {
            return;
        }
        try {
            if (timerThread != null) {
                timerThread.stopAndJoin();
            }
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
        totalDurationSeconds = 65;
        countdownHeader.configureSession(sessionModel.blueprint().title(), totalDurationSeconds, sessionModel.questions().size());
        timerThread = new CountdownTimerThread(
                "arena-fast-demo-countdown",
                65,
                120L,
                (remaining, elapsed, urgency) -> countdownHeader.updateTimer(
                        remaining, totalDurationSeconds, urgency,
                        sessionModel.answeredCount(), sessionModel.questions().size()),
                expiredException -> handleTimerExpired()
        );
        timerThread.start();
        toastBanner.show(ToastBanner.Tone.WARNING_AMBER, "Fast-Demo Timer Active",
                "Accelerated countdown from 01:05 to demonstrate Amber -> Crimson -> Auto-Submit.");
    }

    private void handleTimerExpired() {
        Runnable autoSubmit = () -> submitActiveAttempt(true);
        if (Platform.isFxApplicationThread()) {
            autoSubmit.run();
        } else {
            Platform.runLater(autoSubmit);
        }
    }

    private void queueAutosave() {
        if (autosaveThread != null && autosaveThread.isAlive() && sessionModel != null && activeAttemptId != null) {
            int elapsed = timerThread != null ? timerThread.elapsedSeconds() : 0;
            autosaveThread.enqueue(sessionModel.buildSnapshot(activeAttemptId, activeUserIdSupplier.getActiveUserId(), elapsed));
        }
    }

    private void submitActiveAttempt(boolean autoSubmitted) {
        if (submitting || sessionModel == null) {
            return;
        }
        submitting = true;
        int elapsed = timerThread != null ? timerThread.elapsedSeconds() : 0;
        List<AttemptResponse> responses = sessionModel.buildSubmissionResponses(activeAttemptId);
        stopBackgroundThreads();

        try {
            AssessmentExecutionService.SubmittedAttemptOutcome outcome = executionService.submitAttempt(
                    activeUserIdSupplier.getActiveUserId(),
                    sessionModel.blueprint().id(),
                    sessionModel.startedAt(),
                    Instant.now(),
                    elapsed,
                    autoSubmitted,
                    responses
            );
            toastBanner.show(
                    autoSubmitted ? ToastBanner.Tone.WARNING_AMBER : ToastBanner.Tone.SUCCESS_EMERALD,
                    autoSubmitted ? "Time Expired - Auto-Submitted" : "Assessment Submitted",
                    String.format("Composite PRI: %.1f (%s)",
                            outcome.report().compositePri(),
                            outcome.report().readinessBand().displayName())
            );
            if (onAttemptSubmitted != null) {
                onAttemptSubmitted.onAttemptSubmitted(outcome);
            }
        } catch (InvalidRubricWeightException ex) {
            submitting = false;
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Submission Failed", ex.getMessage());
        } catch (PortfolioValidationException ex) {
            submitting = false;
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Submission Failed", ex.getMessage());
        } catch (RuntimeException ex) {
            submitting = false;
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Submission Failed", ex.getMessage());
        }
    }

    private void stopBackgroundThreads() {
        if (timerThread != null) {
            try {
                timerThread.stopAndJoin();
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            timerThread = null;
        }
        if (autosaveThread != null) {
            try {
                autosaveThread.stopAndJoin();
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            autosaveThread = null;
        }
    }

    private static String optionCardStyle(boolean selected, String radiusCss) {
        if (selected) {
            return "-fx-background-color: rgba(217, 138, 78, 0.18);"
                    + "-fx-border-color: #D98A4E;"
                    + "-fx-border-width: 1.5px;"
                    + "-fx-background-radius: " + radiusCss + ";"
                    + "-fx-border-radius: " + radiusCss + ";"
                    + "-fx-effect: dropshadow(gaussian, rgba(217, 138, 78, 0.18), 10, 0.08, 0, 2);"
                    + "-fx-cursor: hand;";
        }
        return "-fx-background-color: #15151B;"
                + "-fx-border-color: rgba(244, 239, 230, 0.14);"
                + "-fx-border-width: 1px;"
                + "-fx-background-radius: " + radiusCss + ";"
                + "-fx-border-radius: " + radiusCss + ";"
                + "-fx-cursor: hand;";
    }

    private static String optionCardHoverStyle(String radiusCss) {
        return "-fx-background-color: #1D1C24;"
                + "-fx-border-color: rgba(217, 138, 78, 0.45);"
                + "-fx-border-width: 1px;"
                + "-fx-background-radius: " + radiusCss + ";"
                + "-fx-border-radius: " + radiusCss + ";"
                + "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.40), 10, 0.08, 0, 3);"
                + "-fx-cursor: hand;";
    }

    private static HBox legendRow(String text, String colorHex) {
        Region dot = new Region();
        dot.setMinSize(10, 10);
        dot.setPrefSize(10, 10);
        dot.setMaxSize(10, 10);
        dot.setStyle("-fx-background-color: " + colorHex + "; -fx-background-radius: 5px;");
        Label lbl = new Label(text);
        lbl.getStyleClass().add("ui-muted");
        HBox row = new HBox(8, dot, lbl);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static Label badge(String text, String styleClass) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add(styleClass);
        return lbl;
    }
}
