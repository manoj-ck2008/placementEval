package com.agrelius.placementeval.concurrency;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Background daemon thread draining synchronized attempt autosave snapshots without blocking UI threads.
 */
public final class AutosaveSyncThread extends Thread {

    private final ArrayDeque<AutosaveSnapshot> queue = new ArrayDeque<>();
    private final Object queueLock = new Object();
    private final Consumer<AutosaveSnapshot> persistenceSink;
    private final Consumer<Throwable> errorHandler;

    private boolean stopRequested;
    private int processedCount;

    public AutosaveSyncThread(Consumer<AutosaveSnapshot> persistenceSink) {
        this("meridian-autosave", persistenceSink, err -> { });
    }

    public AutosaveSyncThread(
            String threadName,
            Consumer<AutosaveSnapshot> persistenceSink,
            Consumer<Throwable> errorHandler
    ) {
        super(threadName != null && !threadName.isBlank() ? threadName : "meridian-autosave");
        this.persistenceSink = Objects.requireNonNull(persistenceSink, "persistenceSink must not be null");
        this.errorHandler = errorHandler != null ? errorHandler : err -> { };
        setDaemon(true);
        setPriority(Thread.NORM_PRIORITY - 1);
    }

    public void enqueue(AutosaveSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot must not be null");
        synchronized (queueLock) {
            queue.addLast(snapshot);
            queueLock.notifyAll();
        }
    }

    public int pendingCount() {
        synchronized (queueLock) {
            return queue.size();
        }
    }

    public int processedCount() {
        synchronized (queueLock) {
            return processedCount;
        }
    }

    @Override
    public void run() {
        while (true) {
            AutosaveSnapshot next;
            synchronized (queueLock) {
                while (queue.isEmpty() && !stopRequested) {
                    try {
                        queueLock.wait();
                    } catch (InterruptedException interrupted) {
                        if (stopRequested) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                }
                if (queue.isEmpty() && stopRequested) {
                    break;
                }
                next = queue.pollFirst();
            }

            if (next != null) {
                try {
                    persistenceSink.accept(next);
                    synchronized (queueLock) {
                        processedCount++;
                    }
                } catch (Throwable ex) {
                    errorHandler.accept(ex);
                }
            }
        }
    }

    /**
     * Drains queued snapshots and joins cleanly until the background worker terminates.
     */
    public void stopAndJoin() throws InterruptedException {
        synchronized (queueLock) {
            stopRequested = true;
            queueLock.notifyAll();
        }
        if (isAlive()) {
            join(3000L);
        }
    }
}
