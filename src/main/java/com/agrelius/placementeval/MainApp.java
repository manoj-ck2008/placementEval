package com.agrelius.placementeval;

import com.agrelius.placementeval.auth.AuthService;
import com.agrelius.placementeval.auth.SessionContext;
import com.agrelius.placementeval.cli.CliArguments;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.persistence.DatabaseConfig;
import com.agrelius.placementeval.persistence.JdbcConnectionPool;
import com.agrelius.placementeval.persistence.JdbcPlacementRepository;
import com.agrelius.placementeval.persistence.PlacementRepository;
import com.agrelius.placementeval.persistence.SchemaMigrationRunner;
import com.agrelius.placementeval.service.AdminStudioService;
import com.agrelius.placementeval.service.AssessmentExecutionService;
import com.agrelius.placementeval.service.CareerAndPortfolioService;
import com.agrelius.placementeval.ui.auth.LoginRegisterView;
import com.agrelius.placementeval.ui.shell.AppShell;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import java.util.List;
import java.util.Objects;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/**
 * Desktop entrypoint for Meridian Placement Eval wiring CLI flags, JDBC persistence,
 * authentication, Obsidian Copper theme, LoginRegisterView, and AppShell.
 */
public class MainApp extends Application {

    /**
     * Self-contained backend runtime container supporting clean initialization and teardown.
     */
    public static final class AppRuntime implements AutoCloseable {
        private final CliArguments cliArguments;
        private final DatabaseConfig.AdapterMode databaseMode;
        private final JdbcConnectionPool connectionPool;
        private final PlacementRepository repository;
        private final AuthService authService;
        private final SessionContext sessionContext;
        private final AssessmentExecutionService assessmentService;
        private final CareerAndPortfolioService careerService;
        private final AdminStudioService adminService;

        public AppRuntime(
                CliArguments cliArguments,
                DatabaseConfig.AdapterMode databaseMode,
                JdbcConnectionPool connectionPool,
                PlacementRepository repository,
                AuthService authService,
                SessionContext sessionContext,
                AssessmentExecutionService assessmentService,
                CareerAndPortfolioService careerService,
                AdminStudioService adminService
        ) {
            this.cliArguments = cliArguments;
            this.databaseMode = databaseMode;
            this.connectionPool = connectionPool;
            this.repository = repository;
            this.authService = authService;
            this.sessionContext = sessionContext;
            this.assessmentService = assessmentService;
            this.careerService = careerService;
            this.adminService = adminService;
        }

        public CliArguments cliArguments() {
            return cliArguments;
        }

        public DatabaseConfig.AdapterMode databaseMode() {
            return databaseMode;
        }

        public JdbcConnectionPool connectionPool() {
            return connectionPool;
        }

        public PlacementRepository repository() {
            return repository;
        }

        public AuthService authService() {
            return authService;
        }

        public SessionContext sessionContext() {
            return sessionContext;
        }

        public AssessmentExecutionService assessmentService() {
            return assessmentService;
        }

        public CareerAndPortfolioService careerService() {
            return careerService;
        }

        public AdminStudioService adminService() {
            return adminService;
        }

        @Override
        public void close() {
            if (connectionPool != null) {
                connectionPool.close();
            }
        }
    }

    private AppRuntime runtime;
    private Scene scene;
    private LoginRegisterView loginView;
    private AppShell appShell;

    public static void main(String[] args) {
        CliArguments parsed = CliArguments.parse(args);
        if (parsed.helpRequested()) {
            System.out.println(CliArguments.usageText());
            return;
        }
        launch(args);
    }

    /**
     * Initializes JDBC connection pool, runs V001/V002 migrations idempotently, wires all
     * application services, and executes optional CLI demo login modes.
     */
    public static AppRuntime bootstrapRuntime(CliArguments cliArguments) {
        Objects.requireNonNull(cliArguments, "cliArguments must not be null");
        DatabaseConfig config = DatabaseConfig.load(cliArguments.offline());
        return bootstrapRuntime(cliArguments, config);
    }

    public static AppRuntime bootstrapRuntime(CliArguments cliArguments, DatabaseConfig config) {
        Objects.requireNonNull(cliArguments, "cliArguments must not be null");
        Objects.requireNonNull(config, "config must not be null");

        JdbcConnectionPool pool = new JdbcConnectionPool(config);
        try {
            new SchemaMigrationRunner(pool).migrate();
            PlacementRepository repository = new JdbcPlacementRepository(pool);
            AuthService authService = new AuthService(repository);
            SessionContext sessionContext = new SessionContext();
            AssessmentExecutionService assessmentService = new AssessmentExecutionService(repository);
            CareerAndPortfolioService careerService = new CareerAndPortfolioService(repository);
            AdminStudioService adminService = new AdminStudioService(repository, sessionContext);

            switch (cliArguments.mode()) {
                case ADMIN:
                    sessionContext.startSession(authService.signInDemoEvaluator());
                    break;
                case STUDENT:
                    sessionContext.startSession(authService.signInDemoCandidate());
                    break;
                case INTERACTIVE:
                default:
                    // User will authenticate via LoginRegisterView
                    break;
            }

            return new AppRuntime(
                    cliArguments,
                    config.mode(),
                    pool,
                    repository,
                    authService,
                    sessionContext,
                    assessmentService,
                    careerService,
                    adminService
            );
        } catch (RuntimeException ex) {
            pool.close();
            throw ex;
        }
    }

    @Override
    public void start(Stage primaryStage) {
        FontRegistry.loadAll();

        List<String> rawList = getParameters().getRaw();
        String[] rawArgs = rawList.toArray(new String[rawList.size()]);
        CliArguments cliArgs = CliArguments.parse(rawArgs);

        primaryStage.setTitle("Meridian Placement Eval - Obsidian Copper Atelier");
        primaryStage.setMinWidth(1140);
        primaryStage.setMinHeight(740);
        java.io.InputStream iconStream = MainApp.class.getResourceAsStream("/icons/meridian-icon.png");
        if (iconStream != null) {
            primaryStage.getIcons().add(new Image(iconStream));
        }

        try {
            launchWithRuntime(primaryStage, bootstrapRuntime(cliArgs));
        } catch (RuntimeException ex) {
            Launcher.writeCrashLog(ex);
            showStartupRecoveryView(primaryStage, cliArgs, ex);
        }

        primaryStage.setOnCloseRequest(event -> stop());
        primaryStage.show();
    }

    private void launchWithRuntime(Stage primaryStage, AppRuntime activeRuntime) {
        this.runtime = activeRuntime;
        if (runtime.sessionContext().isSignedIn()) {
            UserProfile activeUser = runtime.sessionContext().requireSignedIn();
            this.appShell = createAppShell();
            this.scene = new Scene(appShell, 1380, 880, Color.web(ObsidianCopperTokens.BG_VOID));
            applyStylesheet(scene);
            appShell.activateForSession(activeUser);
            appShell.startVisuals();
        } else {
            this.loginView = createLoginView();
            this.scene = new Scene(loginView, 1380, 880, Color.web(ObsidianCopperTokens.BG_VOID));
            applyStylesheet(scene);
            loginView.startVisuals();
        }
        primaryStage.setScene(scene);
    }

    private void showStartupRecoveryView(Stage primaryStage, CliArguments cliArgs, RuntimeException error) {
        Label headline = new Label("Database Connection Unavailable");
        headline.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: "
                + ObsidianCopperTokens.TEXT_IVORY + ";");

        String detailText = error.getMessage() != null && !error.getMessage().isBlank()
                ? error.getMessage()
                : error.getClass().getSimpleName();
        Label details = new Label("Meridian could not initialize persistence: " + detailText);
        details.setWrapText(true);
        details.setMaxWidth(620);
        details.setStyle("-fx-font-size: 14px; -fx-text-fill: " + ObsidianCopperTokens.TEXT_STONE + ";");

        Button offlineBtn = new Button("Launch in Offline H2 Mode");
        offlineBtn.getStyleClass().add("copper-button");
        offlineBtn.setDefaultButton(true);
        offlineBtn.setOnAction(e -> {
            CliArguments offlineArgs = new CliArguments(
                    cliArgs.mode(), true, cliArgs.seedDemo(), false, cliArgs.batchFilter());
            try {
                launchWithRuntime(primaryStage, bootstrapRuntime(offlineArgs));
            } catch (RuntimeException retryEx) {
                Launcher.writeCrashLog(retryEx);
                details.setText("Offline fallback failed: " + retryEx.getMessage());
            }
        });

        Button retryBtn = new Button("Retry Connection");
        retryBtn.getStyleClass().add("ghost-button");
        retryBtn.setOnAction(e -> {
            try {
                launchWithRuntime(primaryStage, bootstrapRuntime(cliArgs));
            } catch (RuntimeException retryEx) {
                Launcher.writeCrashLog(retryEx);
                details.setText("Retry failed: " + retryEx.getMessage());
            }
        });

        HBox actions = new HBox(12, offlineBtn, retryBtn);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(16, headline, details, actions);
        card.setMaxWidth(680);
        card.setPadding(new Insets(32));
        card.setStyle("-fx-background-color: " + ObsidianCopperTokens.SURFACE_CARD
                + "; -fx-background-radius: 18; -fx-border-color: " + ObsidianCopperTokens.COPPER_PRIMARY
                + "; -fx-border-radius: 18; -fx-border-width: 1;");

        VBox root = new VBox(card);
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: " + ObsidianCopperTokens.BG_VOID + ";");
        this.scene = new Scene(root, 1380, 880, Color.web(ObsidianCopperTokens.BG_VOID));
        applyStylesheet(scene);
        primaryStage.setScene(scene);
    }

    @Override
    public void stop() {
        if (appShell != null) {
            appShell.dispose();
            appShell = null;
        }
        if (loginView != null) {
            loginView.dispose();
            loginView = null;
        }
        if (runtime != null) {
            runtime.close();
            runtime = null;
        }
    }

    private LoginRegisterView createLoginView() {
        return new LoginRegisterView(
                runtime.authService(),
                runtime.sessionContext(),
                new LoginRegisterView.AuthListener() {
                    @Override
                    public void onAuthenticated(UserProfile user) {
                        transitionToShell(user);
                    }
                }
        );
    }

    private AppShell createAppShell() {
        return new AppShell(
                runtime.databaseMode(),
                runtime.sessionContext(),
                runtime.assessmentService(),
                runtime.careerService(),
                runtime.adminService(),
                runtime.cliArguments().batchFilter(),
                new Runnable() {
                    @Override
                    public void run() {
                        transitionToLogin();
                    }
                }
        );
    }

    private void transitionToShell(UserProfile user) {
        if (loginView != null) {
            loginView.dispose();
            loginView = null;
        }
        this.appShell = createAppShell();
        scene.setRoot(appShell);
        appShell.activateForSession(user);
        appShell.startVisuals();
    }

    private void transitionToLogin() {
        if (appShell != null) {
            appShell.dispose();
            appShell = null;
        }
        this.loginView = createLoginView();
        scene.setRoot(loginView);
        loginView.startVisuals();
    }

    private static void applyStylesheet(Scene targetScene) {
        String css = FontRegistry.stylesheetUrl();
        if (!targetScene.getStylesheets().contains(css)) {
            targetScene.getStylesheets().add(css);
        }
    }
}
