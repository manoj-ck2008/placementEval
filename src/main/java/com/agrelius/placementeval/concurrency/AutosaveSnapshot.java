package com.agrelius.placementeval.concurrency;

import com.agrelius.placementeval.domain.AttemptResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable in-progress attempt snapshot queued for background autosave or binary disk persistence.
 */
public final class AutosaveSnapshot {

    private final UUID attemptId;
    private final UUID userId;
    private final UUID blueprintId;
    private final int elapsedSeconds;
    private final List<AttemptResponse> responses;
    private final Instant capturedAt;

    public AutosaveSnapshot(
            UUID attemptId,
            UUID userId,
            UUID blueprintId,
            int elapsedSeconds,
            List<AttemptResponse> responses,
            Instant capturedAt
    ) {
        this.attemptId = Objects.requireNonNull(attemptId, "attemptId must not be null");
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.blueprintId = Objects.requireNonNull(blueprintId, "blueprintId must not be null");
        if (elapsedSeconds < 0) {
            throw new IllegalArgumentException("elapsedSeconds must be non-negative: " + elapsedSeconds);
        }
        this.elapsedSeconds = elapsedSeconds;
        this.responses = responses != null
                ? Collections.unmodifiableList(new ArrayList<>(responses))
                : Collections.emptyList();
        this.capturedAt = capturedAt != null ? capturedAt : Instant.now();
    }

    public UUID attemptId() {
        return attemptId;
    }

    public UUID userId() {
        return userId;
    }

    public UUID blueprintId() {
        return blueprintId;
    }

    public int elapsedSeconds() {
        return elapsedSeconds;
    }

    public List<AttemptResponse> responses() {
        return responses;
    }

    public Instant capturedAt() {
        return capturedAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AutosaveSnapshot)) {
            return false;
        }
        AutosaveSnapshot that = (AutosaveSnapshot) other;
        return elapsedSeconds == that.elapsedSeconds
                && Objects.equals(attemptId, that.attemptId)
                && Objects.equals(userId, that.userId)
                && Objects.equals(blueprintId, that.blueprintId)
                && Objects.equals(responses, that.responses)
                && Objects.equals(capturedAt, that.capturedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(attemptId, userId, blueprintId, elapsedSeconds, responses, capturedAt);
    }

    @Override
    public String toString() {
        return "AutosaveSnapshot[attemptId=" + attemptId
                + ", userId=" + userId
                + ", blueprintId=" + blueprintId
                + ", elapsedSeconds=" + elapsedSeconds
                + ", responses=" + responses.size()
                + ", capturedAt=" + capturedAt + "]";
    }
}
