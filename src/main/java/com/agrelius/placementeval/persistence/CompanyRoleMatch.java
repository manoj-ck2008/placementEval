package com.agrelius.placementeval.persistence;

import com.agrelius.placementeval.domain.Company;
import com.agrelius.placementeval.domain.CompanyRole;
import java.util.List;
import java.util.Objects;

/**
 * SQL-joined eligibility evaluation comparing a candidate against a target company role and its topic cutoffs.
 */
public record CompanyRoleMatch(
        Company company,
        CompanyRole role,
        double candidatePri,
        double candidateCgpa,
        double priGap,
        double cgpaGap,
        double maxTopicDeficitPct,
        List<TopicCutoffGap> topicGaps,
        boolean preferredProjectMatched,
        boolean eligibleNow
) {
    public CompanyRoleMatch {
        Objects.requireNonNull(company, "company must not be null");
        Objects.requireNonNull(role, "role must not be null");
        topicGaps = topicGaps != null ? List.copyOf(topicGaps) : List.of();
    }

    public double maxOverallDeficitPct() {
        return Math.max(priGap, maxTopicDeficitPct);
    }
}
