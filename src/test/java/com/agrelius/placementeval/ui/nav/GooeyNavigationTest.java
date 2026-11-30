package com.agrelius.placementeval.ui.nav;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.ui.FxToolkitSupport;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class GooeyNavigationTest {

    @BeforeAll
    static void initToolkit() {
        FxToolkitSupport.ensureStarted();
    }

    @Test
    void navDestinationFiltersCleanlyByCandidateAndEvaluatorMode() {
        List<NavDestination> candidate = NavDestination.forCandidate();
        List<NavDestination> evaluator = NavDestination.forEvaluator();

        assertTrue(candidate.contains(NavDestination.DASHBOARD));
        assertTrue(candidate.contains(NavDestination.ASSESSMENT_ARENA));
        assertTrue(candidate.contains(NavDestination.COMPANY_MATCHER));
        assertTrue(candidate.contains(NavDestination.PORTFOLIO_HUB));
        assertTrue(candidate.contains(NavDestination.LEADERBOARD));
        assertFalse(candidate.contains(NavDestination.ADMIN_STUDIO));

        assertTrue(evaluator.contains(NavDestination.ADMIN_STUDIO));
        assertTrue(evaluator.contains(NavDestination.ADMIN_HEATMAP));
        assertTrue(evaluator.contains(NavDestination.ADMIN_VERIFICATION));
        assertTrue(evaluator.contains(NavDestination.LEADERBOARD));
        assertFalse(evaluator.contains(NavDestination.ASSESSMENT_ARENA));

        for (NavDestination dest : NavDestination.values()) {
            assertNotNull(dest.iconId());
            assertFalse(dest.label().isBlank());
            assertFalse(dest.label().contains("\u2014"));
        }
    }

    @Test
    void gooeyNavRailTracksSelectionHoverAndLiquidBridgePhysics() {
        GooeyNavRail rail = new GooeyNavRail(false);
        AtomicReference<NavDestination> selectedCallback = new AtomicReference<>();
        rail.setOnDestinationSelected(selectedCallback::set);

        assertEquals(NavDestination.DASHBOARD, rail.getSelectedDestination());
        double initialY = rail.capsuleModel().leadingPosition();

        // Hovering a lower item pulls the molten droplet bridge downward
        rail.hoverDestination(NavDestination.PORTFOLIO_HUB);
        for (int i = 0; i < 6; i++) {
            rail.stepPhysics(1.0 / 60.0);
        }
        assertTrue(rail.capsuleModel().leadingPosition() > initialY,
                "Hovering lower destination should pull leading edge down");
        assertTrue(rail.capsuleModel().leadingPosition() > rail.capsuleModel().trailingPosition(),
                "Liquid bridge should stretch during transition");

        // Clearing hover returns to selected destination
        rail.clearHover();
        for (int i = 0; i < 180; i++) {
            rail.stepPhysics(1.0 / 60.0);
        }
        assertEquals(initialY, rail.capsuleModel().leadingPosition(), 1e-2);

        // Selecting a new destination updates state and callback
        rail.select(NavDestination.COMPANY_MATCHER);
        assertEquals(NavDestination.COMPANY_MATCHER, rail.getSelectedDestination());
        assertEquals(NavDestination.COMPANY_MATCHER, selectedCallback.get());

        for (int i = 0; i < 180; i++) {
            rail.stepPhysics(1.0 / 60.0);
        }
        assertTrue(rail.capsuleModel().isSettled());
        assertTrue(rail.capsuleModel().leadingPosition() > initialY);

        // Switching to Evaluator mode updates visible destinations cleanly
        rail.setEvaluatorMode(true);
        assertEquals(NavDestination.ADMIN_STUDIO, rail.getSelectedDestination());
        assertTrue(rail.destinations().contains(NavDestination.ADMIN_HEATMAP));
        rail.dispose();
    }

    @Test
    void gooeyTabStripTracksHorizontalTabsAndBridge() {
        GooeyTabStrip tabs = new GooeyTabStrip(List.of(
                new GooeyTabStrip.TabSpec("all", "All Items", null),
                new GooeyTabStrip.TabSpec("incorrect", "Incorrect", null),
                new GooeyTabStrip.TabSpec("flagged", "Flagged", null)
        ));
        AtomicReference<String> chosen = new AtomicReference<>();
        tabs.setOnTabSelected(chosen::set);

        assertEquals("all", tabs.getSelectedTabId());
        double startX = tabs.capsuleModel().leadingPosition();

        tabs.selectTab("flagged");
        assertEquals("flagged", tabs.getSelectedTabId());
        assertEquals("flagged", chosen.get());

        for (int i = 0; i < 180; i++) {
            tabs.stepPhysics(1.0 / 60.0);
        }
        assertTrue(tabs.capsuleModel().isSettled());
        assertTrue(tabs.capsuleModel().leadingPosition() > startX);
        tabs.dispose();
    }
}
