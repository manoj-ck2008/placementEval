package com.agrelius.placementeval.ui.history;

import com.agrelius.placementeval.concurrency.AutosaveSnapshot;
import com.agrelius.placementeval.domain.Attempt;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.io.HtmlCsvReportExporter;
import com.agrelius.placementeval.io.OfflineSnapshotStore;
import com.agrelius.placementeval.io.PdfReportExporter;
import com.agrelius.placementeval.io.ReportExportBundle;
import com.agrelius.placementeval.io.ReportExporter;
import com.agrelius.placementeval.persistence.CompanyRoleMatch;
import com.agrelius.placementeval.persistence.LeaderboardEntry;
import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import com.agrelius.placementeval.scoring.ReviewEntry;
import com.agrelius.placementeval.service.AssessmentExecutionService;
import com.agrelius.placementeval.service.CareerAndPortfolioService;
import com.agrelius.placementeval.ui.components.MetricGaugeCard;
import com.agrelius.placementeval.ui.components.TactileCopperButton;
import com.agrelius.placementeval.ui.components.ToastBanner;
import com.agrelius.placementeval.ui.shader.AmbientObsidianBackdrop;
import com.agrelius.placementeval.ui.shader.RefractiveGlassPane;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TreeMap;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;

/**
 * Attempt History & Standardized Report Export view backed by TreeMap<Instant, Attempt>,
 * PDF/HTML/CSV buffered stream exporters, and binary OfflineSnapshotStore roundtrips.
 */
public final class AttemptHistoryView extends VBox {

    public interface ReviewListener {
        void onOpenReview(PlacementReadinessReport report);
    }

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private static final Path DEFAULT_EXPORTS_DIR = Path.of("exports");

    private final AssessmentExecutionService executionService;
    private final CareerAndPortfolioService careerService;
    private final PdfReportExporter pdfExporter = new PdfReportExporter();
    private final HtmlCsvReportExporter htmlExporter = new HtmlCsvReportExporter(HtmlCsvReportExporter.OutputFormat.HTML);
    private final HtmlCsvReportExporter csvExporter = new HtmlCsvReportExporter(HtmlCsvReportExporter.OutputFormat.CSV);
    private final OfflineSnapshotStore snapshotStore = new OfflineSnapshotStore();

    private final TableView<Attempt> historyTable = new TableView<>();
    private final RefractiveGlassPane detailGlassPane;
    private final MetricGaugeCard priGaugeCard = new MetricGaugeCard("Attempt Composite PRI", VectorIcons.IconId.HISTORY);
    private final Label selectedMetaLabel = new Label("Select an attempt from the chronological timeline.");
    private final Label snapshotStatusLabel = new Label("No offline snapshot loaded.");
    private final ToastBanner toastBanner = new ToastBanner();

    private final TactileCopperButton openReviewBtn =
            new TactileCopperButton("Open in Solution Review", VectorIcons.IconId.REVIEW, TactileCopperButton.Variant.PRIMARY_COPPER);
    private final TactileCopperButton exportPdfBtn =
            new TactileCopperButton("Export PDF", VectorIcons.IconId.EXPORT, TactileCopperButton.Variant.SECONDARY_GLASS);
    private final TactileCopperButton exportHtmlBtn =
            new TactileCopperButton("Export HTML", VectorIcons.IconId.CODE, TactileCopperButton.Variant.SECONDARY_GLASS);
    private final TactileCopperButton exportCsvBtn =
            new TactileCopperButton("Export CSV", VectorIcons.IconId.EXPORT, TactileCopperButton.Variant.SECONDARY_GLASS);
    private final TactileCopperButton saveSnapshotBtn =
            new TactileCopperButton("Save Snapshot", VectorIcons.IconId.LOCK, TactileCopperButton.Variant.GHOST);
    private final TactileCopperButton loadSnapshotBtn =
            new TactileCopperButton("Load Snapshot", VectorIcons.IconId.REFRESH, TactileCopperButton.Variant.GHOST);

    private UserProfile activeCandidate;
    private TreeMap<Instant, Attempt> timeline = new TreeMap<>();
    private Attempt selectedAttempt;
    private ReviewListener onOpenSolutionReview;

    public AttemptHistoryView(
            AssessmentExecutionService executionService,
            CareerAndPortfolioService careerService
    ) {
        this(executionService, careerService, null);
    }

    public AttemptHistoryView(
            AssessmentExecutionService executionService,
            CareerAndPortfolioService careerService,
            AmbientObsidianBackdrop backdrop
    ) {
        super(16);
        this.executionService = Objects.requireNonNull(executionService, "executionService must not be null");
        this.careerService = Objects.requireNonNull(careerService, "careerService must not be null");
        setPadding(new Insets(20));

        Label title = new Label("Attempt History & Export Studio");
        title.getStyleClass().add("display-title");
        title.setFont(FontRegistry.display(26.0, FontWeight.BOLD));

        Label subtitle = new Label("Chronological TreeMap timeline with OpenPDF, HTML, CSV, and binary offline snapshot pipelines");
        subtitle.getStyleClass().add("ui-muted");

        configureTable();
        VBox.setVgrow(historyTable, Priority.ALWAYS);

        VBox detailBox = buildDetailPanel();
        this.detailGlassPane = new RefractiveGlassPane(backdrop, ObsidianCopperTokens.RADIUS_CARD);
        this.detailGlassPane.setContent(detailBox);

        getChildren().addAll(new VBox(4, title, subtitle), toastBanner, historyTable, detailGlassPane);
    }

    public void loadForUser(UserProfile candidate) {
        this.activeCandidate = Objects.requireNonNull(candidate, "candidate must not be null");
        this.timeline = executionService.getChronologicalAttemptHistory(candidate.id());
        List<Attempt> descending = new ArrayList<>(timeline.descendingMap().values());
        historyTable.getItems().setAll(descending);
        if (!descending.isEmpty()) {
            historyTable.getSelectionModel().select(0);
            selectAttempt(descending.get(0));
        } else {
            selectedAttempt = null;
            selectedMetaLabel.setText("No assessment attempts recorded yet.");
        }
    }

    public void setOnOpenSolutionReview(ReviewListener onOpenSolutionReview) {
        this.onOpenSolutionReview = onOpenSolutionReview;
    }

    public TreeMap<Instant, Attempt> historyTimeline() {
        return new TreeMap<>(timeline);
    }

    public Attempt selectedAttempt() {
        return selectedAttempt;
    }

    public String toastMessage() {
        return toastBanner.isShowing() ? toastBanner.titleText() : "";
    }

    public Path exportSelectedAttempt(ReportExporter exporter, Path explicitTarget) throws IOException {
        Objects.requireNonNull(exporter, "exporter must not be null");
        if (activeCandidate == null || selectedAttempt == null) {
            throw new IllegalStateException("Select an attempt before exporting.");
        }
        ReportExportBundle bundle = buildExportBundle(selectedAttempt);
        Path target = explicitTarget != null ? explicitTarget : DEFAULT_EXPORTS_DIR.resolve(exporter.suggestFileName(bundle));
        exporter.export(bundle, target);
        toastBanner.show(
                ToastBanner.Tone.SUCCESS_EMERALD,
                exporter.formatName() + " Export Complete",
                "Saved report to " + target.toAbsolutePath()
        );
        return target;
    }

    public Path saveSelectedSnapshot(Path explicitTarget) throws IOException {
        if (activeCandidate == null || selectedAttempt == null) {
            throw new IllegalStateException("Select an attempt before saving snapshot.");
        }
        List<AttemptResponse> responses = new ArrayList<>();
        PlacementReadinessReport reconstructed = executionService.reconstructReport(selectedAttempt.id());
        if (reconstructed != null) {
            for (ReviewEntry entry : reconstructed.reviewEntries()) {
                responses.add(new AttemptResponse(
                        java.util.UUID.randomUUID(),
                        selectedAttempt.id(),
                        entry.questionId(),
                        null,
                        entry.candidateAnswerDisplay(),
                        entry.earnedWeight(),
                        entry.maxWeight(),
                        entry.timeSpentSeconds(),
                        entry.flagged()
                ));
            }
        }

        AutosaveSnapshot snapshot = new AutosaveSnapshot(
                selectedAttempt.id(),
                activeCandidate.id(),
                selectedAttempt.blueprintId(),
                selectedAttempt.elapsedSeconds(),
                responses,
                Instant.now()
        );
        Path target = explicitTarget != null
                ? explicitTarget
                : DEFAULT_EXPORTS_DIR.resolve("snapshot-" + selectedAttempt.id().toString().substring(0, 8) + ".mpe");
        snapshotStore.writeSnapshot(target, snapshot);
        snapshotStatusLabel.setText("Saved binary snapshot: " + target.getFileName() + " (" + responses.size() + " items)");
        toastBanner.show(ToastBanner.Tone.INFO_COPPER, "Offline Snapshot Saved", target.toAbsolutePath().toString());
        return target;
    }

    public AutosaveSnapshot loadSnapshot(Path sourcePath) throws IOException {
        Objects.requireNonNull(sourcePath, "sourcePath must not be null");
        AutosaveSnapshot snapshot = snapshotStore.readSnapshot(sourcePath);
        snapshotStatusLabel.setText(String.format(
                Locale.ROOT,
                "Loaded snapshot for attempt %s (%d responses, elapsed %ds)",
                snapshot.attemptId().toString().substring(0, 8),
                snapshot.responses().size(),
                snapshot.elapsedSeconds()
        ));
        toastBanner.show(ToastBanner.Tone.SUCCESS_EMERALD, "Snapshot Loaded",
                snapshot.responses().size() + " responses restored from " + sourcePath.getFileName());
        return snapshot;
    }

    public void startVisuals() {
        detailGlassPane.start();
    }

    public void setReducedMotion(boolean reducedMotion) {
        detailGlassPane.setReducedMotion(reducedMotion);
        priGaugeCard.setReducedMotion(reducedMotion);
        toastBanner.setReducedMotion(reducedMotion);
        openReviewBtn.setReducedMotion(reducedMotion);
        exportPdfBtn.setReducedMotion(reducedMotion);
        exportHtmlBtn.setReducedMotion(reducedMotion);
        exportCsvBtn.setReducedMotion(reducedMotion);
        saveSnapshotBtn.setReducedMotion(reducedMotion);
        loadSnapshotBtn.setReducedMotion(reducedMotion);
    }

    public void dispose() {
        detailGlassPane.dispose();
        priGaugeCard.dispose();
        toastBanner.dispose();
        openReviewBtn.dispose();
        exportPdfBtn.dispose();
        exportHtmlBtn.dispose();
        exportCsvBtn.dispose();
        saveSnapshotBtn.dispose();
        loadSnapshotBtn.dispose();
    }

    private void configureTable() {
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        historyTable.setPrefHeight(240);

        TableColumn<Attempt, String> tsCol = new TableColumn<>("Submitted At");
        tsCol.setCellValueFactory(c -> {
            Instant ts = c.getValue().submittedAt() != null ? c.getValue().submittedAt() : c.getValue().startedAt();
            return new ReadOnlyStringWrapper(DATE_FORMATTER.format(ts));
        });

        TableColumn<Attempt, String> modeCol = new TableColumn<>("Submission");
        modeCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().autoSubmitted() ? "Auto-Submitted" : "Manual Submit"));

        TableColumn<Attempt, String> elapsedCol = new TableColumn<>("Elapsed");
        elapsedCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(formatDuration(c.getValue().elapsedSeconds())));

        TableColumn<Attempt, String> testCol = new TableColumn<>("Test %");
        testCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                String.format(Locale.ROOT, "%.1f%%", c.getValue().testScorePct())));

        TableColumn<Attempt, String> pfCol = new TableColumn<>("Portfolio %");
        pfCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                String.format(Locale.ROOT, "%.1f%%", c.getValue().portfolioScorePct())));

        TableColumn<Attempt, String> priCol = new TableColumn<>("Composite PRI");
        priCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                String.format(Locale.ROOT, "%.2f", c.getValue().compositePri())));

        TableColumn<Attempt, String> bandCol = new TableColumn<>("Readiness Band");
        bandCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().readinessBand().displayName()));

        historyTable.getColumns().addAll(Arrays.asList(tsCol, modeCol, elapsedCol, testCol, pfCol, priCol, bandCol));
        historyTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                selectAttempt(newV);
            }
        });
    }

    private VBox buildDetailPanel() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(16));

        priGaugeCard.setPrefWidth(290);
        selectedMetaLabel.setFont(FontRegistry.mono(12.5, FontWeight.NORMAL));
        selectedMetaLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        selectedMetaLabel.setWrapText(true);

        snapshotStatusLabel.getStyleClass().add("ui-muted");
        snapshotStatusLabel.setWrapText(true);

        openReviewBtn.setOnAction(e -> handleOpenReview());
        exportPdfBtn.setOnAction(e -> handleExportWithChooser(pdfExporter));
        exportHtmlBtn.setOnAction(e -> handleExportWithChooser(htmlExporter));
        exportCsvBtn.setOnAction(e -> handleExportWithChooser(csvExporter));
        saveSnapshotBtn.setOnAction(e -> handleSaveSnapshotWithChooser());
        loadSnapshotBtn.setOnAction(e -> handleLoadSnapshotWithChooser());

        FlowPane actions = new FlowPane(10, 10,
                openReviewBtn, exportPdfBtn, exportHtmlBtn, exportCsvBtn, saveSnapshotBtn, loadSnapshotBtn);

        VBox rightMeta = new VBox(10, selectedMetaLabel, snapshotStatusLabel, actions);
        HBox.setHgrow(rightMeta, Priority.ALWAYS);

        HBox row = new HBox(16, priGaugeCard, rightMeta);
        row.setAlignment(Pos.CENTER_LEFT);
        box.getChildren().add(row);
        return box;
    }

    private void selectAttempt(Attempt attempt) {
        this.selectedAttempt = attempt;
        MetricGaugeCard.Tone tone;
        switch (attempt.readinessBand()) {
            case ELITE_READY:
                tone = MetricGaugeCard.Tone.EMERALD;
                break;
            case PLACEMENT_READY:
                tone = MetricGaugeCard.Tone.COPPER;
                break;
            case DEVELOPING:
                tone = MetricGaugeCard.Tone.AMBER;
                break;
            case NEEDS_INTERVENTION:
            default:
                tone = MetricGaugeCard.Tone.CRIMSON;
                break;
        }
        priGaugeCard.setMetric(attempt.compositePri(), 100.0, "", attempt.readinessBand().displayName(), tone);
        String rawId = attempt.id().toString();
        String shortAttemptId = rawId.substring(0, 4) + ".." + rawId.substring(rawId.length() - 4);
        selectedMetaLabel.setText(String.format(
                Locale.ROOT,
                "Attempt #%s  |  Test %.1f%%  |  Portfolio %.1f%%  |  Elapsed %s",
                shortAttemptId,
                attempt.testScorePct(),
                attempt.portfolioScorePct(),
                formatDuration(attempt.elapsedSeconds())
        ));
    }

    private void handleOpenReview() {
        if (selectedAttempt == null) {
            toastBanner.show(ToastBanner.Tone.WARNING_AMBER, "No Attempt Selected", "Select an attempt row first.");
            return;
        }
        PlacementReadinessReport report = executionService.reconstructReport(selectedAttempt.id());
        if (report == null) {
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Report Unavailable", "Could not reconstruct attempt report.");
            return;
        }
        if (onOpenSolutionReview != null) {
            onOpenSolutionReview.onOpenReview(report);
        }
    }

    private void handleExportWithChooser(ReportExporter exporter) {
        if (activeCandidate == null || selectedAttempt == null) {
            toastBanner.show(ToastBanner.Tone.WARNING_AMBER, "No Attempt Selected", "Select an attempt before exporting.");
            return;
        }
        try {
            ReportExportBundle bundle = buildExportBundle(selectedAttempt);
            Path target = chooseSavePath(
                    "Export " + exporter.formatName() + " Readiness Report",
                    exporter.suggestFileName(bundle),
                    "*." + exporter.fileExtension()
            );
            if (target != null) {
                exportSelectedAttempt(exporter, target);
            }
        } catch (IOException ex) {
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Export Failed", ex.getMessage());
        } catch (RuntimeException ex) {
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Export Failed", ex.getMessage());
        }
    }

    private void handleSaveSnapshotWithChooser() {
        if (activeCandidate == null || selectedAttempt == null) {
            toastBanner.show(ToastBanner.Tone.WARNING_AMBER, "No Attempt Selected", "Select an attempt first.");
            return;
        }
        try {
            Path target = chooseSavePath(
                    "Save Offline Attempt Snapshot",
                    "snapshot-" + selectedAttempt.id().toString().substring(0, 8) + ".mpe",
                    "*.mpe"
            );
            if (target != null) {
                saveSelectedSnapshot(target);
            }
        } catch (IOException ex) {
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Snapshot Save Failed", ex.getMessage());
        } catch (RuntimeException ex) {
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Snapshot Save Failed", ex.getMessage());
        }
    }

    private void handleLoadSnapshotWithChooser() {
        try {
            Path source = null;
            if (getScene() != null && getScene().getWindow() != null) {
                FileChooser chooser = new FileChooser();
                chooser.setTitle("Load Offline Attempt Snapshot");
                chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Meridian Snapshot (*.mpe)", "*.mpe"));
                if (Files.isDirectory(DEFAULT_EXPORTS_DIR)) {
                    chooser.setInitialDirectory(DEFAULT_EXPORTS_DIR.toFile());
                }
                File file = chooser.showOpenDialog(getScene().getWindow());
                if (file != null) {
                    source = file.toPath();
                }
            }
            if (source != null) {
                loadSnapshot(source);
            }
        } catch (IOException ex) {
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Snapshot Load Failed", ex.getMessage());
        } catch (RuntimeException ex) {
            toastBanner.show(ToastBanner.Tone.ERROR_CRIMSON, "Snapshot Load Failed", ex.getMessage());
        }
    }

    private Path chooseSavePath(String title, String defaultFileName, String extensionGlob) {
        if (getScene() != null && getScene().getWindow() != null) {
            FileChooser chooser = new FileChooser();
            chooser.setTitle(title);
            chooser.setInitialFileName(defaultFileName);
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(extensionGlob, extensionGlob));
            File selected = chooser.showSaveDialog(getScene().getWindow());
            return selected != null ? selected.toPath() : null;
        }
        return DEFAULT_EXPORTS_DIR.resolve(defaultFileName);
    }

    private ReportExportBundle buildExportBundle(Attempt attempt) {
        PlacementReadinessReport report = executionService.reconstructReport(attempt.id());
        if (report == null) {
            throw new IllegalStateException("Report not found for attempt " + attempt.id());
        }
        List<PortfolioArtifact> portfolio = careerService.listPortfolioArtifacts(activeCandidate.id());
        CareerAndPortfolioService.CompanyEligibilityDashboard companies =
                careerService.evaluateCompanyMatches(activeCandidate.id(), attempt.id());
        List<CompanyRoleMatch> companyMatches = new ArrayList<>();
        for (CareerAndPortfolioService.CompanyRecommendation rec : companies.eligibleNow()) {
            companyMatches.add(rec.match());
        }
        for (CareerAndPortfolioService.CompanyRecommendation rec : companies.withinReach()) {
            companyMatches.add(rec.match());
        }
        for (CareerAndPortfolioService.CompanyRecommendation rec : companies.targetRoadmap()) {
            companyMatches.add(rec.match());
        }
        List<LeaderboardEntry> leaderboard = new ArrayList<>(careerService.getBatchLeaderboard(activeCandidate.batchCode()));
        return new ReportExportBundle(activeCandidate, report, portfolio, companyMatches, leaderboard);
    }

    private static String formatDuration(int seconds) {
        int mins = Math.max(0, seconds) / 60;
        int secs = Math.max(0, seconds) % 60;
        return String.format(Locale.ROOT, "%02d:%02d", mins, secs);
    }
}
