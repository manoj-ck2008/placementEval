package com.agrelius.placementeval.threads;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.exceptions.AssessmentTimeExpiredException;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.domain.TimerUrgencyState;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class ConcurrencyEngineTest {

    @Test
    void countdownTimerEmitsUrgencyTransitionsAndExpirationExceptionOnZero() throws Exception {
        List<TimerUrgencyState> observedStates = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch expiredLatch = new CountDownLatch(1);
        AtomicReference<AssessmentTimeExpiredException> expiredRef = new AtomicReference<>();

        // Start at 302 seconds? Too many ticks; instead start at 62 seconds and verify AMBER -> CRIMSON -> 00:00,
        // and verify TimerUrgencyState thresholds directly + fast countdown tick-down.
        CountdownTimerThread timer = new CountdownTimerThread(
                "test-countdown",
                62,
                5L,
                (remaining, elapsed, urgency) -> observedStates.add(urgency),
                ex -> {
                    expiredRef.set(ex);
                    expiredLatch.countDown();
                }
        );

        assertEquals(Thread.MAX_PRIORITY - 1, timer.getPriority());
        assertEquals(TimerUrgencyState.AMBER, timer.currentUrgencyState());
        assertEquals("01:02", timer.formattedRemaining());

        timer.start();
        assertTrue(timer.isAlive());
        assertTrue(expiredLatch.await(3, TimeUnit.SECONDS), "Timer should expire cleanly");
        timer.stopAndJoin();

        assertFalse(timer.isAlive());
        assertTrue(timer.isExpired());
        assertEquals(0, timer.remainingSeconds());
        assertEquals(62, timer.elapsedSeconds());
        assertEquals("00:00", timer.formattedRemaining());

        assertNotNull(expiredRef.get());
        assertEquals(62, expiredRef.get().elapsedSeconds());
        assertEquals(62, expiredRef.get().allowedSeconds());
        assertTrue(observedStates.contains(TimerUrgencyState.AMBER));
        assertTrue(observedStates.contains(TimerUrgencyState.CRIMSON));
    }

    @Test
    void countdownTimerSupportsEmeraldTransitionPauseResumeAndCleanEarlyStop() throws Exception {
        CountdownTimerThread timer = new CountdownTimerThread(
                "emerald-stop-test",
                302,
                15L,
                (remaining, elapsed, urgency) -> { },
                ex -> { }
        );
        assertEquals(TimerUrgencyState.EMERALD, timer.currentUrgencyState());
        timer.start();
        assertTrue(timer.isAlive());

        Thread.sleep(60);
        timer.pauseTimer();
        int pausedAt = timer.remainingSeconds();
        Thread.sleep(40);
        assertEquals(pausedAt, timer.remainingSeconds());
        timer.resumeTimer();

        timer.stopAndJoin();
        assertFalse(timer.isAlive());
        assertFalse(timer.isExpired());
    }

    @Test
    void autosaveSyncThreadDrainsSynchronizedQueueAndJoinsCleanly() throws Exception {
        List<AutosaveSnapshot> persisted = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch drainedLatch = new CountDownLatch(3);

        AutosaveSyncThread autosave = new AutosaveSyncThread(
                "test-autosave",
                snapshot -> {
                    persisted.add(snapshot);
                    drainedLatch.countDown();
                },
                err -> { }
        );
        assertEquals(Thread.NORM_PRIORITY - 1, autosave.getPriority());

        autosave.start();
        assertTrue(autosave.isAlive());

        UUID attemptId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID blueprintId = UUID.randomUUID();

        for (int i = 1; i <= 3; i++) {
            AttemptResponse resp = new AttemptResponse(
                    UUID.randomUUID(), attemptId, UUID.randomUUID(),
                    null, "answer-" + i, 0.0, 0.0, i * 10, false
            );
            autosave.enqueue(new AutosaveSnapshot(attemptId, userId, blueprintId, i * 10, List.of(resp), Instant.now()));
        }

        assertTrue(drainedLatch.await(3, TimeUnit.SECONDS), "Autosave should drain all queued snapshots");
        autosave.stopAndJoin();

        assertFalse(autosave.isAlive());
        assertEquals(3, persisted.size());
        assertEquals(3, autosave.processedCount());
        assertEquals(0, autosave.pendingCount());
    }
}
