package com.agrelius.placementeval.io;

import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.persistence.CompanyRoleMatch;
import com.agrelius.placementeval.persistence.LeaderboardEntry;
import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Self-contained DTO bundling candidate profile, PRI report, portfolio artifacts,
 * matched company roles, and batch leaderboard entries for UI-decoupled report export.
 */
public record ReportExportBundle(
        UserProfile candidate,
        PlacementReadinessReport report,
        List<PortfolioArtifact> portfolioArtifacts,
        List<CompanyRoleMatch> companyMatches,
        List<LeaderboardEntry> leaderboard,
        Instant exportedAt
) {
    public ReportExportBundle {
        Objects.requireNonNull(candidate, "candidate must not be null");
        Objects.requireNonNull(report, "report must not be null");
        portfolioArtifacts = portfolioArtifacts != null ? List.copyOf(portfolioArtifacts) : List.of();
        companyMatches = companyMatches != null ? List.copyOf(companyMatches) : List.of();
        leaderboard = leaderboard != null ? List.copyOf(leaderboard) : List.of();
        exportedAt = exportedAt != null ? exportedAt : Instant.now();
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
}
