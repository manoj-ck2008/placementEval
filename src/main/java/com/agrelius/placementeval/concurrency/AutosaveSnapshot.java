package com.agrelius.placementeval.concurrency;

import com.agrelius.placementeval.domain.AttemptResponse;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable in-progress attempt snapshot queued for background autosave or binary disk persistence.
 */
public record AutosaveSnapshot(
        UUID attemptId,
        UUID userId,
        UUID blueprintId,
        int elapsedSeconds,
        List<AttemptResponse> responses,
        Instant capturedAt
) {
    public AutosaveSnapshot {
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(blueprintId, "blueprintId must not be null");
        if (elapsedSeconds < 0) {
            throw new IllegalArgumentException("elapsedSeconds must be non-negative: " + elapsedSeconds);
        }
        responses = responses != null ? List.copyOf(responses) : List.of();
        capturedAt = capturedAt != null ? capturedAt : Instant.now();
    }
}
