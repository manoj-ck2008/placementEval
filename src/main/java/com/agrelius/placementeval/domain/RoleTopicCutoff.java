package com.agrelius.placementeval.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Per-topic minimum accuracy percentage required for a target company role.
 */
public record RoleTopicCutoff(
        UUID id,
        UUID roleId,
        TopicDomain topicDomain,
        double minTopicPct
) {
    public RoleTopicCutoff {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(roleId, "roleId must not be null");
        Objects.requireNonNull(topicDomain, "topicDomain must not be null");
        if (!Double.isFinite(minTopicPct) || minTopicPct < 0.0 || minTopicPct > 100.0) {
            throw new IllegalArgumentException("minTopicPct must be in [0, 100]: " + minTopicPct);
        }
    }
}
