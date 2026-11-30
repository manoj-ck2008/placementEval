package com.agrelius.placementeval.ui;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javafx.application.Platform;

/**
 * Ensures the JavaFX toolkit is initialized once per test JVM before instantiating Control subclasses.
 */
public final class FxToolkitSupport {

    private static final AtomicBoolean INITIALIZED = new AtomicBoolean(false);

    private FxToolkitSupport() {
    }

    public static void ensureStarted() {
        if (INITIALIZED.compareAndSet(false, true)) {
            CountDownLatch latch = new CountDownLatch(1);
            try {
                Platform.startup(() -> {
                    Platform.setImplicitExit(false);
                    latch.countDown();
                });
                latch.await(5, TimeUnit.SECONDS);
            } catch (IllegalStateException alreadyStarted) {
                Platform.setImplicitExit(false);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
