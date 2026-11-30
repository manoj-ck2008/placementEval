package com.agrelius.placementeval.ui.shell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.MainApp;
import com.agrelius.placementeval.cli.CliArguments;
import com.agrelius.placementeval.domain.UserRole;
import com.agrelius.placementeval.persistence.DatabaseConfig;
import com.agrelius.placementeval.ui.FxToolkitSupport;
import com.agrelius.placementeval.ui.components.FiveStatePane;
import com.agrelius.placementeval.ui.nav.NavDestination;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class AppShellAndMainAppTest {

    @BeforeAll
    static void initToolkit() {
        FxToolkitSupport.ensureStarted();
    }

    @Test
    void mainAppBootstrapSupportsOfflineStudentAndAdminModes() {
        CliArguments studentArgs = CliArguments.parse(new String[]{"--offline", "--mode=student"});
        try (MainApp.AppRuntime runtime = MainApp.bootstrapRuntime(
                studentArgs, DatabaseConfig.h2InMemory("mainapp_student_" + System.nanoTime(), 4))) {
            assertEquals(DatabaseConfig.AdapterMode.H2, runtime.databaseMode());
            assertTrue(runtime.sessionContext().isSignedIn());
            assertEquals(UserRole.CANDIDATE, runtime.sessionContext().requireSignedIn().role());
        }

        CliArguments adminArgs = CliArguments.parse(new String[]{"--offline", "--mode=admin", "--seed-demo"});
        try (MainApp.AppRuntime runtime = MainApp.bootstrapRuntime(
                adminArgs, DatabaseConfig.h2InMemory("mainapp_admin_" + System.nanoTime(), 4))) {
            assertEquals(DatabaseConfig.AdapterMode.H2, runtime.databaseMode());
            assertTrue(runtime.sessionContext().isEvaluator());
        }
    }

    @Test
    void appShellNavigatesAcrossAllCandidateRoutesAndLoadsHistoricalReport() {
        CliArguments args = CliArguments.parse(new String[]{"--offline", "--mode=student"});
        try (MainApp.AppRuntime runtime = MainApp.bootstrapRuntime(
                args, DatabaseConfig.h2InMemory("appshell_cand_" + System.nanoTime(), 4))) {
            AtomicBoolean signedOut = new AtomicBoolean(false);
            AppShell shell = new AppShell(
                    runtime.databaseMode(),
                    runtime.sessionContext(),
                    runtime.assessmentService(),
                    runtime.careerService(),
                    runtime.adminService(),
                    args.batchFilter(),
                    () -> signedOut.set(true)
            );
            shell.setReducedMotion(true);
            shell.activateForSession(runtime.sessionContext().requireSignedIn());

            assertEquals("H2 Offline", shell.activeDbModeLabel());
            assertEquals(NavDestination.DASHBOARD, shell.currentDestination());
            assertEquals(FiveStatePane.ViewState.POPULATED, shell.contentHost().getState());
            assertNotNull(shell.activeReport());

            shell.navigateTo(NavDestination.SCORECARD);
            assertEquals(NavDestination.SCORECARD, shell.currentDestination());

            shell.navigateTo(NavDestination.SOLUTION_REVIEW);
            assertEquals(NavDestination.SOLUTION_REVIEW, shell.currentDestination());

            shell.navigateTo(NavDestination.COMPANY_MATCHER);
            assertEquals(NavDestination.COMPANY_MATCHER, shell.currentDestination());

            shell.navigateTo(NavDestination.PORTFOLIO_HUB);
            assertEquals(NavDestination.PORTFOLIO_HUB, shell.currentDestination());

            shell.navigateTo(NavDestination.LEADERBOARD);
            assertEquals(NavDestination.LEADERBOARD, shell.currentDestination());

            shell.navigateTo(NavDestination.ATTEMPT_HISTORY);
            assertEquals(NavDestination.ATTEMPT_HISTORY, shell.currentDestination());

            shell.navigateTo(NavDestination.ASSESSMENT_ARENA);
            assertEquals(NavDestination.ASSESSMENT_ARENA, shell.currentDestination());

            shell.triggerSignOut();
            assertTrue(signedOut.get());
            assertFalse(runtime.sessionContext().isSignedIn());
            shell.dispose();
        }
    }

    @Test
    void appShellOpensAdminStudioDirectlyInEvaluatorMode() {
        CliArguments args = CliArguments.parse(new String[]{"--offline", "--mode=admin"});
        try (MainApp.AppRuntime runtime = MainApp.bootstrapRuntime(
                args, DatabaseConfig.h2InMemory("appshell_eval_" + System.nanoTime(), 4))) {
            AppShell shell = new AppShell(
                    runtime.databaseMode(),
                    runtime.sessionContext(),
                    runtime.assessmentService(),
                    runtime.careerService(),
                    runtime.adminService(),
                    args.batchFilter(),
                    () -> {}
            );
            shell.setReducedMotion(true);
            shell.activateForSession(runtime.sessionContext().requireSignedIn());

            assertEquals(NavDestination.ADMIN_STUDIO, shell.currentDestination());
            assertTrue(shell.navRail().destinations().contains(NavDestination.ADMIN_HEATMAP));
            shell.navigateTo(NavDestination.ADMIN_HEATMAP);
            assertEquals(NavDestination.ADMIN_HEATMAP, shell.currentDestination());
            shell.navigateTo(NavDestination.ADMIN_VERIFICATION);
            assertEquals(NavDestination.ADMIN_VERIFICATION, shell.currentDestination());
            shell.navigateTo(NavDestination.LEADERBOARD);
            assertEquals(NavDestination.LEADERBOARD, shell.currentDestination());
            shell.dispose();
        }
    }
}
