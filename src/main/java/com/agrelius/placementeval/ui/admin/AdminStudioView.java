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
import com.agrelius.placementeval.ui.shader.AmbientObsidianBackdrop;
import com.agrelius.placementeval.ui.shader.RefractiveGlassPane;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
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
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;
import javafx.util.StringConverter;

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
    private final AmbientObsidianBackdrop backdrop;

    private final FiveStatePane statePane = new FiveStatePane();
    private final ToastBanner toastBanner = new ToastBanner();
    private final GooeyTabStrip tabStrip;
    private final StackPane tabContent = new StackPane();

    // Cached state
    private List<AssessmentQuestion> allQuestions = Collections.emptyList();
    private List<AssessmentQuestion> filteredQuestions = Collections.emptyList();
    private List<AssessmentBlueprint> allBlueprints = Collections.emptyList();
    private List<Company> allCompanies = Collections.emptyList();
    private List<CompanyRole> allRoles = Collections.emptyList();
    private List<PortfolioArtifact> allArtifacts = Collections.emptyList();
    private AdminStudioService.CohortAnalyticsSummary cohortSummary;
    private String lastErrorMessage = "";
    private boolean reducedMotion = false;
    private boolean syncingTabSelection = false;
    private boolean updatingAnalyticsBatches = false;
    private final List<MetricGaugeCard> analyticsCards = new ArrayList<>();
    private RefractiveGlassPane analyticsHeatmapGlass;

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
    private final Map<TopicDomain, TextField> topicCutoffFields = new HashMap<>();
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
        this(sessionContext, adminService, null);
    }

    public AdminStudioView(
            SessionContext sessionContext,
            AdminStudioService adminService,
            AmbientObsidianBackdrop backdrop
    ) {
        this.sessionContext = Objects.requireNonNull(sessionContext, "sessionContext must not be null");
        this.adminService = Objects.requireNonNull(adminService, "adminService must not be null");
        this.backdrop = backdrop;
        this.tabStrip = new GooeyTabStrip(backdrop, Arrays.asList(
                new GooeyTabStrip.TabSpec(TAB_QUESTIONS, "Questions", VectorIcons.IconId.QUIZ),
                new GooeyTabStrip.TabSpec(TAB_BLUEPRINTS, "Blueprints", VectorIcons.IconId.TIMER),
                new GooeyTabStrip.TabSpec(TAB_CUTOFFS, "Cutoffs", VectorIcons.IconId.COMPANIES),
                new GooeyTabStrip.TabSpec(TAB_PORTFOLIO, "Verify Proof", VectorIcons.IconId.VERIFIED),
                new GooeyTabStrip.TabSpec(TAB_ANALYTICS, "Analytics", VectorIcons.IconId.DASHBOARD)
        ));

        VBox.setVgrow(statePane, Priority.ALWAYS);
        StackPane.setAlignment(toastBanner, Pos.TOP_RIGHT);
        StackPane.setMargin(toastBanner, new Insets(16, 20, 0, 0));
        getChildren().addAll(statePane, toastBanner);

        tabStrip.setOnTabSelected(tabId -> {
            if (!syncingTabSelection) {
                selectTab(tabId);
            }
        });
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

    public void startVisuals() {
        tabStrip.start();
        if (analyticsHeatmapGlass != null && !reducedMotion) {
            analyticsHeatmapGlass.start();
        }
    }

    public void setReducedMotion(boolean reducedMotion) {
        this.reducedMotion = reducedMotion;
        statePane.setReducedMotion(reducedMotion);
        tabStrip.setReducedMotion(reducedMotion);
        toastBanner.setReducedMotion(reducedMotion);
        for (MetricGaugeCard card : analyticsCards) {
            card.setReducedMotion(reducedMotion);
        }
        if (analyticsHeatmapGlass != null) {
            analyticsHeatmapGlass.setReducedMotion(reducedMotion);
        }
    }

    public void dispose() {
        disposeAnalyticsNodes();
        statePane.dispose();
        tabStrip.dispose();
        toastBanner.dispose();
    }

    public void refresh() {
        refresh(null);
    }

    public void refresh(String preferredTabId) {
        lastErrorMessage = "";
        disposeAnalyticsNodes();
        statePane.showLoading("Authorizing Evaluator Admin Studio", 5);
        try {
            sessionContext.requireEvaluator();
            loadAllCatalogData();
            statePane.showPopulated(buildShell());
            String target = preferredTabId != null
                    ? preferredTabId
                    : (tabStrip.getSelectedTabId() != null ? tabStrip.getSelectedTabId() : TAB_QUESTIONS);
            selectTab(target);
            startVisuals();
        } catch (UnauthorizedRoleException ex) {
            lastErrorMessage = ex.getMessage();
            statePane.showError("Evaluator Access Required", ex.getMessage(), refreshAction());
        } catch (Exception ex) {
            lastErrorMessage = ex.getMessage() != null ? ex.getMessage() : "Unable to load Admin Studio.";
            statePane.showError("Admin Studio Error", lastErrorMessage, refreshAction());
        }
    }

    private Runnable refreshAction() {
        return new Runnable() {
            @Override
            public void run() {
                refresh();
            }
        };
    }

    public void selectTab(String tabId) {
        if (questionTabNode == null) {
            return;
        }
        String safeTab = tabId == null ? TAB_QUESTIONS : tabId;
        Node target;
        switch (safeTab) {
            case TAB_BLUEPRINTS:
                target = blueprintTabNode;
                break;
            case TAB_CUTOFFS:
                target = cutoffsTabNode;
                break;
            case TAB_PORTFOLIO:
                target = portfolioTabNode;
                break;
            case TAB_ANALYTICS:
                target = analyticsTabNode;
                break;
            default:
                target = questionTabNode;
                break;
        }
        tabContent.getChildren().setAll(target);
        if (!safeTab.equals(tabStrip.getSelectedTabId())) {
            syncingTabSelection = true;
            try {
                tabStrip.selectTab(safeTab);
            } finally {
                syncingTabSelection = false;
            }
        }
    }

    private void disposeAnalyticsNodes() {
        for (MetricGaugeCard card : analyticsCards) {
            card.dispose();
        }
        analyticsCards.clear();
        if (analyticsHeatmapGlass != null) {
            analyticsHeatmapGlass.dispose();
            analyticsHeatmapGlass = null;
        }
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
        filteredQuestions = allQuestions;
        allBlueprints = adminService.listAllBlueprints();
        allCompanies = adminService.listCompanies();
        allRoles = adminService.listAllRoles();
        allArtifacts = adminService.listAllPortfolioArtifacts();
        cohortSummary = adminService.getCohortAnalyticsSummary(null);
    }

    private void reloadQuestions() {
        allQuestions = adminService.listQuestions(null, null, null);
        applyQuestionFilter();
        rebuildBlueprintQuestionCheckboxes();
    }

    private void applyQuestionFilter() {
        QuestionType tf = "ALL".equals(qTypeFilter.getValue()) || qTypeFilter.getValue() == null
                ? null : QuestionType.valueOf(qTypeFilter.getValue());
        TopicDomain top = "ALL".equals(qTopicFilter.getValue()) || qTopicFilter.getValue() == null
                ? null : TopicDomain.valueOf(qTopicFilter.getValue());
        filteredQuestions = adminService.listQuestions(tf, top, null);
        questionTable.setItems(FXCollections.observableArrayList(filteredQuestions));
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
        UUID selectedId = selectedArtifact != null ? selectedArtifact.id() : null;
        allArtifacts = adminService.listAllPortfolioArtifacts();
        portfolioTable.setItems(FXCollections.observableArrayList(allArtifacts));
        if (selectedId != null) {
            PortfolioArtifact refreshed = null;
            for (PortfolioArtifact a : allArtifacts) {
                if (a.id().equals(selectedId)) {
                    refreshed = a;
                    break;
                }
            }
            if (refreshed != null) {
                portfolioTable.getSelectionModel().select(refreshed);
            } else {
                updatePortfolioVerifierSelection(null);
            }
        }
    }

    private Node buildShell() {
        Label kicker = new Label("EVALUATOR CONTROL PLANE");
        kicker.setFont(FontRegistry.mono(11.0, FontWeight.BOLD));
        kicker.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_PRIMARY));

        Label title = new Label("Admin Studio");
        title.setFont(FontRegistry.display(26.0, FontWeight.BOLD));
        title.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        title.setMinWidth(Region.USE_PREF_SIZE);

        tabStrip.setMaxWidth(Double.MAX_VALUE);
        VBox header = new VBox(10, new VBox(2, kicker, title), tabStrip);

        questionTabNode = buildQuestionBankTab();
        blueprintTabNode = buildBlueprintsTab();
        cutoffsTabNode = buildCompanyCutoffsTab();
        portfolioTabNode = buildPortfolioVerifierTab();
        analyticsTabNode = buildCohortAnalyticsTab();

        VBox.setVgrow(tabContent, Priority.ALWAYS);
        VBox layout = new VBox(14, header, tabContent);
        layout.setPadding(new Insets(8));
        return layout;
    }

    private Node buildQuestionBankTab() {
        qTypeFilter.getItems().setAll("ALL");
        for (QuestionType t : QuestionType.values()) {
            qTypeFilter.getItems().add(t.name());
        }
        qTypeFilter.setConverter(new StringConverter<>() {
            @Override
            public String toString(String v) {
                if (v == null || "ALL".equals(v)) {
                    return "All Question Formats";
                }
                return QuestionType.valueOf(v).displayName();
            }

            @Override
            public String fromString(String s) {
                return "ALL";
            }
        });
        qTypeFilter.setValue("ALL");

        qTopicFilter.getItems().setAll("ALL");
        for (TopicDomain d : TopicDomain.values()) {
            qTopicFilter.getItems().add(d.name());
        }
        qTopicFilter.setConverter(new StringConverter<>() {
            @Override
            public String toString(String v) {
                if (v == null || "ALL".equals(v)) {
                    return "All Topic Domains";
                }
                return TopicDomain.valueOf(v).displayName();
            }

            @Override
            public String fromString(String s) {
                return "ALL";
            }
        });
        qTopicFilter.setValue("ALL");

        TactileCopperButton filterBtn = new TactileCopperButton("Apply Filter", VectorIcons.IconId.FILTER, TactileCopperButton.Variant.SECONDARY_GLASS);
        filterBtn.setMinWidth(Region.USE_PREF_SIZE);
        filterBtn.setOnAction(e -> applyQuestionFilter());

        HBox filterBar = new HBox(10, qTypeFilter, qTopicFilter, filterBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        questionTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        questionTable.getColumns().clear();
        TableColumn<AssessmentQuestion, String> qTypeCol = col("Type", q -> q.questionType().displayName(), 110);
        qTypeCol.setMinWidth(78);
        TableColumn<AssessmentQuestion, String> qTopicCol = col("Topic", q -> q.topicDomain().displayName(), 118);
        qTopicCol.setMinWidth(82);
        TableColumn<AssessmentQuestion, String> qTierCol = col("Tier", q -> formatEnumName(q.difficultyTier().name()), 64);
        qTierCol.setMinWidth(58);
        TableColumn<AssessmentQuestion, String> qWtCol = col("Wt", q -> String.format("%.1f", q.baseWeight()), 52);
        qWtCol.setMinWidth(48);
        TableColumn<AssessmentQuestion, String> qActCol = col("Active", q -> q.active() ? "Yes" : "No", 60);
        qActCol.setMinWidth(56);
        TableColumn<AssessmentQuestion, String> qPromptCol = col("Prompt", q -> q.prompt(), 240);
        qPromptCol.setMinWidth(85);
        questionTable.getColumns().addAll(Arrays.asList(qTypeCol, qTopicCol, qTierCol, qWtCol, qActCol, qPromptCol));
        questionTable.setItems(FXCollections.observableArrayList(filteredQuestions));
        questionTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, sel) -> populateQuestionEditor(sel));

        VBox left = new VBox(10, filterBar, questionTable);
        VBox.setVgrow(questionTable, Priority.ALWAYS);
        HBox.setHgrow(left, Priority.ALWAYS);

        VBox editor = buildQuestionEditorPane();
        ScrollPane editorScroll = new ScrollPane(editor);
        editorScroll.setFitToWidth(true);
        editorScroll.setPrefWidth(455);
        editorScroll.setMinWidth(340);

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

        qTypeBox.setConverter(displayConverter(t -> t.displayName()));
        qTopicBox.setConverter(displayConverter(t -> t.displayName()));
        qDifficultyBox.setConverter(displayConverter(d -> formatEnumName(d.name())));
        qTypeBox.setMaxWidth(Double.MAX_VALUE);
        qTopicBox.setMaxWidth(Double.MAX_VALUE);
        qDifficultyBox.setMaxWidth(Double.MAX_VALUE);
        qStackField.setMaxWidth(Double.MAX_VALUE);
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
        newBtn.setMinWidth(Region.USE_PREF_SIZE);
        newBtn.setOnAction(e -> clearQuestionEditor());

        TactileCopperButton saveBtn = new TactileCopperButton("Save", VectorIcons.IconId.CHECK);
        saveBtn.setMinWidth(Region.USE_PREF_SIZE);
        saveBtn.setOnAction(e -> handleSaveQuestionFromUi());

        TactileCopperButton toggleBtn = new TactileCopperButton("Toggle Active", VectorIcons.IconId.REFRESH, TactileCopperButton.Variant.SECONDARY_GLASS);
        toggleBtn.setMinWidth(Region.USE_PREF_SIZE);
        toggleBtn.setOnAction(e -> {
            if (editingQuestionId != null) {
                toggleQuestionActive(editingQuestionId, !qActiveCheck.isSelected());
                qActiveCheck.setSelected(!qActiveCheck.isSelected());
            }
        });

        TactileCopperButton delBtn = new TactileCopperButton("Delete", VectorIcons.IconId.TRASH, TactileCopperButton.Variant.DANGER);
        delBtn.setMinWidth(Region.USE_PREF_SIZE);
        delBtn.setOnAction(e -> {
            if (editingQuestionId != null) {
                deleteQuestion(editingQuestionId);
                clearQuestionEditor();
            }
        });

        FlowPane actions = new FlowPane(8, 8, newBtn, saveBtn, toggleBtn, delBtn);
        HBox.setHgrow(qTypeBox, Priority.ALWAYS);
        HBox.setHgrow(qTopicBox, Priority.ALWAYS);
        HBox meta1 = new HBox(8, qTypeBox, qTopicBox);
        HBox.setHgrow(qDifficultyBox, Priority.ALWAYS);
        HBox.setHgrow(qStackField, Priority.ALWAYS);
        HBox meta2 = new HBox(8, qDifficultyBox, qStackField);
        VBox wBox = labeled("Weight", qWeightField);
        VBox pBox = labeled("Penalty", qPenaltyField);
        HBox.setHgrow(wBox, Priority.ALWAYS);
        HBox.setHgrow(pBox, Priority.ALWAYS);
        HBox weights = new HBox(8, wBox, pBox);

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
        blueprintTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        blueprintTable.getColumns().clear();
        TableColumn<AssessmentBlueprint, String> bpTitleCol = col("Title", b -> b.title(), 190);
        bpTitleCol.setMinWidth(90);
        TableColumn<AssessmentBlueprint, String> bpDurCol = col("Duration", b -> (b.durationSeconds() / 60) + "m", 74);
        bpDurCol.setMinWidth(66);
        TableColumn<AssessmentBlueprint, String> bpSplitCol = col("Split", b -> String.format("%.0f/%.0f%%", b.testWeightPct(), b.portfolioWeightPct()), 76);
        bpSplitCol.setMinWidth(64);
        TableColumn<AssessmentBlueprint, String> bpPriCol = col("Pass PRI", b -> String.format("%.1f", b.passingPri()), 72);
        bpPriCol.setMinWidth(64);
        TableColumn<AssessmentBlueprint, String> bpItemsCol = col("Items", b -> String.valueOf(b.questionIds().size()), 56);
        bpItemsCol.setMinWidth(48);
        TableColumn<AssessmentBlueprint, String> bpPubCol = col("Status", b -> b.published() ? "Live" : "Draft", 64);
        bpPubCol.setMinWidth(54);
        blueprintTable.getColumns().addAll(Arrays.asList(
                bpTitleCol, bpDurCol, bpSplitCol, bpPriCol, bpItemsCol, bpPubCol
        ));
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
        qChecksScroll.setPrefHeight(170);
        qChecksScroll.setMinHeight(120);
        qChecksScroll.setFitToWidth(true);

        TactileCopperButton newBtn = new TactileCopperButton("New", VectorIcons.IconId.PLUS, TactileCopperButton.Variant.GHOST);
        newBtn.setMinWidth(Region.USE_PREF_SIZE);
        newBtn.setOnAction(e -> clearBlueprintEditor(updateSplitBadge));
        TactileCopperButton saveBtn = new TactileCopperButton("Save Blueprint", VectorIcons.IconId.CHECK);
        saveBtn.setMinWidth(Region.USE_PREF_SIZE);
        saveBtn.setOnAction(e -> handleSaveBlueprintFromUi());
        TactileCopperButton delBtn = new TactileCopperButton("Delete", VectorIcons.IconId.TRASH, TactileCopperButton.Variant.DANGER);
        delBtn.setMinWidth(Region.USE_PREF_SIZE);
        delBtn.setOnAction(e -> {
            if (editingBlueprintId != null) {
                deleteBlueprint(editingBlueprintId);
                clearBlueprintEditor(updateSplitBadge);
                toastBanner.show(ToastBanner.Tone.INFO_COPPER, "Blueprint Deleted", "Blueprint removed from catalog.");
            }
        });

        FlowPane bpActions = new FlowPane(8, 8, newBtn, saveBtn, delBtn);
        VBox durBox = labeled("Duration (sec)", bpDurationField);
        VBox priBox = labeled("Passing PRI", bpPassingPriField);
        VBox testBox = labeled("Test %", bpTestWeightField);
        VBox pfBox = labeled("Portfolio %", bpPortfolioWeightField);
        VBox[] splitFields = { durBox, priBox, testBox, pfBox };
        for (VBox f : splitFields) {
            HBox.setHgrow(f, Priority.ALWAYS);
        }
        VBox editor = new VBox(10,
                labeled("Blueprint Title", bpTitleField),
                labeled("Description", bpDescArea),
                new HBox(8, durBox, priBox),
                new HBox(8, testBox, pfBox),
                bpWeightStatus,
                bpPublishedCheck,
                new Label("Assigned Questions"),
                qChecksScroll,
                bpActions
        );
        editor.getStyleClass().add("obsidian-card");

        ScrollPane editorScroll = new ScrollPane(editor);
        editorScroll.setFitToWidth(true);
        editorScroll.setPrefWidth(420);
        editorScroll.setMinWidth(350);

        HBox layout = new HBox(16, blueprintTable, editorScroll);
        return layout;
    }

    private void clearBlueprintEditor(Runnable updateSplitBadge) {
        editingBlueprintId = null;
        bpTitleField.clear();
        bpDescArea.clear();
        bpDurationField.setText("1200");
        bpTestWeightField.setText("70.0");
        bpPortfolioWeightField.setText("30.0");
        bpPassingPriField.setText("70.0");
        bpPublishedCheck.setSelected(true);
        for (CheckBox cb : bpQuestionChecks) {
            cb.setSelected(false);
        }
        if (updateSplitBadge != null) {
            updateSplitBadge.run();
        }
    }

    private void rebuildBlueprintQuestionCheckboxes() {
        java.util.Set<UUID> prevSelected = new java.util.HashSet<>();
        for (CheckBox cb : bpQuestionChecks) {
            if (cb.isSelected()) {
                prevSelected.add((UUID) cb.getUserData());
            }
        }
        bpQuestionSelectorBox.getChildren().clear();
        bpQuestionChecks.clear();
        for (AssessmentQuestion q : allQuestions) {
            CheckBox cb = new CheckBox("[" + q.topicDomain().name() + "] " + truncate(q.prompt(), 42));
            cb.setUserData(q.id());
            cb.setSelected(prevSelected.contains(q.id()));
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
            List<UUID> selectedIds = new ArrayList<>();
            for (CheckBox cb : bpQuestionChecks) {
                if (cb.isSelected()) {
                    selectedIds.add((UUID) cb.getUserData());
                }
            }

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
        companyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        companyTable.getColumns().clear();
        TableColumn<Company, String> compNameCol = col("Company", c -> c.name(), 165);
        TableColumn<Company, String> compTierCol = col("Tier", c -> formatEnumName(c.tier()), 115);
        TableColumn<Company, String> compIndCol = col("Industry", c -> c.industry(), 150);
        companyTable.getColumns().addAll(Arrays.asList(compNameCol, compTierCol, compIndCol));
        companyTable.setItems(FXCollections.observableArrayList(allCompanies));
        companyTable.getSelectionModel().selectedItemProperty().addListener((o, oldV, c) -> {
            if (c != null) {
                editingCompanyId = c.id();
                compNameField.setText(c.name());
                compTierField.setText(c.tier());
                compIndustryField.setText(c.industry());
                compCycleField.setText(c.hiringCycle());
                compOverviewField.setText(c.overview());
                roleCompanyBox.setValue(c);
            }
        });

        roleTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        roleTable.getColumns().clear();
        TableColumn<CompanyRole, String> roleTitleCol = col("Role Title", r -> r.roleTitle(), 185);
        roleTitleCol.setMinWidth(110);
        TableColumn<CompanyRole, String> rolePriCol = col("Min PRI", r -> String.format("%.1f", r.minPri()), 74);
        rolePriCol.setMinWidth(70);
        TableColumn<CompanyRole, String> roleCgpaCol = col("Min CGPA", r -> String.format("%.2f", r.minCgpa()), 86);
        roleCgpaCol.setMinWidth(82);
        TableColumn<CompanyRole, String> roleCtcCol = col("CTC", r -> r.ctcBand(), 95);
        roleCtcCol.setMinWidth(82);
        roleTable.getColumns().addAll(Arrays.asList(roleTitleCol, rolePriCol, roleCgpaCol, roleCtcCol));
        roleTable.setItems(FXCollections.observableArrayList(allRoles));
        roleTable.getSelectionModel().selectedItemProperty().addListener((o, oldV, r) -> populateRoleEditor(r));

        roleCompanyBox.setConverter(displayConverter(c -> c.name()));
        roleCompanyBox.setMaxWidth(Double.MAX_VALUE);
        roleCompanyBox.setItems(FXCollections.observableArrayList(allCompanies));
        if (!allCompanies.isEmpty()) {
            roleCompanyBox.setValue(allCompanies.get(0));
        }
        roleProjectTypeBox.setConverter(displayConverter(p -> p.displayName()));
        roleProjectTypeBox.setMaxWidth(Double.MAX_VALUE);
        roleProjectTypeBox.setValue(ProjectType.BACKEND_API);

        VBox cutoffInputs = new VBox(4);
        topicCutoffFields.clear();
        for (TopicDomain topic : TopicDomain.values()) {
            TextField tf = new TextField("65.0");
            tf.getStyleClass().add("compact-field");
            tf.setPrefWidth(74);
            topicCutoffFields.put(topic, tf);
            Label topicLbl = new Label(topic.displayName());
            topicLbl.setMinWidth(0);
            HBox row = new HBox(8, topicLbl, spacer(), tf);
            row.setAlignment(Pos.CENTER_LEFT);
            cutoffInputs.getChildren().add(row);
        }

        TactileCopperButton newCompBtn = new TactileCopperButton("New Company", VectorIcons.IconId.PLUS, TactileCopperButton.Variant.GHOST);
        newCompBtn.setMinWidth(Region.USE_PREF_SIZE);
        newCompBtn.setOnAction(e -> clearCompanyEditor());

        TactileCopperButton saveCompBtn = new TactileCopperButton("Save Company", VectorIcons.IconId.CHECK);
        saveCompBtn.setMinWidth(Region.USE_PREF_SIZE);
        saveCompBtn.setOnAction(e -> handleSaveCompanyFromUi());

        TactileCopperButton delCompBtn = new TactileCopperButton("Delete", VectorIcons.IconId.TRASH, TactileCopperButton.Variant.DANGER);
        delCompBtn.setMinWidth(Region.USE_PREF_SIZE);
        delCompBtn.setOnAction(e -> {
            if (editingCompanyId != null) {
                try {
                    if (deleteCompany(editingCompanyId)) {
                        clearCompanyEditor();
                        toastBanner.show(ToastBanner.Tone.INFO_COPPER, "Company Deleted", "Company and its roles removed.");
                    }
                } catch (Exception ex) {
                    toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Delete Failed", ex.getMessage());
                }
            }
        });

        TactileCopperButton newRoleBtn = new TactileCopperButton("New Role", VectorIcons.IconId.PLUS, TactileCopperButton.Variant.GHOST);
        newRoleBtn.setMinWidth(Region.USE_PREF_SIZE);
        newRoleBtn.setOnAction(e -> clearRoleEditor());

        TactileCopperButton saveRoleBtn = new TactileCopperButton("Save Role & Cutoffs", VectorIcons.IconId.COMPANIES);
        saveRoleBtn.setMinWidth(Region.USE_PREF_SIZE);
        saveRoleBtn.setOnAction(e -> handleSaveRoleFromUi());

        TactileCopperButton delRoleBtn = new TactileCopperButton("Delete", VectorIcons.IconId.TRASH, TactileCopperButton.Variant.DANGER);
        delRoleBtn.setMinWidth(Region.USE_PREF_SIZE);
        delRoleBtn.setOnAction(e -> {
            if (editingRoleId != null) {
                try {
                    if (deleteCompanyRole(editingRoleId)) {
                        clearRoleEditor();
                        toastBanner.show(ToastBanner.Tone.INFO_COPPER, "Role Deleted", "Company role removed from catalog.");
                    }
                } catch (Exception ex) {
                    toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Delete Failed", ex.getMessage());
                }
            }
        });

        FlowPane compActions = new FlowPane(8, 8, newCompBtn, saveCompBtn, delCompBtn);
        FlowPane roleActions = new FlowPane(8, 8, newRoleBtn, saveRoleBtn, delRoleBtn);

        HBox compMeta = equalWidthRow(8, labeled("Tier", compTierField), labeled("Cycle", compCycleField));
        VBox compEditor = new VBox(8,
                labeled("Company Name", compNameField),
                compMeta,
                labeled("Industry", compIndustryField),
                labeled("Overview", compOverviewField),
                compActions
        );
        compEditor.getStyleClass().add("obsidian-card");

        HBox rolePriCgpaRow = equalWidthRow(8, labeled("Min PRI", roleMinPriField), labeled("Min CGPA", roleMinCgpaField));
        HBox roleTypeCtcRow = equalWidthRow(8, labeled("Project Type", roleProjectTypeBox), labeled("CTC Band", roleCtcField));
        VBox roleEditor = new VBox(8,
                labeled("Target Company", roleCompanyBox),
                labeled("Role Title", roleTitleField),
                rolePriCgpaRow,
                roleTypeCtcRow,
                labeled("Required Stack", roleStackField),
                labeled("Recommended Courses", roleCoursesField),
                new Label("Per-Topic Minimum Accuracy (%)"),
                cutoffInputs,
                roleActions
        );
        roleEditor.getStyleClass().add("obsidian-card");

        VBox tablesCol = new VBox(12, companyTable, roleTable);
        VBox.setVgrow(companyTable, Priority.ALWAYS);
        VBox.setVgrow(roleTable, Priority.ALWAYS);
        HBox.setHgrow(tablesCol, Priority.ALWAYS);

        ScrollPane rightScroll = new ScrollPane(new VBox(12, compEditor, roleEditor));
        rightScroll.setFitToWidth(true);
        rightScroll.setPrefWidth(430);
        rightScroll.setMinWidth(355);

        return new HBox(16, tablesCol, rightScroll);
    }

    private void clearCompanyEditor() {
        editingCompanyId = null;
        compNameField.clear();
        compTierField.setText("TIER_1_PRODUCT");
        compIndustryField.setText("Cloud & Systems");
        compCycleField.setText("2026");
        compOverviewField.clear();
    }

    private void clearRoleEditor() {
        editingRoleId = null;
        roleTitleField.clear();
        roleMinPriField.setText("72.0");
        roleMinCgpaField.setText("7.5");
        roleProjectTypeBox.setValue(ProjectType.BACKEND_API);
        roleStackField.setText("Java, PostgreSQL");
        roleCtcField.setText("16-22 LPA");
        roleCoursesField.clear();
        for (TextField tf : topicCutoffFields.values()) {
            tf.setText("65.0");
        }
    }

    private void populateRoleEditor(CompanyRole role) {
        if (role == null) {
            return;
        }
        editingRoleId = role.id();
        for (Company c : allCompanies) {
            if (c.id().equals(role.companyId())) {
                roleCompanyBox.setValue(c);
                break;
            }
        }
        roleTitleField.setText(role.roleTitle());
        roleMinPriField.setText(String.valueOf(role.minPri()));
        roleMinCgpaField.setText(String.valueOf(role.minCgpa()));
        roleProjectTypeBox.setValue(role.preferredProjectType());
        roleStackField.setText(role.requiredStack());
        roleCtcField.setText(role.ctcBand());
        roleCoursesField.setText(role.recommendedCourses());
        for (TopicDomain d : TopicDomain.values()) {
            double pct = 0.0;
            for (RoleTopicCutoff tc : role.topicCutoffs()) {
                if (tc.topicDomain() == d) {
                    pct = tc.minTopicPct();
                    break;
                }
            }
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
        portfolioTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        portfolioTable.getColumns().clear();
        TableColumn<PortfolioArtifact, String> pfTitleCol = col("Project Title", p -> p.title(), 195);
        pfTitleCol.setMinWidth(140);
        portfolioTable.getColumns().addAll(Arrays.asList(
                pfTitleCol,
                col("Type", p -> p.projectType().displayName(), 115),
                col("Tech Stack", p -> p.techStack(), 150),
                col("Score", p -> String.format("%.1f", p.computedScore()), 62),
                col("Verified", p -> p.verifiedByEvaluator() ? "Verified" : "Pending", 78)
        ));
        portfolioTable.setItems(FXCollections.observableArrayList(allArtifacts));
        portfolioTable.getSelectionModel().selectedItemProperty().addListener((o, oldV, art) ->
                updatePortfolioVerifierSelection(art));
        HBox.setHgrow(portfolioTable, Priority.ALWAYS);

        pfDetailTitle.setFont(FontRegistry.display(18.0, FontWeight.SEMI_BOLD));
        pfDetailTitle.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        pfDetailTitle.setWrapText(true);
        pfDetailLinks.setFont(FontRegistry.mono(11.5, FontWeight.NORMAL));
        pfDetailLinks.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_HIGHLIGHT));
        pfDetailLinks.setWrapText(true);
        pfDetailEvidence.setFont(FontRegistry.ui(12.5, FontWeight.NORMAL));
        pfDetailEvidence.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));
        pfDetailEvidence.setWrapText(true);

        pfVerifyBtn.setMinWidth(Region.USE_PREF_SIZE);
        pfVerifyBtn.setDisable(selectedArtifact == null);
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

        ScrollPane detailScroll = new ScrollPane(detailCard);
        detailScroll.setFitToWidth(true);
        detailScroll.setPrefWidth(390);
        detailScroll.setMinWidth(320);

        if (!allArtifacts.isEmpty() && portfolioTable.getSelectionModel().getSelectedItem() == null) {
            portfolioTable.getSelectionModel().selectFirst();
        }
        return new HBox(16, portfolioTable, detailScroll);
    }

    private void updatePortfolioVerifierSelection(PortfolioArtifact art) {
        this.selectedArtifact = art;
        if (art == null) {
            pfDetailTitle.setText("Select a portfolio artifact");
            pfDetailLinks.setText("");
            pfDetailEvidence.setText("Choose any submitted repository from the list to inspect proof evidence and toggle verification.");
            pfVerifyBtn.setText("Toggle Verified");
            pfVerifyBtn.setDisable(true);
            return;
        }
        pfDetailTitle.setText(art.title() + " (" + art.projectType().displayName() + ")");
        pfDetailLinks.setText(String.format(
                java.util.Locale.ROOT,
                "Complexity %d/10  |  Score %.1f%%  |  %s\nRepo: %s%s",
                art.complexityScore(),
                art.computedScore(),
                art.verifiedByEvaluator() ? "VERIFIED" : "PENDING VERIFICATION",
                art.repoUrl(),
                (art.liveDemoUrl() != null && !art.liveDemoUrl().isBlank()) ? "  |  Demo: " + art.liveDemoUrl() : ""
        ));
        pfDetailEvidence.setText("Evidence: " + art.proofEvidence()
                + "\nStack: " + art.techStack()
                + "\nSummary: " + art.summary());
        pfVerifyBtn.setText(art.verifiedByEvaluator() ? "Revoke Verification" : "Verify Artifact");
        pfVerifyBtn.setDisable(false);
    }

    private Node buildCohortAnalyticsTab() {
        List<String> batchOptions = new ArrayList<>();
        batchOptions.add("ALL");
        batchOptions.addAll(adminService.listDistinctBatches());
        updatingAnalyticsBatches = true;
        try {
            analyticsBatchBox.getItems().setAll(batchOptions);
            analyticsBatchBox.setConverter(new StringConverter<>() {
                @Override
                public String toString(String v) {
                    return (v == null || "ALL".equals(v)) ? "All Batches" : v;
                }

                @Override
                public String fromString(String s) {
                    return "ALL";
                }
            });
            analyticsBatchBox.setValue("ALL");
        } finally {
            updatingAnalyticsBatches = false;
        }
        analyticsBatchBox.setOnAction(e -> {
            if (!updatingAnalyticsBatches) {
                renderAnalyticsPanel();
            }
        });

        renderAnalyticsPanel();
        ScrollPane scroll = new ScrollPane(analyticsPanel);
        scroll.setFitToWidth(true);

        HBox filterBar = new HBox(10, new Label("Batch Filter:"), analyticsBatchBox);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        VBox wrapper = new VBox(12, filterBar, scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return wrapper;
    }

    private void renderAnalyticsPanel() {
        disposeAnalyticsNodes();
        String batch = "ALL".equals(analyticsBatchBox.getValue()) ? null : analyticsBatchBox.getValue();
        cohortSummary = adminService.getCohortAnalyticsSummary(batch);

        MetricGaugeCard candidatesCard = new MetricGaugeCard("Evaluated Candidates", VectorIcons.IconId.USER);
        candidatesCard.setReducedMotion(reducedMotion);
        candidatesCard.setIntegerMetric(cohortSummary.candidateCount(), Math.max(1, cohortSummary.candidateCount()), "",
                batch == null ? "All Batches" : batch, MetricGaugeCard.Tone.COPPER);

        MetricGaugeCard avgPriCard = new MetricGaugeCard("Batch Average PRI", VectorIcons.IconId.LEADERBOARD);
        avgPriCard.setReducedMotion(reducedMotion);
        avgPriCard.setMetric(cohortSummary.averagePri(), 100.0, "", "Mean Placement Readiness Index",
                cohortSummary.averagePri() >= 70.0 ? MetricGaugeCard.Tone.EMERALD : MetricGaugeCard.Tone.AMBER);

        analyticsCards.add(candidatesCard);
        analyticsCards.add(avgPriCard);

        candidatesCard.setPrefWidth(0);
        avgPriCard.setPrefWidth(0);
        HBox kpis = new HBox(14, candidatesCard, avgPriCard);
        HBox.setHgrow(candidatesCard, Priority.ALWAYS);
        HBox.setHgrow(avgPriCard, Priority.ALWAYS);

        FlowPane bandsRow = new FlowPane(10, 8);
        for (ReadinessBand band : ReadinessBand.values()) {
            Integer countValue = cohortSummary.bandDistribution().get(band);
            int count = countValue != null ? countValue : 0;
            Label pill = new Label(band.displayName() + ": " + count);
            pill.setMinWidth(Region.USE_PREF_SIZE);
            String bandClass;
            switch (band) {
                case ELITE_READY:
                    bandClass = "badge-emerald";
                    break;
                case PLACEMENT_READY:
                    bandClass = "badge-copper";
                    break;
                case DEVELOPING:
                    bandClass = "badge-amber";
                    break;
                case NEEDS_INTERVENTION:
                default:
                    bandClass = "badge-crimson";
                    break;
            }
            pill.getStyleClass().add(bandClass);
            bandsRow.getChildren().add(pill);
        }

        TableView<CohortTopicWeakness> heatmapTable = new TableView<>();
        heatmapTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<CohortTopicWeakness, String> topicCol = col("Topic Domain", w -> w.topicDomain().displayName(), 215);
        topicCol.setMinWidth(180);
        heatmapTable.getColumns().addAll(Arrays.asList(
                col("Batch", w -> w.batchCode(), 88),
                topicCol,
                col("Samples", w -> String.valueOf(w.sampleCount()), 72),
                col("Avg Accuracy", w -> String.format("%.1f%%", w.avgAccuracyPct()), 102),
                col("Weaknesses", w -> String.valueOf(w.weaknessCount()), 88)
        ));
        TableColumn<CohortTopicWeakness, Number> barCol = new TableColumn<>("Mastery Heat");
        barCol.setPrefWidth(160);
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
                    bar.setPrefWidth(140);
                    bar.getStyleClass().removeAll("timer-normal", "timer-warning", "timer-critical");
                    bar.getStyleClass().add(pct >= 75.0 ? "timer-normal" : (pct >= 50.0 ? "timer-warning" : "timer-critical"));
                    setGraphic(bar);
                }
            }
        });
        heatmapTable.getColumns().add(barCol);
        heatmapTable.setItems(FXCollections.observableArrayList(cohortSummary.topicHeatmap()));
        heatmapTable.setPrefHeight(280);

        analyticsHeatmapGlass = new RefractiveGlassPane(backdrop, ObsidianCopperTokens.RADIUS_CARD);
        analyticsHeatmapGlass.setReducedMotion(reducedMotion);
        Label heatTitle = new Label("Cohort Topic Weakness Heatmap");
        heatTitle.getStyleClass().add("card-title");
        VBox inner = new VBox(10, heatTitle, heatmapTable);
        inner.setPadding(new Insets(14));
        analyticsHeatmapGlass.setContent(inner);
        if (!reducedMotion) {
            analyticsHeatmapGlass.start();
        }

        analyticsPanel.getChildren().setAll(kpis, bandsRow, analyticsHeatmapGlass);
    }

    private interface ValueExtractor<T> {
        String extract(T value);
    }

    private static <T> StringConverter<T> displayConverter(ValueExtractor<T> labeler) {
        return new StringConverter<>() {
            @Override
            public String toString(T value) {
                return value == null ? "" : labeler.extract(value);
            }

            @Override
            public T fromString(String s) {
                return null;
            }
        };
    }

    private static String formatEnumName(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String[] parts = raw.toLowerCase(java.util.Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }

    private static HBox equalWidthRow(double spacing, Node left, Node right) {
        HBox row = new HBox(spacing, left, right);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        return row;
    }

    private static <T> TableColumn<T, String> col(String title, ValueExtractor<T> mapper, double width) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(data -> new SimpleStringProperty(mapper.extract(data.getValue())));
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
            this.labelField.getStyleClass().add("compact-field");
            this.labelField.setAlignment(Pos.CENTER);
            this.labelField.setPrefWidth(36);
            this.labelField.setMinWidth(36);
            this.textField.getStyleClass().add("compact-field");
            this.textField.setPromptText("Option " + defaultLabel);
            this.textField.setMinWidth(90);
            HBox.setHgrow(textField, Priority.ALWAYS);
            this.weightField.getStyleClass().add("compact-field");
            this.weightField.setPrefWidth(48);
            this.weightField.setMinWidth(48);
            this.traitBox.getItems().add("");
            for (TraitAxis axis : TraitAxis.values()) {
                this.traitBox.getItems().add(axis.name());
            }
            this.traitBox.setConverter(displayConverter(s -> s == null || s.isBlank()
                    ? "No Trait" : TraitAxis.valueOf(s).displayName()));
            this.traitBox.setValue("");
            this.traitBox.setPrefWidth(104);
            this.traitBox.setMinWidth(90);
            this.optimalCheck.getStyleClass().add("compact-check");
            this.optimalCheck.setMinWidth(Region.USE_PREF_SIZE);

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
