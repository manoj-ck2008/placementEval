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
import java.util.Objects;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.image.Image;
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
    public record AppRuntime(
            CliArguments cliArguments,
            DatabaseConfig.AdapterMode databaseMode,
            JdbcConnectionPool connectionPool,
            PlacementRepository repository,
            AuthService authService,
            SessionContext sessionContext,
            AssessmentExecutionService assessmentService,
            CareerAndPortfolioService careerService,
            AdminStudioService adminService
    ) implements AutoCloseable {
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
                case ADMIN -> sessionContext.startSession(authService.signInDemoEvaluator());
                case STUDENT -> sessionContext.startSession(authService.signInDemoCandidate());
                case INTERACTIVE -> {
                    // User will authenticate via LoginRegisterView
                }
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

        String[] rawArgs = getParameters().getRaw().toArray(String[]::new);
        CliArguments cliArgs = CliArguments.parse(rawArgs);
        this.runtime = bootstrapRuntime(cliArgs);

        primaryStage.setTitle("Meridian Placement Eval - Obsidian Copper Atelier");
        primaryStage.setMinWidth(1140);
        primaryStage.setMinHeight(740);
        var iconStream = MainApp.class.getResourceAsStream("/icons/meridian-icon.png");
        if (iconStream != null) {
            primaryStage.getIcons().add(new Image(iconStream));
        }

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
        primaryStage.setOnCloseRequest(event -> stop());
        primaryStage.show();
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
                this::transitionToShell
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
                this::transitionToLogin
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
