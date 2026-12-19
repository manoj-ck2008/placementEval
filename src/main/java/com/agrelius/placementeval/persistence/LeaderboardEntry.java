package com.agrelius.placementeval.persistence;

import com.agrelius.placementeval.domain.ReadinessBand;
import java.util.Objects;
import java.util.UUID;

/**
 * Ranked candidate row produced by the DENSE_RANK() batch leaderboard SQL query.
 */
public final class LeaderboardEntry implements Comparable<LeaderboardEntry> {

    private final int batchRank;
    private final UUID userId;
    private final String rollNumber;
    private final String fullName;
    private final String batchCode;
    private final String department;
    private final double cgpa;
    private final UUID attemptId;
    private final double testScorePct;
    private final double portfolioScorePct;
    private final double compositePri;
    private final ReadinessBand readinessBand;
    private final int projectCount;
    private final int verifiedProjectCount;

    public LeaderboardEntry(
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
    ) {
        if (batchRank < 1) {
            throw new IllegalArgumentException("batchRank must be >= 1: " + batchRank);
        }
        this.batchRank = batchRank;
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.rollNumber = Objects.requireNonNull(rollNumber, "rollNumber must not be null");
        this.fullName = Objects.requireNonNull(fullName, "fullName must not be null");
        this.batchCode = Objects.requireNonNull(batchCode, "batchCode must not be null");
        this.department = Objects.requireNonNull(department, "department must not be null");
        this.cgpa = cgpa;
        this.attemptId = Objects.requireNonNull(attemptId, "attemptId must not be null");
        this.testScorePct = testScorePct;
        this.portfolioScorePct = portfolioScorePct;
        this.compositePri = compositePri;
        this.readinessBand = Objects.requireNonNull(readinessBand, "readinessBand must not be null");
        this.projectCount = projectCount;
        this.verifiedProjectCount = verifiedProjectCount;
    }

    public int batchRank() {
        return batchRank;
    }

    public UUID userId() {
        return userId;
    }

    public String rollNumber() {
        return rollNumber;
    }

    public String fullName() {
        return fullName;
    }

    public String batchCode() {
        return batchCode;
    }

    public String department() {
        return department;
    }

    public double cgpa() {
        return cgpa;
    }

    public UUID attemptId() {
        return attemptId;
    }

    public double testScorePct() {
        return testScorePct;
    }

    public double portfolioScorePct() {
        return portfolioScorePct;
    }

    public double compositePri() {
        return compositePri;
    }

    public ReadinessBand readinessBand() {
        return readinessBand;
    }

    public int projectCount() {
        return projectCount;
    }

    public int verifiedProjectCount() {
        return verifiedProjectCount;
    }

    @Override
    public int compareTo(LeaderboardEntry other) {
        int rankCmp = Integer.compare(this.batchRank, other.batchRank);
        if (rankCmp != 0) {
            return rankCmp;
        }
        int priCmp = Double.compare(other.compositePri, this.compositePri);
        if (priCmp != 0) {
            return priCmp;
        }
        int rollCmp = this.rollNumber.compareTo(other.rollNumber);
        if (rollCmp != 0) {
            return rollCmp;
        }
        return this.userId.compareTo(other.userId);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof LeaderboardEntry)) {
            return false;
        }
        LeaderboardEntry that = (LeaderboardEntry) other;
        return batchRank == that.batchRank
                && Double.compare(cgpa, that.cgpa) == 0
                && Double.compare(testScorePct, that.testScorePct) == 0
                && Double.compare(portfolioScorePct, that.portfolioScorePct) == 0
                && Double.compare(compositePri, that.compositePri) == 0
                && projectCount == that.projectCount
                && verifiedProjectCount == that.verifiedProjectCount
                && Objects.equals(userId, that.userId)
                && Objects.equals(rollNumber, that.rollNumber)
                && Objects.equals(fullName, that.fullName)
                && Objects.equals(batchCode, that.batchCode)
                && Objects.equals(department, that.department)
                && Objects.equals(attemptId, that.attemptId)
                && readinessBand == that.readinessBand;
    }

    @Override
    public int hashCode() {
        return Objects.hash(batchRank, userId, rollNumber, fullName, batchCode, department,
                cgpa, attemptId, testScorePct, portfolioScorePct, compositePri, readinessBand,
                projectCount, verifiedProjectCount);
    }

    @Override
    public String toString() {
        return "LeaderboardEntry[batchRank=" + batchRank + ", rollNumber=" + rollNumber + ", compositePri=" + compositePri + "]";
    }
}
