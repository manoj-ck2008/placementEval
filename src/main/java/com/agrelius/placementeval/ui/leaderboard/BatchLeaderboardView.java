package com.agrelius.placementeval.ui.leaderboard;

import com.agrelius.placementeval.persistence.LeaderboardEntry;
import com.agrelius.placementeval.service.CareerAndPortfolioService;
import com.agrelius.placementeval.ui.components.TactileCopperButton;
import com.agrelius.placementeval.ui.shader.AmbientObsidianBackdrop;
import com.agrelius.placementeval.ui.shader.RefractiveGlassPane;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TreeSet;
import java.util.UUID;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

/**
 * Batch Leaderboard view displaying DENSE_RANK SQL rankings, Top 3 podium cards,
 * and an Obsidian Copper TableView highlighting the signed-in Candidate row.
 */
public final class BatchLeaderboardView extends VBox {

    public static final String ALL_BATCHES = "ALL";

    private final CareerAndPortfolioService careerService;
    private final AmbientObsidianBackdrop backdrop;
    private final ComboBox<String> batchFilterBox = new ComboBox<>();
    private final TactileCopperButton refreshButton =
            new TactileCopperButton("Refresh", VectorIcons.IconId.REFRESH, TactileCopperButton.Variant.SECONDARY_GLASS);
    private final HBox podiumRow = new HBox(14);
    private final TableView<LeaderboardEntry> tableView = new TableView<>();

    private UUID activeUserId;
    private List<LeaderboardEntry> displayedEntries = Collections.emptyList();
    private final List<RefractiveGlassPane> podiumGlassPanes = new ArrayList<>();
    private boolean updatingFilterItems = false;
    private boolean reducedMotion = false;

    public BatchLeaderboardView(CareerAndPortfolioService careerService) {
        this(careerService, null);
    }

    public BatchLeaderboardView(CareerAndPortfolioService careerService, AmbientObsidianBackdrop backdrop) {
        super(16);
        this.careerService = Objects.requireNonNull(careerService, "careerService must not be null");
        this.backdrop = backdrop;
        setPadding(new Insets(20));

        Label title = new Label("Batch Placement Leaderboard");
        title.getStyleClass().add("display-title");
        title.setFont(FontRegistry.display(26.0, FontWeight.BOLD));

        Label subtitle = new Label("Live DENSE_RANK() standing by Placement Readiness Index, Test %, and CGPA");
        subtitle.getStyleClass().add("ui-muted");

        VBox titleBox = new VBox(4, title, subtitle);

        batchFilterBox.getItems().setAll(ALL_BATCHES);
        batchFilterBox.setValue(ALL_BATCHES);
        batchFilterBox.setPrefWidth(160);
        batchFilterBox.setOnAction(e -> {
            if (!updatingFilterItems) {
                filterByBatch(batchFilterBox.getValue());
            }
        });

        refreshButton.setOnAction(e -> filterByBatch(batchFilterBox.getValue()));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox filterBar = new HBox(10, titleBox, spacer, new Label("Batch:"), batchFilterBox, refreshButton);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        configureTable();
        VBox.setVgrow(tableView, Priority.ALWAYS);

        getChildren().addAll(filterBar, podiumRow, tableView);
    }

    public void loadLeaderboard(UUID activeUserId, String initialBatchCode) {
        this.activeUserId = activeUserId;
        TreeSet<LeaderboardEntry> allEntries = careerService.getBatchLeaderboard(null);
        List<String> batches = new ArrayList<>();
        batches.add(ALL_BATCHES);
        for (LeaderboardEntry entry : allEntries) {
            if (!batches.contains(entry.batchCode())) {
                batches.add(entry.batchCode());
            }
        }

        updatingFilterItems = true;
        try {
            batchFilterBox.getItems().setAll(batches);
            String target = (initialBatchCode != null && !initialBatchCode.isBlank() && batches.contains(initialBatchCode))
                    ? initialBatchCode
                    : ALL_BATCHES;
            batchFilterBox.setValue(target);
        } finally {
            updatingFilterItems = false;
        }
        filterByBatch(batchFilterBox.getValue());
    }

    public void filterByBatch(String batchCode) {
        String queryCode = (batchCode == null || batchCode.isBlank() || ALL_BATCHES.equalsIgnoreCase(batchCode))
                ? null
                : batchCode.trim();
        TreeSet<LeaderboardEntry> ranked = careerService.getBatchLeaderboard(queryCode);
        this.displayedEntries = new ArrayList<>(ranked);
        tableView.getItems().setAll(displayedEntries);
        renderPodium(displayedEntries);
    }

    public List<LeaderboardEntry> displayedEntries() {
        return Collections.unmodifiableList(new ArrayList<>(displayedEntries));
    }

    public void startVisuals() {
        if (!reducedMotion) {
            for (RefractiveGlassPane glass : podiumGlassPanes) {
                glass.start();
            }
        }
    }

    public void setReducedMotion(boolean reducedMotion) {
        this.reducedMotion = reducedMotion;
        refreshButton.setReducedMotion(reducedMotion);
        for (RefractiveGlassPane glass : podiumGlassPanes) {
            glass.setReducedMotion(reducedMotion);
        }
    }

    public void dispose() {
        refreshButton.dispose();
        for (RefractiveGlassPane glass : podiumGlassPanes) {
            glass.dispose();
        }
        podiumGlassPanes.clear();
    }

    private void renderPodium(List<LeaderboardEntry> entries) {
        for (RefractiveGlassPane glass : podiumGlassPanes) {
            glass.dispose();
        }
        podiumGlassPanes.clear();
        podiumRow.getChildren().clear();
        int topCount = Math.min(3, entries.size());
        String[] accentColors = {
                ObsidianCopperTokens.COPPER_HIGHLIGHT,
                ObsidianCopperTokens.TEXT_IVORY,
                ObsidianCopperTokens.PATINA_BRONZE
        };

        for (int i = 0; i < topCount; i++) {
            LeaderboardEntry entry = entries.get(i);
            String accent = accentColors[i];

            VBox cardContent = new VBox(6);
            cardContent.setPadding(new Insets(14));

            Label rankLbl = new Label("RANK #" + entry.batchRank());
            rankLbl.setFont(FontRegistry.mono(12.0, FontWeight.BOLD));
            rankLbl.setTextFill(ObsidianCopperTokens.color(accent));

            Label nameLbl = new Label(entry.fullName());
            nameLbl.setFont(FontRegistry.display(17.0, FontWeight.BOLD));
            nameLbl.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

            Label rollLbl = new Label(entry.rollNumber() + "  |  " + entry.batchCode());
            rollLbl.setFont(FontRegistry.mono(11.5, FontWeight.NORMAL));
            rollLbl.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));

            Label priLbl = new Label(String.format(Locale.ROOT, "PRI %.2f", entry.compositePri()));
            priLbl.setFont(FontRegistry.mono(22.0, FontWeight.BOLD));
            priLbl.setTextFill(ObsidianCopperTokens.color(accent));

            Label proofLbl = new Label(String.format(
                    Locale.ROOT, "Test %.1f%%  |  Verified %d", entry.testScorePct(), entry.verifiedProjectCount()));
            proofLbl.getStyleClass().add("ui-muted");

            cardContent.getChildren().addAll(rankLbl, nameLbl, rollLbl, priLbl, proofLbl);

            RefractiveGlassPane glass = new RefractiveGlassPane(backdrop, ObsidianCopperTokens.RADIUS_CARD);
            glass.setReducedMotion(reducedMotion);
            glass.setContent(cardContent);
            HBox.setHgrow(glass, Priority.ALWAYS);
            podiumGlassPanes.add(glass);
            podiumRow.getChildren().add(glass);
        }
        startVisuals();
    }

    private void configureTable() {
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<LeaderboardEntry, String> rankCol = new TableColumn<>("Rank");
        rankCol.setCellValueFactory(c -> new ReadOnlyStringWrapper("#" + c.getValue().batchRank()));
        rankCol.setCellFactory(col -> monoCell(ObsidianCopperTokens.COPPER_HIGHLIGHT));
        rankCol.setMaxWidth(90);

        TableColumn<LeaderboardEntry, String> rollCol = new TableColumn<>("Roll No");
        rollCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().rollNumber()));
        rollCol.setCellFactory(col -> monoCell(ObsidianCopperTokens.TEXT_IVORY));

        TableColumn<LeaderboardEntry, String> nameCol = new TableColumn<>("Candidate");
        nameCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().fullName() + (c.getValue().userId().equals(activeUserId) ? " (You)" : "")));

        TableColumn<LeaderboardEntry, String> batchCol = new TableColumn<>("Batch");
        batchCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().batchCode()));

        TableColumn<LeaderboardEntry, String> testCol = new TableColumn<>("Test %");
        testCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                String.format(Locale.ROOT, "%.1f%%", c.getValue().testScorePct())));
        testCol.setCellFactory(col -> monoCell(ObsidianCopperTokens.TEXT_IVORY));

        TableColumn<LeaderboardEntry, String> portfolioCol = new TableColumn<>("Portfolio %");
        portfolioCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                String.format(Locale.ROOT, "%.1f%%", c.getValue().portfolioScorePct())));
        portfolioCol.setCellFactory(col -> monoCell(ObsidianCopperTokens.TEXT_IVORY));

        TableColumn<LeaderboardEntry, String> priCol = new TableColumn<>("Composite PRI");
        priCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                String.format(Locale.ROOT, "%.2f", c.getValue().compositePri())));
        priCol.setCellFactory(col -> monoCell(ObsidianCopperTokens.COPPER_HIGHLIGHT));

        TableColumn<LeaderboardEntry, Integer> verifiedCol = new TableColumn<>("Verified Proofs");
        verifiedCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().verifiedProjectCount()));

        TableColumn<LeaderboardEntry, String> bandCol = new TableColumn<>("Readiness Band");
        bandCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().readinessBand().displayName()));

        tableView.getColumns().addAll(Arrays.asList(
                rankCol, rollCol, nameCol, batchCol, testCol, portfolioCol, priCol, verifiedCol, bandCol
        ));

        tableView.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(LeaderboardEntry item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                } else if (activeUserId != null && item.userId().equals(activeUserId)) {
                    setStyle("-fx-background-color: #D98A4E, #241D19; "
                            + "-fx-background-insets: 0, 0 0 0 3;");
                } else {
                    setStyle("");
                }
            }
        });
    }

    private static TableCell<LeaderboardEntry, String> monoCell(String hexColor) {
        return new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setFont(FontRegistry.mono(12.5, FontWeight.BOLD));
                    setTextFill(ObsidianCopperTokens.color(hexColor));
                }
            }
        };
    }
}
