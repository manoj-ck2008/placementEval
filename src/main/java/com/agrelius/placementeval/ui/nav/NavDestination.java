package com.agrelius.placementeval.ui.nav;

import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Canonical navigation destinations across Candidate and Evaluator modes.
 */
public enum NavDestination {
    DASHBOARD("dashboard", "Readiness Hub", VectorIcons.IconId.DASHBOARD, Audience.CANDIDATE),
    ASSESSMENT_ARENA("assessment", "Assessment Arena", VectorIcons.IconId.QUIZ, Audience.CANDIDATE),
    SCORECARD("scorecard", "Scorecard", VectorIcons.IconId.TIMER, Audience.CANDIDATE),
    SOLUTION_REVIEW("review", "Solution Review", VectorIcons.IconId.REVIEW, Audience.CANDIDATE),
    COMPANY_MATCHER("companies", "Company Cutoffs", VectorIcons.IconId.COMPANIES, Audience.CANDIDATE),
    PORTFOLIO_HUB("portfolio", "Portfolio Hub", VectorIcons.IconId.PORTFOLIO, Audience.CANDIDATE),
    ATTEMPT_HISTORY("history", "Attempt History", VectorIcons.IconId.HISTORY, Audience.CANDIDATE),

    ADMIN_STUDIO("admin-studio", "Admin Studio", VectorIcons.IconId.ADMIN, Audience.EVALUATOR),
    ADMIN_HEATMAP("cohort-heatmap", "Cohort Analytics", VectorIcons.IconId.DASHBOARD, Audience.EVALUATOR),
    ADMIN_VERIFICATION("verify-portfolios", "Verify Portfolios", VectorIcons.IconId.VERIFIED, Audience.EVALUATOR),

    LEADERBOARD("leaderboard", "Batch Leaderboard", VectorIcons.IconId.LEADERBOARD, Audience.BOTH);

    public enum Audience {
        CANDIDATE,
        EVALUATOR,
        BOTH
    }

    private final String id;
    private final String label;
    private final VectorIcons.IconId iconId;
    private final Audience audience;

    NavDestination(String id, String label, VectorIcons.IconId iconId, Audience audience) {
        this.id = id;
        this.label = label;
        this.iconId = iconId;
        this.audience = audience;
    }

    public String id() {
        return id;
    }

    public String label() {
        return label;
    }

    public VectorIcons.IconId iconId() {
        return iconId;
    }

    public Audience audience() {
        return audience;
    }

    public boolean supportsCandidate() {
        return audience == Audience.CANDIDATE || audience == Audience.BOTH;
    }

    public boolean supportsEvaluator() {
        return audience == Audience.EVALUATOR || audience == Audience.BOTH;
    }

    public static List<NavDestination> forCandidate() {
        List<NavDestination> list = new ArrayList<>();
        for (NavDestination dest : values()) {
            if (dest.supportsCandidate()) {
                list.add(dest);
            }
        }
        return Collections.unmodifiableList(list);
    }

    public static List<NavDestination> forEvaluator() {
        List<NavDestination> list = new ArrayList<>();
        for (NavDestination dest : values()) {
            if (dest.supportsEvaluator()) {
                list.add(dest);
            }
        }
        return Collections.unmodifiableList(list);
    }

    public static List<NavDestination> forMode(boolean evaluatorMode) {
        return evaluatorMode ? forEvaluator() : forCandidate();
    }

    public static Optional<NavDestination> fromId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        for (NavDestination dest : values()) {
            if (dest.id.equalsIgnoreCase(id)) {
                return Optional.of(dest);
            }
        }
        return Optional.empty();
    }
}
