package com.agrelius.placementeval.ui.admin;

import com.agrelius.placementeval.auth.SessionContext;
import com.agrelius.placementeval.auth.UnauthorizedRoleException;
import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.Company;
import com.agrelius.placementeval.domain.CompanyRole;
import com.agrelius.placementeval.domain.DifficultyTier;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.PortfolioValidationException;
import com.agrelius.placementeval.domain.ProjectType;
import com.agrelius.placementeval.domain.QuestionOption;
import com.agrelius.placementeval.domain.QuestionType;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.RoleTopicCutoff;
import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.TraitAxis;
import com.agrelius.placementeval.persistence.CohortTopicWeakness;
import com.agrelius.placementeval.service.AdminStudioService;
import com.agrelius.placementeval.ui.components.FiveStatePane;
import com.agrelius.placementeval.ui.components.MetricGaugeCard;
import com.agrelius.placementeval.ui.components.TactileCopperButton;
import com.agrelius.placementeval.ui.components.ToastBanner;
import com.agrelius.placementeval.ui.nav.GooeyTabStrip;
import com.agrelius.placementeval.ui.shader.RefractiveGlassPane;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

/**
 * Evaluator-guarded Admin Studio providing 5 GooeyTabStrip sub-tabs:
 * Question Bank, Assessment Blueprints, Company Cutoffs, Portfolio Verifier, and Cohort Analytics.
 */
public class AdminStudioView extends StackPane {

    public static final String TAB_QUESTIONS = "questions";
    public static final String TAB_BLUEPRINTS = "blueprints";
    public static final String TAB_CUTOFFS = "cutoffs";
    public static final String TAB_PORTFOLIO = "portfolio";
    public static final String TAB_ANALYTICS = "analytics";

    private final SessionContext sessionContext;
    private final AdminStudioService adminService;

    private final FiveStatePane statePane = new FiveStatePane();
    private final ToastBanner toastBanner = new ToastBanner();
    private final GooeyTabStrip tabStrip = new GooeyTabStrip(List.of(
            new GooeyTabStrip.TabSpec(TAB_QUESTIONS, "Questions", VectorIcons.IconId.QUIZ),
            new GooeyTabStrip.TabSpec(TAB_BLUEPRINTS, "Blueprints", VectorIcons.IconId.TIMER),
            new GooeyTabStrip.TabSpec(TAB_CUTOFFS, "Cutoffs", VectorIcons.IconId.COMPANIES),
            new GooeyTabStrip.TabSpec(TAB_PORTFOLIO, "Verify Proof", VectorIcons.IconId.VERIFIED),
            new GooeyTabStrip.TabSpec(TAB_ANALYTICS, "Analytics", VectorIcons.IconId.DASHBOARD)
    ));
    private final StackPane tabContent = new StackPane();

    // Cached state
    private List<AssessmentQuestion> allQuestions = List.of();
    private List<AssessmentBlueprint> allBlueprints = List.of();
    private List<Company> allCompanies = List.of();
    private List<CompanyRole> allRoles = List.of();
    private List<PortfolioArtifact> allArtifacts = List.of();
    private AdminStudioService.CohortAnalyticsSummary cohortSummary;
    private String lastErrorMessage = "";

    // Question Bank tab controls
    private final TableView<AssessmentQuestion> questionTable = new TableView<>();
    private final ComboBox<String> qTypeFilter = new ComboBox<>();
    private final ComboBox<String> qTopicFilter = new ComboBox<>();
    private final ComboBox<QuestionType> qTypeBox = new ComboBox<>(FXCollections.observableArrayList(QuestionType.values()));
    private final ComboBox<TopicDomain> qTopicBox = new ComboBox<>(FXCollections.observableArrayList(TopicDomain.values()));
    private final ComboBox<DifficultyTier> qDifficultyBox = new ComboBox<>(FXCollections.observableArrayList(DifficultyTier.values()));
    private final TextField qStackField = new TextField("Core Java");
    private final TextField qWeightField = new TextField("3.0");
    private final TextField qPenaltyField = new TextField("0.5");
    private final TextArea qPromptArea = new TextArea();
    private final TextField qAcceptedAnswerField = new TextField();
    private final TextArea qExplanationArea = new TextArea();
    private final CheckBox qActiveCheck = new CheckBox("Active in catalog");
    private final List<OptionEditorRow> optionRows = new ArrayList<>();
    private UUID editingQuestionId;

    // Blueprints tab controls
    private final TableView<AssessmentBlueprint> blueprintTable = new TableView<>();
    private final TextField bpTitleField = new TextField();
    private final TextArea bpDescArea = new TextArea();
    private final TextField bpDurationField = new TextField("1200");
    private final TextField bpTestWeightField = new TextField("70.0");
    private final TextField bpPortfolioWeightField = new TextField("30.0");
    private final TextField bpPassingPriField = new TextField("70.0");
    private final Label bpWeightStatus = new Label("Split valid: 100.0%");
    private final CheckBox bpPublishedCheck = new CheckBox("Published");
    private final VBox bpQuestionSelectorBox = new VBox(6);
    private final List<CheckBox> bpQuestionChecks = new ArrayList<>();
    private UUID editingBlueprintId;

    // Cutoffs tab controls
    private final TableView<Company> companyTable = new TableView<>();
    private final TableView<CompanyRole> roleTable = new TableView<>();
    private final TextField compNameField = new TextField();
    private final TextField compTierField = new TextField("Tier-1");
    private final TextField compIndustryField = new TextField("Cloud & Systems");
    private final TextField compCycleField = new TextField("2026");
    private final TextField compOverviewField = new TextField();
    private UUID editingCompanyId;

    private final ComboBox<Company> roleCompanyBox = new ComboBox<>();
    private final TextField roleTitleField = new TextField();
    private final TextField roleMinPriField = new TextField("72.0");
    private final TextField roleMinCgpaField = new TextField("7.5");
    private final ComboBox<ProjectType> roleProjectTypeBox = new ComboBox<>(FXCollections.observableArrayList(ProjectType.values()));
    private final TextField roleStackField = new TextField("Java, PostgreSQL");
    private final TextField roleCtcField = new TextField("16-22 LPA");
    private final TextField roleCoursesField = new TextField();
    private final Map<TopicDomain, TextField> topicCutoffFields = new EnumMap<>(TopicDomain.class);
    private UUID editingRoleId;

    // Portfolio Verifier tab controls
    private final TableView<PortfolioArtifact> portfolioTable = new TableView<>();
    private final Label pfDetailTitle = new Label("Select a portfolio artifact");
    private final Label pfDetailLinks = new Label();
    private final Label pfDetailEvidence = new Label();
    private final TactileCopperButton pfVerifyBtn = new TactileCopperButton("Toggle Verified", VectorIcons.IconId.VERIFIED);
    private PortfolioArtifact selectedArtifact;

    // Analytics tab controls
    private final ComboBox<String> analyticsBatchBox = new ComboBox<>();
    private final VBox analyticsPanel = new VBox(16);

    private Node questionTabNode;
    private Node blueprintTabNode;
    private Node cutoffsTabNode;
    private Node portfolioTabNode;
    private Node analyticsTabNode;

    public AdminStudioView(SessionContext sessionContext, AdminStudioService adminService) {
        this.sessionContext = Objects.requireNonNull(sessionContext, "sessionContext must not be null");
        this.adminService = Objects.requireNonNull(adminService, "adminService must not be null");

        VBox.setVgrow(statePane, Priority.ALWAYS);
        StackPane.setAlignment(toastBanner, Pos.TOP_RIGHT);
        StackPane.setMargin(toastBanner, new Insets(16, 20, 0, 0));
        getChildren().addAll(statePane, toastBanner);

        tabStrip.setOnTabSelected(this::selectTab);
    }

    public FiveStatePane statePane() {
        return statePane;
    }

    public GooeyTabStrip tabStrip() {
        return tabStrip;
    }

    public String lastErrorMessage() {
        return lastErrorMessage;
    }

    public int questionCount() {
        return allQuestions.size();
    }

    public int blueprintCount() {
        return allBlueprints.size();
    }

    public int companyCount() {
        return allCompanies.size();
    }

    public int portfolioCount() {
        return allArtifacts.size();
    }

    public AdminStudioService.CohortAnalyticsSummary cohortSummary() {
        return cohortSummary;
    }

    public void setReducedMotion(boolean reducedMotion) {
        statePane.setReducedMotion(reducedMotion);
        tabStrip.setReducedMotion(reducedMotion);
        toastBanner.setReducedMotion(reducedMotion);
    }

    public void dispose() {
        statePane.dispose();
        tabStrip.dispose();
        toastBanner.dispose();
    }

    public void refresh() {
        lastErrorMessage = "";
        statePane.showLoading("Authorizing Evaluator Admin Studio", 5);
        try {
            sessionContext.requireEvaluator();
            loadAllCatalogData();
            statePane.showPopulated(buildShell());
            selectTab(tabStrip.getSelectedTabId() != null ? tabStrip.getSelectedTabId() : TAB_QUESTIONS);
        } catch (UnauthorizedRoleException ex) {
            lastErrorMessage = ex.getMessage();
            statePane.showError("Evaluator Access Required", ex.getMessage(), this::refresh);
        } catch (Exception ex) {
            lastErrorMessage = ex.getMessage() != null ? ex.getMessage() : "Unable to load Admin Studio.";
            statePane.showError("Admin Studio Error", lastErrorMessage, this::refresh);
        }
    }

    public void selectTab(String tabId) {
        if (questionTabNode == null) {
            return;
        }
        Node target = switch (tabId) {
            case TAB_BLUEPRINTS -> blueprintTabNode;
            case TAB_CUTOFFS -> cutoffsTabNode;
            case TAB_PORTFOLIO -> portfolioTabNode;
            case TAB_ANALYTICS -> analyticsTabNode;
            default -> questionTabNode;
        };
        tabContent.getChildren().setAll(target);
    }

    public AssessmentQuestion saveQuestion(AssessmentQuestion question, boolean isNew) {
        sessionContext.requireEvaluator();
        AssessmentQuestion saved = isNew
                ? adminService.createQuestion(question)
                : adminService.updateQuestion(question);
        reloadQuestions();
        toastBanner.show(ToastBanner.Tone.SUCCESS_EMERALD, "Question Saved", "Catalog updated.");
        return saved;
    }

    public void toggleQuestionActive(UUID questionId, boolean active) {
        sessionContext.requireEvaluator();
        adminService.setQuestionActive(questionId, active);
        reloadQuestions();
    }

    public boolean deleteQuestion(UUID questionId) {
        sessionContext.requireEvaluator();
        boolean deleted = adminService.deleteQuestion(questionId);
        if (deleted) {
            reloadQuestions();
        }
        return deleted;
    }

    public boolean validateWeightSplit(double testPct, double portfolioPct) {
        return Double.isFinite(testPct)
                && Double.isFinite(portfolioPct)
                && testPct >= 0.0
                && portfolioPct >= 0.0
                && Math.abs((testPct + portfolioPct) - 100.0) <= 0.01;
    }

    public AssessmentBlueprint saveBlueprint(AssessmentBlueprint blueprint, boolean isNew) {
        sessionContext.requireEvaluator();
        AssessmentBlueprint saved = isNew
                ? adminService.createBlueprint(blueprint)
                : adminService.updateBlueprint(blueprint);
        reloadBlueprints();
        toastBanner.show(ToastBanner.Tone.SUCCESS_EMERALD, "Blueprint Saved", saved.title());
        return saved;
    }

    public boolean deleteBlueprint(UUID blueprintId) {
        sessionContext.requireEvaluator();
        boolean deleted = adminService.deleteBlueprint(blueprintId);
        if (deleted) {
            reloadBlueprints();
        }
        return deleted;
    }

    public Company saveCompany(Company company, boolean isNew) {
        sessionContext.requireEvaluator();
        Company saved = isNew
                ? adminService.createCompany(company)
                : adminService.updateCompany(company);
        reloadCompaniesAndRoles();
        return saved;
    }

    public boolean deleteCompany(UUID companyId) {
        sessionContext.requireEvaluator();
        boolean deleted = adminService.deleteCompany(companyId);
        if (deleted) {
            reloadCompaniesAndRoles();
        }
        return deleted;
    }

    public CompanyRole saveCompanyRole(CompanyRole role, boolean isNew) {
        sessionContext.requireEvaluator();
        CompanyRole saved = isNew
                ? adminService.createCompanyRole(role)
                : adminService.updateCompanyRole(role);
        reloadCompaniesAndRoles();
        return saved;
    }

    public boolean deleteCompanyRole(UUID roleId) {
        sessionContext.requireEvaluator();
        boolean deleted = adminService.deleteCompanyRole(roleId);
        if (deleted) {
            reloadCompaniesAndRoles();
        }
        return deleted;
    }

    public void togglePortfolioVerification(UUID projectId, boolean verified) throws PortfolioValidationException {
        sessionContext.requireEvaluator();
        adminService.setPortfolioVerified(projectId, verified);
        reloadPortfolio();
        toastBanner.show(
                ToastBanner.Tone.SUCCESS_EMERALD,
                verified ? "Artifact Verified" : "Verification Removed",
                "Candidate PRI synchronized.");
    }

    private void loadAllCatalogData() {
        allQuestions = adminService.listQuestions(null, null, null);
        allBlueprints = adminService.listAllBlueprints();
        allCompanies = adminService.listCompanies();
        allRoles = adminService.listAllRoles();
        allArtifacts = adminService.listAllPortfolioArtifacts();
        cohortSummary = adminService.getCohortAnalyticsSummary(null);
    }

    private void reloadQuestions() {
        QuestionType tf = "ALL".equals(qTypeFilter.getValue()) || qTypeFilter.getValue() == null
                ? null : QuestionType.valueOf(qTypeFilter.getValue());
        TopicDomain top = "ALL".equals(qTopicFilter.getValue()) || qTopicFilter.getValue() == null
                ? null : TopicDomain.valueOf(qTopicFilter.getValue());
        allQuestions = adminService.listQuestions(tf, top, null);
        questionTable.setItems(FXCollections.observableArrayList(allQuestions));
        rebuildBlueprintQuestionCheckboxes();
    }

    private void reloadBlueprints() {
        allBlueprints = adminService.listAllBlueprints();
        blueprintTable.setItems(FXCollections.observableArrayList(allBlueprints));
    }

    private void reloadCompaniesAndRoles() {
        allCompanies = adminService.listCompanies();
        allRoles = adminService.listAllRoles();
        companyTable.setItems(FXCollections.observableArrayList(allCompanies));
        roleTable.setItems(FXCollections.observableArrayList(allRoles));
        roleCompanyBox.setItems(FXCollections.observableArrayList(allCompanies));
    }

    private void reloadPortfolio() {
        allArtifacts = adminService.listAllPortfolioArtifacts();
        portfolioTable.setItems(FXCollections.observableArrayList(allArtifacts));
    }

    private Node buildShell() {
        Label kicker = new Label("EVALUATOR CONTROL PLANE");
        kicker.setFont(FontRegistry.mono(11.0, FontWeight.BOLD));
        kicker.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_PRIMARY));

        Label title = new Label("Admin Studio");
        title.setFont(FontRegistry.display(26.0, FontWeight.BOLD));
        title.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

        HBox header = new HBox(16, new VBox(2, kicker, title), spacer(), tabStrip);
        header.setAlignment(Pos.CENTER_LEFT);

        questionTabNode = buildQuestionBankTab();
        blueprintTabNode = buildBlueprintsTab();
        cutoffsTabNode = buildCompanyCutoffsTab();
        portfolioTabNode = buildPortfolioVerifierTab();
        analyticsTabNode = buildCohortAnalyticsTab();

        VBox.setVgrow(tabContent, Priority.ALWAYS);
        VBox layout = new VBox(16, header, tabContent);
        layout.setPadding(new Insets(8));
        return layout;
    }

    private Node buildQuestionBankTab() {
        qTypeFilter.getItems().setAll("ALL");
        for (QuestionType t : QuestionType.values()) {
            qTypeFilter.getItems().add(t.name());
        }
        qTypeFilter.setValue("ALL");

        qTopicFilter.getItems().setAll("ALL");
        for (TopicDomain d : TopicDomain.values()) {
            qTopicFilter.getItems().add(d.name());
        }
        qTopicFilter.setValue("ALL");

        TactileCopperButton filterBtn = new TactileCopperButton("Apply Filter", VectorIcons.IconId.FILTER, TactileCopperButton.Variant.SECONDARY_GLASS);
        filterBtn.setOnAction(e -> reloadQuestions());

        HBox filterBar = new HBox(10, qTypeFilter, qTopicFilter, filterBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        questionTable.getColumns().clear();
        questionTable.getColumns().addAll(
                col("Type", q -> q.questionType().displayName(), 130),
                col("Topic", q -> q.topicDomain().displayName(), 120),
                col("Tier", q -> q.difficultyTier().name(), 78),
                col("Wt", q -> String.format("%.1f", q.baseWeight()), 52),
                col("Active", q -> q.active() ? "Yes" : "No", 58),
                col("Prompt", AssessmentQuestion::prompt, 260)
        );
        questionTable.setItems(FXCollections.observableArrayList(allQuestions));
        questionTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, sel) -> populateQuestionEditor(sel));

        VBox left = new VBox(10, filterBar, questionTable);
        VBox.setVgrow(questionTable, Priority.ALWAYS);
        HBox.setHgrow(left, Priority.ALWAYS);

        VBox editor = buildQuestionEditorPane();
        ScrollPane editorScroll = new ScrollPane(editor);
        editorScroll.setFitToWidth(true);
        editorScroll.setPrefWidth(410);
        editorScroll.setMinWidth(380);

        HBox split = new HBox(16, left, editorScroll);
        VBox.setVgrow(split, Priority.ALWAYS);
        return split;
    }

    private VBox buildQuestionEditorPane() {
        VBox box = new VBox(10);
        box.getStyleClass().add("obsidian-card");

        Label hdr = new Label("Question Authoring (All 7 Formats)");
        hdr.setFont(FontRegistry.display(17.0, FontWeight.SEMI_BOLD));
        hdr.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

        qTypeBox.setValue(QuestionType.MULTIPLE_CHOICE);
        qTopicBox.setValue(TopicDomain.DSA);
        qDifficultyBox.setValue(DifficultyTier.MEDIUM);
        qActiveCheck.setSelected(true);
        qPromptArea.setPrefRowCount(3);
        qPromptArea.setWrapText(true);
        qExplanationArea.setPrefRowCount(2);
        qExplanationArea.setWrapText(true);
        qAcceptedAnswerField.setPromptText("Accepted text (for Fill-in-Blank)");

        VBox optionsBox = new VBox(6);
        optionRows.clear();
        String[] labels = {"A", "B", "C", "D"};
        for (int i = 0; i < 4; i++) {
            OptionEditorRow row = new OptionEditorRow(labels[i], i + 1);
            optionRows.add(row);
            optionsBox.getChildren().add(row.node);
        }

        TactileCopperButton newBtn = new TactileCopperButton("New", VectorIcons.IconId.PLUS, TactileCopperButton.Variant.GHOST);
        newBtn.setOnAction(e -> clearQuestionEditor());

        TactileCopperButton saveBtn = new TactileCopperButton("Save", VectorIcons.IconId.CHECK);
        saveBtn.setOnAction(e -> handleSaveQuestionFromUi());

        TactileCopperButton toggleBtn = new TactileCopperButton("Toggle Active", VectorIcons.IconId.REFRESH, TactileCopperButton.Variant.SECONDARY_GLASS);
        toggleBtn.setOnAction(e -> {
            if (editingQuestionId != null) {
                toggleQuestionActive(editingQuestionId, !qActiveCheck.isSelected());
            }
        });

        TactileCopperButton delBtn = new TactileCopperButton("Delete", VectorIcons.IconId.TRASH, TactileCopperButton.Variant.DANGER);
        delBtn.setOnAction(e -> {
            if (editingQuestionId != null) {
                deleteQuestion(editingQuestionId);
                clearQuestionEditor();
            }
        });

        HBox actions = new HBox(8, newBtn, saveBtn, toggleBtn, delBtn);
        HBox meta1 = new HBox(8, qTypeBox, qTopicBox);
        HBox meta2 = new HBox(8, qDifficultyBox, qStackField);
        HBox weights = new HBox(8, labeled("Weight", qWeightField), labeled("Penalty", qPenaltyField));

        box.getChildren().addAll(
                hdr, meta1, meta2, weights,
                labeled("Prompt", qPromptArea),
                labeled("Accepted Answer (Fill-in-Blank)", qAcceptedAnswerField),
                labeled("Rationale / Explanation", qExplanationArea),
                qActiveCheck,
                new Label("Options (Label / Text / Weight 0..1 / Trait / Optimal)"),
                optionsBox,
                actions
        );
        return box;
    }

    private void populateQuestionEditor(AssessmentQuestion q) {
        if (q == null) {
            return;
        }
        editingQuestionId = q.id();
        qTypeBox.setValue(q.questionType());
        qTopicBox.setValue(q.topicDomain());
        qDifficultyBox.setValue(q.difficultyTier());
        qStackField.setText(q.techStack());
        qWeightField.setText(String.valueOf(q.baseWeight()));
        qPenaltyField.setText(String.valueOf(q.negativePenalty()));
        qPromptArea.setText(q.prompt());
        qAcceptedAnswerField.setText(q.acceptedAnswer() != null ? q.acceptedAnswer() : "");
        qExplanationArea.setText(q.explanation());
        qActiveCheck.setSelected(q.active());

        List<QuestionOption> opts = q.options();
        for (int i = 0; i < optionRows.size(); i++) {
            OptionEditorRow row = optionRows.get(i);
            if (i < opts.size()) {
                row.load(opts.get(i));
            } else {
                row.clear();
            }
        }
    }

    private void clearQuestionEditor() {
        editingQuestionId = null;
        qPromptArea.clear();
        qAcceptedAnswerField.clear();
        qExplanationArea.clear();
        qWeightField.setText("3.0");
        qPenaltyField.setText("0.5");
        qActiveCheck.setSelected(true);
        for (OptionEditorRow row : optionRows) {
            row.clear();
        }
    }

    private void handleSaveQuestionFromUi() {
        try {
            boolean isNew = editingQuestionId == null;
            UUID qId = isNew ? UUID.randomUUID() : editingQuestionId;
            double wt = Double.parseDouble(qWeightField.getText().trim());
            double pen = Double.parseDouble(qPenaltyField.getText().trim());
            List<QuestionOption> opts = new ArrayList<>();
            for (OptionEditorRow row : optionRows) {
                if (!row.textField.getText().isBlank()) {
                    opts.add(row.toOption(qId));
                }
            }
            AssessmentQuestion q = AssessmentQuestion.create(
                    qId,
                    qTypeBox.getValue(),
                    qTopicBox.getValue(),
                    qStackField.getText().trim(),
                    qDifficultyBox.getValue(),
                    wt,
                    pen,
                    qPromptArea.getText().trim(),
                    qAcceptedAnswerField.getText().trim(),
                    qExplanationArea.getText().trim(),
                    qActiveCheck.isSelected(),
                    null,
                    opts
            );
            saveQuestion(q, isNew);
            editingQuestionId = qId;
        } catch (Exception ex) {
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Invalid Question", ex.getMessage());
        }
    }

    private Node buildBlueprintsTab() {
        blueprintTable.getColumns().clear();
        blueprintTable.getColumns().addAll(
                col("Title", AssessmentBlueprint::title, 200),
                col("Duration", b -> (b.durationSeconds() / 60) + "m", 74),
                col("Split", b -> String.format("%.0f/%.0f%%", b.testWeightPct(), b.portfolioWeightPct()), 90),
                col("Pass PRI", b -> String.format("%.1f", b.passingPri()), 76),
                col("Items", b -> String.valueOf(b.questionIds().size()), 60),
                col("Published", b -> b.published() ? "Live" : "Draft", 66)
        );
        blueprintTable.setItems(FXCollections.observableArrayList(allBlueprints));
        blueprintTable.getSelectionModel().selectedItemProperty().addListener((obs, o, bp) -> populateBlueprintEditor(bp));
        HBox.setHgrow(blueprintTable, Priority.ALWAYS);

        Runnable updateSplitBadge = () -> {
            try {
                double t = Double.parseDouble(bpTestWeightField.getText().trim());
                double p = Double.parseDouble(bpPortfolioWeightField.getText().trim());
                boolean ok = validateWeightSplit(t, p);
                bpWeightStatus.setText(ok ? "Split valid: 100.0%" : String.format("Sum %.1f%% (must be 100%%)", t + p));
                bpWeightStatus.setTextFill(ObsidianCopperTokens.color(
                        ok ? ObsidianCopperTokens.EMERALD_SAFE : ObsidianCopperTokens.CRIMSON_ALERT));
            } catch (NumberFormatException ex) {
                bpWeightStatus.setText("Enter numeric weights summing to 100%");
                bpWeightStatus.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.CRIMSON_ALERT));
            }
        };
        bpTestWeightField.textProperty().addListener((o, a, b) -> updateSplitBadge.run());
        bpPortfolioWeightField.textProperty().addListener((o, a, b) -> updateSplitBadge.run());

        bpDescArea.setPrefRowCount(2);
        bpDescArea.setWrapText(true);
        bpPublishedCheck.setSelected(true);
        rebuildBlueprintQuestionCheckboxes();

        ScrollPane qChecksScroll = new ScrollPane(bpQuestionSelectorBox);
        qChecksScroll.setPrefHeight(160);
        qChecksScroll.setFitToWidth(true);

        TactileCopperButton newBtn = new TactileCopperButton("New", VectorIcons.IconId.PLUS, TactileCopperButton.Variant.GHOST);
        newBtn.setOnAction(e -> {
            editingBlueprintId = null;
            bpTitleField.clear();
            bpDescArea.clear();
        });
        TactileCopperButton saveBtn = new TactileCopperButton("Save Blueprint", VectorIcons.IconId.CHECK);
        saveBtn.setOnAction(e -> handleSaveBlueprintFromUi());
        TactileCopperButton delBtn = new TactileCopperButton("Delete", VectorIcons.IconId.TRASH, TactileCopperButton.Variant.DANGER);
        delBtn.setOnAction(e -> {
            if (editingBlueprintId != null) {
                deleteBlueprint(editingBlueprintId);
                editingBlueprintId = null;
            }
        });

        VBox editor = new VBox(10,
                labeled("Blueprint Title", bpTitleField),
                labeled("Description", bpDescArea),
                new HBox(8, labeled("Duration (sec)", bpDurationField), labeled("Passing PRI", bpPassingPriField)),
                new HBox(8, labeled("Test %", bpTestWeightField), labeled("Portfolio %", bpPortfolioWeightField)),
                bpWeightStatus,
                bpPublishedCheck,
                new Label("Assigned Questions"),
                qChecksScroll,
                new HBox(8, newBtn, saveBtn, delBtn)
        );
        editor.getStyleClass().add("obsidian-card");
        editor.setPrefWidth(400);

        HBox layout = new HBox(16, blueprintTable, editor);
        return layout;
    }

    private void rebuildBlueprintQuestionCheckboxes() {
        bpQuestionSelectorBox.getChildren().clear();
        bpQuestionChecks.clear();
        for (AssessmentQuestion q : allQuestions) {
            CheckBox cb = new CheckBox("[" + q.topicDomain().name() + "] " + truncate(q.prompt(), 42));
            cb.setUserData(q.id());
            bpQuestionChecks.add(cb);
            bpQuestionSelectorBox.getChildren().add(cb);
        }
    }

    private void populateBlueprintEditor(AssessmentBlueprint bp) {
        if (bp == null) {
            return;
        }
        editingBlueprintId = bp.id();
        bpTitleField.setText(bp.title());
        bpDescArea.setText(bp.description());
        bpDurationField.setText(String.valueOf(bp.durationSeconds()));
        bpTestWeightField.setText(String.valueOf(bp.testWeightPct()));
        bpPortfolioWeightField.setText(String.valueOf(bp.portfolioWeightPct()));
        bpPassingPriField.setText(String.valueOf(bp.passingPri()));
        bpPublishedCheck.setSelected(bp.published());
        for (CheckBox cb : bpQuestionChecks) {
            UUID qId = (UUID) cb.getUserData();
            cb.setSelected(bp.questionIds().contains(qId));
        }
    }

    private void handleSaveBlueprintFromUi() {
        try {
            boolean isNew = editingBlueprintId == null;
            UUID id = isNew ? UUID.randomUUID() : editingBlueprintId;
            double t = Double.parseDouble(bpTestWeightField.getText().trim());
            double p = Double.parseDouble(bpPortfolioWeightField.getText().trim());
            if (!validateWeightSplit(t, p)) {
                throw new IllegalArgumentException("Test and Portfolio weights must sum to 100%.");
            }
            List<UUID> selectedIds = bpQuestionChecks.stream()
                    .filter(CheckBox::isSelected)
                    .map(cb -> (UUID) cb.getUserData())
                    .toList();

            AssessmentBlueprint bp = new AssessmentBlueprint(
                    id,
                    bpTitleField.getText().trim(),
                    bpDescArea.getText().trim(),
                    Integer.parseInt(bpDurationField.getText().trim()),
                    t,
                    p,
                    Double.parseDouble(bpPassingPriField.getText().trim()),
                    bpPublishedCheck.isSelected(),
                    null,
                    selectedIds
            );
            saveBlueprint(bp, isNew);
            editingBlueprintId = id;
        } catch (Exception ex) {
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Blueprint Validation", ex.getMessage());
        }
    }

    private Node buildCompanyCutoffsTab() {
        companyTable.getColumns().clear();
        companyTable.getColumns().addAll(
                col("Company", Company::name, 140),
                col("Tier", Company::tier, 76),
                col("Industry", Company::industry, 120)
        );
        companyTable.setItems(FXCollections.observableArrayList(allCompanies));
        companyTable.getSelectionModel().selectedItemProperty().addListener((o, oldV, c) -> {
            if (c != null) {
                editingCompanyId = c.id();
                compNameField.setText(c.name());
                compTierField.setText(c.tier());
                compIndustryField.setText(c.industry());
                compCycleField.setText(c.hiringCycle());
                compOverviewField.setText(c.overview());
            }
        });

        roleTable.getColumns().clear();
        roleTable.getColumns().addAll(
                col("Role Title", CompanyRole::roleTitle, 170),
                col("Min PRI", r -> String.format("%.1f", r.minPri()), 70),
                col("Min CGPA", r -> String.format("%.2f", r.minCgpa()), 74),
                col("CTC", CompanyRole::ctcBand, 90)
        );
        roleTable.setItems(FXCollections.observableArrayList(allRoles));
        roleTable.getSelectionModel().selectedItemProperty().addListener((o, oldV, r) -> populateRoleEditor(r));

        roleCompanyBox.setItems(FXCollections.observableArrayList(allCompanies));
        if (!allCompanies.isEmpty()) {
            roleCompanyBox.setValue(allCompanies.get(0));
        }
        roleProjectTypeBox.setValue(ProjectType.BACKEND_API);

        VBox cutoffInputs = new VBox(4);
        topicCutoffFields.clear();
        for (TopicDomain topic : TopicDomain.values()) {
            TextField tf = new TextField("65.0");
            tf.setPrefWidth(80);
            topicCutoffFields.put(topic, tf);
            HBox row = new HBox(8, new Label(topic.displayName()), spacer(), tf);
            row.setAlignment(Pos.CENTER_LEFT);
            cutoffInputs.getChildren().add(row);
        }

        TactileCopperButton saveCompBtn = new TactileCopperButton("Save Company", VectorIcons.IconId.CHECK);
        saveCompBtn.setOnAction(e -> handleSaveCompanyFromUi());

        TactileCopperButton saveRoleBtn = new TactileCopperButton("Save Role & Cutoffs", VectorIcons.IconId.COMPANIES);
        saveRoleBtn.setOnAction(e -> handleSaveRoleFromUi());

        VBox compEditor = new VBox(8,
                labeled("Company Name", compNameField),
                new HBox(8, labeled("Tier", compTierField), labeled("Cycle", compCycleField)),
                labeled("Industry", compIndustryField),
                labeled("Overview", compOverviewField),
                saveCompBtn
        );
        compEditor.getStyleClass().add("obsidian-card");

        VBox roleEditor = new VBox(8,
                labeled("Target Company", roleCompanyBox),
                labeled("Role Title", roleTitleField),
                new HBox(8, labeled("Min PRI", roleMinPriField), labeled("Min CGPA", roleMinCgpaField)),
                new HBox(8, labeled("Project Type", roleProjectTypeBox), labeled("CTC Band", roleCtcField)),
                labeled("Required Stack", roleStackField),
                labeled("Recommended Courses", roleCoursesField),
                new Label("Per-Topic Minimum Accuracy (%)"),
                cutoffInputs,
                saveRoleBtn
        );
        roleEditor.getStyleClass().add("obsidian-card");

        VBox tablesCol = new VBox(12, companyTable, roleTable);
        VBox.setVgrow(companyTable, Priority.ALWAYS);
        VBox.setVgrow(roleTable, Priority.ALWAYS);
        HBox.setHgrow(tablesCol, Priority.ALWAYS);

        ScrollPane rightScroll = new ScrollPane(new VBox(12, compEditor, roleEditor));
        rightScroll.setFitToWidth(true);
        rightScroll.setPrefWidth(410);

        return new HBox(16, tablesCol, rightScroll);
    }

    private void populateRoleEditor(CompanyRole role) {
        if (role == null) {
            return;
        }
        editingRoleId = role.id();
        allCompanies.stream().filter(c -> c.id().equals(role.companyId())).findFirst().ifPresent(roleCompanyBox::setValue);
        roleTitleField.setText(role.roleTitle());
        roleMinPriField.setText(String.valueOf(role.minPri()));
        roleMinCgpaField.setText(String.valueOf(role.minCgpa()));
        roleProjectTypeBox.setValue(role.preferredProjectType());
        roleStackField.setText(role.requiredStack());
        roleCtcField.setText(role.ctcBand());
        roleCoursesField.setText(role.recommendedCourses());
        for (TopicDomain d : TopicDomain.values()) {
            double pct = role.topicCutoffs().stream()
                    .filter(tc -> tc.topicDomain() == d)
                    .mapToDouble(RoleTopicCutoff::minTopicPct)
                    .findFirst()
                    .orElse(0.0);
            topicCutoffFields.get(d).setText(String.valueOf(pct));
        }
    }

    private void handleSaveCompanyFromUi() {
        try {
            boolean isNew = editingCompanyId == null;
            UUID id = isNew ? UUID.randomUUID() : editingCompanyId;
            Company c = new Company(
                    id,
                    compNameField.getText().trim(),
                    compTierField.getText().trim(),
                    compIndustryField.getText().trim(),
                    compCycleField.getText().trim(),
                    compOverviewField.getText().trim()
            );
            saveCompany(c, isNew);
            editingCompanyId = id;
            toastBanner.show(ToastBanner.Tone.SUCCESS_EMERALD, "Company Saved", c.name());
        } catch (Exception ex) {
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Company Error", ex.getMessage());
        }
    }

    private void handleSaveRoleFromUi() {
        try {
            boolean isNew = editingRoleId == null;
            UUID id = isNew ? UUID.randomUUID() : editingRoleId;
            Company comp = roleCompanyBox.getValue();
            if (comp == null) {
                throw new IllegalArgumentException("Select a parent company.");
            }
            List<RoleTopicCutoff> cutoffs = new ArrayList<>();
            for (Map.Entry<TopicDomain, TextField> entry : topicCutoffFields.entrySet()) {
                double pct = Double.parseDouble(entry.getValue().getText().trim());
                if (pct > 0.0) {
                    cutoffs.add(new RoleTopicCutoff(UUID.randomUUID(), id, entry.getKey(), pct));
                }
            }
            CompanyRole role = new CompanyRole(
                    id,
                    comp.id(),
                    roleTitleField.getText().trim(),
                    Double.parseDouble(roleMinPriField.getText().trim()),
                    Double.parseDouble(roleMinCgpaField.getText().trim()),
                    roleProjectTypeBox.getValue(),
                    roleStackField.getText().trim(),
                    roleCtcField.getText().trim(),
                    roleCoursesField.getText().trim(),
                    cutoffs
            );
            saveCompanyRole(role, isNew);
            editingRoleId = id;
            toastBanner.show(ToastBanner.Tone.SUCCESS_EMERALD, "Role Saved", role.roleTitle());
        } catch (Exception ex) {
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Role Error", ex.getMessage());
        }
    }

    private Node buildPortfolioVerifierTab() {
        portfolioTable.getColumns().clear();
        portfolioTable.getColumns().addAll(
                col("Project Title", PortfolioArtifact::title, 200),
                col("Type", p -> p.projectType().displayName(), 120),
                col("Tech Stack", PortfolioArtifact::techStack, 160),
                col("Score", p -> String.format("%.1f", p.computedScore()), 66),
                col("Verified", p -> p.verifiedByEvaluator() ? "Verified" : "Pending", 84)
        );
        portfolioTable.setItems(FXCollections.observableArrayList(allArtifacts));
        portfolioTable.getSelectionModel().selectedItemProperty().addListener((o, oldV, art) -> {
            selectedArtifact = art;
            if (art != null) {
                pfDetailTitle.setText(art.title() + " (" + art.projectType().displayName() + ")");
                pfDetailLinks.setText("Repo: " + art.repoUrl()
                        + (art.liveDemoUrl() != null ? "  |  Demo: " + art.liveDemoUrl() : ""));
                pfDetailEvidence.setText("Evidence: " + art.proofEvidence() + "\nSummary: " + art.summary());
                pfVerifyBtn.setText(art.verifiedByEvaluator() ? "Revoke Verification" : "Verify Artifact");
            }
        });
        HBox.setHgrow(portfolioTable, Priority.ALWAYS);

        pfDetailTitle.setFont(FontRegistry.display(18.0, FontWeight.SEMI_BOLD));
        pfDetailTitle.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        pfDetailLinks.setFont(FontRegistry.mono(11.5, FontWeight.NORMAL));
        pfDetailLinks.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_HIGHLIGHT));
        pfDetailLinks.setWrapText(true);
        pfDetailEvidence.setFont(FontRegistry.ui(12.5, FontWeight.NORMAL));
        pfDetailEvidence.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));
        pfDetailEvidence.setWrapText(true);

        pfVerifyBtn.setOnAction(e -> {
            if (selectedArtifact != null) {
                try {
                    togglePortfolioVerification(selectedArtifact.id(), !selectedArtifact.verifiedByEvaluator());
                } catch (PortfolioValidationException ex) {
                    toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Verification Error", ex.getMessage());
                }
            }
        });

        VBox detailCard = new VBox(12, pfDetailTitle, pfDetailLinks, pfDetailEvidence, pfVerifyBtn);
        detailCard.getStyleClass().add("obsidian-card");
        detailCard.setPrefWidth(380);
        return new HBox(16, portfolioTable, detailCard);
    }

    private Node buildCohortAnalyticsTab() {
        analyticsBatchBox.getItems().setAll("ALL", "CSE-2026", "ECE-2026", "IT-2026");
        analyticsBatchBox.setValue("ALL");
        analyticsBatchBox.setOnAction(e -> renderAnalyticsPanel());

        renderAnalyticsPanel();
        ScrollPane scroll = new ScrollPane(analyticsPanel);
        scroll.setFitToWidth(true);

        VBox wrapper = new VBox(12, new HBox(10, new Label("Batch Filter:"), analyticsBatchBox), scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return wrapper;
    }

    private void renderAnalyticsPanel() {
        String batch = "ALL".equals(analyticsBatchBox.getValue()) ? null : analyticsBatchBox.getValue();
        cohortSummary = adminService.getCohortAnalyticsSummary(batch);

        MetricGaugeCard candidatesCard = new MetricGaugeCard("Evaluated Candidates", VectorIcons.IconId.USER);
        candidatesCard.setMetric(cohortSummary.candidateCount(), Math.max(1, cohortSummary.candidateCount()), "",
                batch == null ? "All Batches" : batch, MetricGaugeCard.Tone.COPPER);

        MetricGaugeCard avgPriCard = new MetricGaugeCard("Batch Average PRI", VectorIcons.IconId.LEADERBOARD);
        avgPriCard.setMetric(cohortSummary.averagePri(), 100.0, "%", "Mean Placement Readiness Index",
                cohortSummary.averagePri() >= 70.0 ? MetricGaugeCard.Tone.EMERALD : MetricGaugeCard.Tone.AMBER);

        HBox kpis = new HBox(14, candidatesCard, avgPriCard);
        HBox.setHgrow(candidatesCard, Priority.ALWAYS);
        HBox.setHgrow(avgPriCard, Priority.ALWAYS);

        HBox bandsRow = new HBox(10);
        for (ReadinessBand band : ReadinessBand.values()) {
            int count = cohortSummary.bandDistribution().getOrDefault(band, 0);
            Label pill = new Label(band.displayName() + ": " + count);
            pill.getStyleClass().add(switch (band) {
                case ELITE_READY -> "badge-emerald";
                case PLACEMENT_READY -> "badge-copper";
                case DEVELOPING -> "badge-amber";
                case NEEDS_INTERVENTION -> "badge-crimson";
            });
            bandsRow.getChildren().add(pill);
        }

        TableView<CohortTopicWeakness> heatmapTable = new TableView<>();
        heatmapTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<CohortTopicWeakness, String> topicCol = col("Topic Domain", w -> w.topicDomain().displayName(), 225);
        topicCol.setMinWidth(215);
        heatmapTable.getColumns().addAll(
                col("Batch", CohortTopicWeakness::batchCode, 96),
                topicCol,
                col("Samples", w -> String.valueOf(w.sampleCount()), 76),
                col("Avg Accuracy", w -> String.format("%.1f%%", w.avgAccuracyPct()), 106),
                col("Weaknesses", w -> String.valueOf(w.weaknessCount()), 92)
        );
        TableColumn<CohortTopicWeakness, Number> barCol = new TableColumn<>("Mastery Heat");
        barCol.setPrefWidth(180);
        barCol.setCellValueFactory(c -> new javafx.beans.property.SimpleDoubleProperty(c.getValue().avgAccuracyPct() / 100.0));
        barCol.setCellFactory(tc -> new TableCell<>() {
            private final ProgressBar bar = new ProgressBar();
            @Override
            protected void updateItem(Number ratio, boolean empty) {
                super.updateItem(ratio, empty);
                if (empty || ratio == null) {
                    setGraphic(null);
                } else {
                    double pct = ratio.doubleValue() * 100.0;
                    bar.setProgress(Math.max(0.0, Math.min(1.0, ratio.doubleValue())));
                    bar.setPrefWidth(150);
                    bar.getStyleClass().removeAll("timer-normal", "timer-warning", "timer-critical");
                    bar.getStyleClass().add(pct >= 75.0 ? "timer-normal" : (pct >= 50.0 ? "timer-warning" : "timer-critical"));
                    setGraphic(bar);
                }
            }
        });
        heatmapTable.getColumns().add(barCol);
        heatmapTable.setItems(FXCollections.observableArrayList(cohortSummary.topicHeatmap()));
        heatmapTable.setPrefHeight(280);

        RefractiveGlassPane heatmapGlass = new RefractiveGlassPane(null, ObsidianCopperTokens.RADIUS_CARD);
        heatmapGlass.setReducedMotion(true);
        VBox inner = new VBox(10, new Label("Cohort Topic Weakness Heatmap"), heatmapTable);
        inner.setPadding(new Insets(14));
        heatmapGlass.setContent(inner);

        analyticsPanel.getChildren().setAll(kpis, bandsRow, heatmapGlass);
    }

    private static <T> TableColumn<T, String> col(String title, java.util.function.Function<T, String> mapper, double width) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(data -> new SimpleStringProperty(mapper.apply(data.getValue())));
        return column;
    }

    private static VBox labeled(String caption, Node field) {
        Label lbl = new Label(caption);
        lbl.setFont(FontRegistry.ui(11.5, FontWeight.SEMI_BOLD));
        lbl.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));
        return new VBox(3, lbl, field);
    }

    private static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }

    private static final class OptionEditorRow {
        private final TextField labelField;
        private final TextField textField = new TextField();
        private final TextField weightField = new TextField("0.0");
        private final ComboBox<String> traitBox = new ComboBox<>();
        private final CheckBox optimalCheck = new CheckBox("Opt");
        private final int order;
        private final HBox node;
        private UUID existingId;

        OptionEditorRow(String defaultLabel, int order) {
            this.order = order;
            this.labelField = new TextField(defaultLabel);
            this.labelField.setPrefWidth(42);
            this.textField.setPromptText("Option " + defaultLabel);
            HBox.setHgrow(textField, Priority.ALWAYS);
            this.weightField.setPrefWidth(54);
            this.traitBox.getItems().add("");
            for (TraitAxis axis : TraitAxis.values()) {
                this.traitBox.getItems().add(axis.name());
            }
            this.traitBox.setValue("");
            this.traitBox.setPrefWidth(92);

            this.node = new HBox(6, labelField, textField, weightField, traitBox, optimalCheck);
            this.node.setAlignment(Pos.CENTER_LEFT);
        }

        void load(QuestionOption opt) {
            this.existingId = opt.id();
            labelField.setText(opt.optionLabel());
            textField.setText(opt.optionText());
            weightField.setText(String.valueOf(opt.optionWeight()));
            traitBox.setValue(opt.traitAxis() != null ? opt.traitAxis() : "");
            optimalCheck.setSelected(opt.optimal());
        }

        void clear() {
            this.existingId = null;
            textField.clear();
            weightField.setText("0.0");
            traitBox.setValue("");
            optimalCheck.setSelected(false);
        }

        QuestionOption toOption(UUID questionId) {
            String trait = traitBox.getValue() == null || traitBox.getValue().isBlank() ? null : traitBox.getValue();
            return new QuestionOption(
                    existingId != null ? existingId : UUID.randomUUID(),
                    questionId,
                    labelField.getText().trim(),
                    textField.getText().trim(),
                    Double.parseDouble(weightField.getText().trim()),
                    trait,
                    optimalCheck.isSelected(),
                    order
            );
        }
    }
}
