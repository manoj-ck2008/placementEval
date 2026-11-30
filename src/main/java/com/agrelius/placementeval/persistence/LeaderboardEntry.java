package com.agrelius.placementeval.persistence;

import com.agrelius.placementeval.domain.ReadinessBand;
import java.util.Comparator;
import java.util.Objects;
import java.util.UUID;

/**
 * Ranked candidate row produced by the DENSE_RANK() batch leaderboard SQL query.
 */
public record LeaderboardEntry(
        int batchRank,
        UUID userId,
        String rollNumber,
        String fullName,
        String batchCode,
        String department,
        double cgpa,
        UUID attemptId,
        double testScorePct,
        double portfolioScorePct,
        double compositePri,
        ReadinessBand readinessBand,
        int projectCount,
        int verifiedProjectCount
) implements Comparable<LeaderboardEntry> {

    private static final Comparator<LeaderboardEntry> ORDER = Comparator
            .comparingInt(LeaderboardEntry::batchRank)
            .thenComparing(Comparator.comparingDouble(LeaderboardEntry::compositePri).reversed())
            .thenComparing(LeaderboardEntry::rollNumber)
            .thenComparing(LeaderboardEntry::userId);

    public LeaderboardEntry {
        if (batchRank < 1) {
            throw new IllegalArgumentException("batchRank must be >= 1: " + batchRank);
        }
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(rollNumber, "rollNumber must not be null");
        Objects.requireNonNull(fullName, "fullName must not be null");
        Objects.requireNonNull(batchCode, "batchCode must not be null");
        Objects.requireNonNull(department, "department must not be null");
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        Objects.requireNonNull(readinessBand, "readinessBand must not be null");
    }

    @Override
    public int compareTo(LeaderboardEntry other) {
        return ORDER.compare(this, other);
    }
}
