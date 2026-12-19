package com.agrelius.placementeval.ui.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.ui.FxToolkitSupport;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.concurrent.atomic.AtomicBoolean;
import javafx.scene.control.Label;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class UiComponentsTest {

    @BeforeAll
    static void initToolkit() {
        FxToolkitSupport.ensureStarted();
    }

    @Test
    void fiveStatePaneTransitionsAcrossAllFiveStatesAndTriggersRetry() {
        FiveStatePane pane = new FiveStatePane();
        pane.setReducedMotion(true);

        pane.showLoading("Loading Assessment Blueprints", 3);
        assertEquals(FiveStatePane.ViewState.LOADING_SKELETON, pane.getState());
        assertNotNull(pane.activeStateNode());

        AtomicBoolean emptyActionFired = new AtomicBoolean(false);
        pane.showEmpty(
                VectorIcons.IconId.PORTFOLIO,
                "No Portfolio Artifacts",
                "Add a verified project to boost your Placement Readiness Index.",
                "Add Project",
                () -> emptyActionFired.set(true)
        );
        assertEquals(FiveStatePane.ViewState.EMPTY, pane.getState());
        pane.triggerPrimaryAction();
        assertTrue(emptyActionFired.get());

        AtomicBoolean retryFired = new AtomicBoolean(false);
        pane.showError("Connection Interrupted", "Unable to reach Supabase PostgreSQL.", () -> retryFired.set(true));
        assertEquals(FiveStatePane.ViewState.ERROR, pane.getState());
        pane.triggerPrimaryAction();
        assertTrue(retryFired.get());

        pane.showOffline("H2 Offline Mode Active", "Using local embedded repository.", null);
        assertEquals(FiveStatePane.ViewState.OFFLINE, pane.getState());

        Label content = new Label("Populated Scorecard");
        pane.showPopulated(content);
        assertEquals(FiveStatePane.ViewState.POPULATED, pane.getState());
        assertEquals(content, pane.activeStateNode());
        pane.dispose();
    }

    @Test
    void tactileCopperButtonAnimatesSpringScaleTo097OnPressAndRestoresOnRelease() {
        TactileCopperButton button = new TactileCopperButton("Start Assessment", VectorIcons.IconId.QUIZ);
        assertEquals(1.0, button.getScaleX(), 1e-6);

        button.simulatePress();
        for (int i = 0; i < 120; i++) {
            button.stepPhysics(1.0 / 60.0);
        }
        assertEquals(0.97, button.getScaleX(), 1e-3);
        assertEquals(0.97, button.getScaleY(), 1e-3);

        button.simulateRelease();
        for (int i = 0; i < 120; i++) {
            button.stepPhysics(1.0 / 60.0);
        }
        assertEquals(1.0, button.getScaleX(), 1e-3);
        button.dispose();
    }

    @Test
    void toastBannerAndMetricGaugeCardUpdateStatesCleanly() {
        ToastBanner toast = new ToastBanner();
        assertFalse(toast.isShowing());

        toast.show(ToastBanner.Tone.SUCCESS_EMERALD, "Attempt Submitted", "Placement Readiness Index updated.");
        assertTrue(toast.isShowing());
        assertEquals(ToastBanner.Tone.SUCCESS_EMERALD, toast.currentTone());
        assertEquals("Attempt Submitted", toast.titleText());

        toast.dismiss();
        for (int i = 0; i < 120; i++) {
            toast.stepPhysics(1.0 / 60.0);
        }
        assertFalse(toast.isShowing());
        toast.dispose();

        MetricGaugeCard card = new MetricGaugeCard("Placement Readiness Index", VectorIcons.IconId.DASHBOARD);
        card.setMetric(84.5, 100.0, "%", "Placement Ready", MetricGaugeCard.Tone.COPPER);
        for (int i = 0; i < 180; i++) {
            card.stepPhysics(1.0 / 60.0);
        }
        assertEquals(0.845, card.animatedRatio(), 1e-3);
        assertEquals("84.5%", card.formattedValue());

        card.setIntegerMetric(7, 18, "", "4 additional roles within reach", MetricGaugeCard.Tone.EMERALD);
        assertEquals("7", card.formattedValue());
        card.dispose();
    }
}
