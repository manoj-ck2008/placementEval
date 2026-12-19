package com.agrelius.placementeval.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Per-topic minimum accuracy percentage required for a target company role.
 */
public final class RoleTopicCutoff {

    private final UUID id;
    private final UUID roleId;
    private final TopicDomain topicDomain;
    private final double minTopicPct;

    public RoleTopicCutoff(UUID id, UUID roleId, TopicDomain topicDomain, double minTopicPct) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.roleId = Objects.requireNonNull(roleId, "roleId must not be null");
        this.topicDomain = Objects.requireNonNull(topicDomain, "topicDomain must not be null");
        if (!Double.isFinite(minTopicPct) || minTopicPct < 0.0 || minTopicPct > 100.0) {
            throw new IllegalArgumentException("minTopicPct must be in [0, 100]: " + minTopicPct);
        }
        this.minTopicPct = minTopicPct;
    }

    public UUID id() {
        return id;
    }

    public UUID roleId() {
        return roleId;
    }

    public TopicDomain topicDomain() {
        return topicDomain;
    }

    public double minTopicPct() {
        return minTopicPct;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof RoleTopicCutoff)) {
            return false;
        }
        RoleTopicCutoff that = (RoleTopicCutoff) other;
        return Double.compare(minTopicPct, that.minTopicPct) == 0
                && Objects.equals(id, that.id)
                && Objects.equals(roleId, that.roleId)
                && topicDomain == that.topicDomain;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, roleId, topicDomain, minTopicPct);
    }

    @Override
    public String toString() {
        return "RoleTopicCutoff[roleId=" + roleId + ", topicDomain=" + topicDomain + ", minTopicPct=" + minTopicPct + "]";
    }
}
