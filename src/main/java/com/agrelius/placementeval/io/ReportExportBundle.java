package com.agrelius.placementeval.io;

import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.persistence.CompanyRoleMatch;
import com.agrelius.placementeval.persistence.LeaderboardEntry;
import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Self-contained DTO bundling candidate profile, PRI report, portfolio artifacts,
 * matched company roles, and batch leaderboard entries for UI-decoupled report export.
 */
public final class ReportExportBundle {

    private final UserProfile candidate;
    private final PlacementReadinessReport report;
    private final List<PortfolioArtifact> portfolioArtifacts;
    private final List<CompanyRoleMatch> companyMatches;
    private final List<LeaderboardEntry> leaderboard;
    private final Instant exportedAt;

    public ReportExportBundle(
            UserProfile candidate,
            PlacementReadinessReport report,
            List<PortfolioArtifact> portfolioArtifacts,
            List<CompanyRoleMatch> companyMatches,
            List<LeaderboardEntry> leaderboard,
            Instant exportedAt
    ) {
        this.candidate = Objects.requireNonNull(candidate, "candidate must not be null");
        this.report = Objects.requireNonNull(report, "report must not be null");
        this.portfolioArtifacts = portfolioArtifacts != null
                ? Collections.unmodifiableList(new ArrayList<>(portfolioArtifacts))
                : Collections.emptyList();
        this.companyMatches = companyMatches != null
                ? Collections.unmodifiableList(new ArrayList<>(companyMatches))
                : Collections.emptyList();
        this.leaderboard = leaderboard != null
                ? Collections.unmodifiableList(new ArrayList<>(leaderboard))
                : Collections.emptyList();
        this.exportedAt = exportedAt != null ? exportedAt : Instant.now();
    }

    public ReportExportBundle(
            UserProfile candidate,
            PlacementReadinessReport report,
            List<PortfolioArtifact> portfolioArtifacts,
            List<CompanyRoleMatch> companyMatches,
            List<LeaderboardEntry> leaderboard
    ) {
        this(candidate, report, portfolioArtifacts, companyMatches, leaderboard, Instant.now());
    }

    public UserProfile candidate() {
        return candidate;
    }

    public PlacementReadinessReport report() {
        return report;
    }

    public List<PortfolioArtifact> portfolioArtifacts() {
        return portfolioArtifacts;
    }

    public List<CompanyRoleMatch> companyMatches() {
        return companyMatches;
    }

    public List<LeaderboardEntry> leaderboard() {
        return leaderboard;
    }

    public Instant exportedAt() {
        return exportedAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ReportExportBundle)) {
            return false;
        }
        ReportExportBundle that = (ReportExportBundle) other;
        return Objects.equals(candidate, that.candidate)
                && Objects.equals(report, that.report)
                && Objects.equals(portfolioArtifacts, that.portfolioArtifacts)
                && Objects.equals(companyMatches, that.companyMatches)
                && Objects.equals(leaderboard, that.leaderboard)
                && Objects.equals(exportedAt, that.exportedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(candidate, report, portfolioArtifacts, companyMatches, leaderboard, exportedAt);
    }

    @Override
    public String toString() {
        return "ReportExportBundle[candidate=" + candidate.rollNumber() + ", exportedAt=" + exportedAt + "]";
    }
}
