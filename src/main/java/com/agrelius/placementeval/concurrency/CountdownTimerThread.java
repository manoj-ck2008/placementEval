package com.agrelius.placementeval.concurrency;

import com.agrelius.placementeval.domain.AssessmentTimeExpiredException;
import com.agrelius.placementeval.domain.TimerUrgencyState;
import java.util.Objects;

/**
 * High-priority synchronized countdown thread driving the assessment timer header
 * and escalating AssessmentTimeExpiredException when remaining time reaches 00:00.
 */
public final class CountdownTimerThread extends Thread {

    @FunctionalInterface
    public interface TickListener {
        void onTick(int remainingSeconds, int elapsedSeconds, TimerUrgencyState urgencyState);
    }

    @FunctionalInterface
    public interface ExpirationListener {
        void onExpired(AssessmentTimeExpiredException expiredException);
    }

    private final int initialSeconds;
    private final long tickIntervalMillis;
    private final TickListener tickListener;
    private final ExpirationListener expirationListener;
    private final Object stateLock = new Object();

    private int remainingSeconds;
    private int elapsedSeconds;
    private boolean paused;
    private boolean stopRequested;
    private boolean expired;

    public CountdownTimerThread(
            String threadName,
            int initialSeconds,
            TickListener tickListener,
            ExpirationListener expirationListener
    ) {
        this(threadName, initialSeconds, 1000L, tickListener, expirationListener);
    }

    public CountdownTimerThread(
            String threadName,
            int initialSeconds,
            long tickIntervalMillis,
            TickListener tickListener,
            ExpirationListener expirationListener
    ) {
        super(threadName != null && !threadName.isBlank() ? threadName : "meridian-countdown");
        if (initialSeconds < 1) {
            throw new IllegalArgumentException("initialSeconds must be >= 1: " + initialSeconds);
        }
        if (tickIntervalMillis < 1L) {
            throw new IllegalArgumentException("tickIntervalMillis must be >= 1: " + tickIntervalMillis);
        }
        this.initialSeconds = initialSeconds;
        this.remainingSeconds = initialSeconds;
        this.elapsedSeconds = 0;
        this.tickIntervalMillis = tickIntervalMillis;
        this.tickListener = Objects.requireNonNull(tickListener, "tickListener must not be null");
        this.expirationListener = Objects.requireNonNull(expirationListener, "expirationListener must not be null");
        setDaemon(true);
        setPriority(Thread.MAX_PRIORITY - 1);
    }

    @Override
    public void run() {
        while (true) {
            boolean shouldStop;
            boolean currentlyPaused;
            synchronized (stateLock) {
                shouldStop = stopRequested || remainingSeconds <= 0;
                currentlyPaused = paused;
            }
            if (shouldStop) {
                break;
            }

            try {
                Thread.sleep(tickIntervalMillis);
            } catch (InterruptedException interrupted) {
                synchronized (stateLock) {
                    if (stopRequested) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                continue;
            }

            if (currentlyPaused) {
                continue;
            }

            int snapshotRemaining;
            int snapshotElapsed;
            TimerUrgencyState urgency;
            boolean justExpired = false;

            synchronized (stateLock) {
                if (stopRequested || paused || remainingSeconds <= 0) {
                    continue;
                }
                remainingSeconds--;
                elapsedSeconds++;
                snapshotRemaining = remainingSeconds;
                snapshotElapsed = elapsedSeconds;
                urgency = TimerUrgencyState.fromRemainingSeconds(snapshotRemaining);
                if (snapshotRemaining <= 0) {
                    expired = true;
                    justExpired = true;
                }
            }

            tickListener.onTick(snapshotRemaining, snapshotElapsed, urgency);

            if (justExpired) {
                AssessmentTimeExpiredException ex = new AssessmentTimeExpiredException(
                        "Assessment time expired at 00:00.",
                        snapshotElapsed,
                        initialSeconds
                );
                expirationListener.onExpired(ex);
                break;
            }
        }
    }

    public int remainingSeconds() {
        synchronized (stateLock) {
            return remainingSeconds;
        }
    }

    public int elapsedSeconds() {
        synchronized (stateLock) {
            return elapsedSeconds;
        }
    }

    public TimerUrgencyState currentUrgencyState() {
        synchronized (stateLock) {
            return TimerUrgencyState.fromRemainingSeconds(remainingSeconds);
        }
    }

    public boolean isExpired() {
        synchronized (stateLock) {
            return expired;
        }
    }

    public boolean isPaused() {
        synchronized (stateLock) {
            return paused;
        }
    }

    public void pauseTimer() {
        synchronized (stateLock) {
            paused = true;
        }
    }

    public void resumeTimer() {
        synchronized (stateLock) {
            paused = false;
        }
    }

    public String formattedRemaining() {
        int secs = remainingSeconds();
        int mins = Math.max(0, secs) / 60;
        int rem = Math.max(0, secs) % 60;
        return String.format("%02d:%02d", mins, rem);
    }

    /**
     * Signals deterministic shutdown and waits via Thread.join() until the timer exits.
     */
    public void stopAndJoin() throws InterruptedException {
        synchronized (stateLock) {
            stopRequested = true;
            stateLock.notifyAll();
        }
        interrupt();
        if (isAlive()) {
            join(3000L);
        }
    }
}
