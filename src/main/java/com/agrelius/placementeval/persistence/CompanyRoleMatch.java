package com.agrelius.placementeval.persistence;

import com.agrelius.placementeval.domain.Company;
import com.agrelius.placementeval.domain.CompanyRole;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * SQL-joined eligibility evaluation comparing a candidate against a target company role and its topic cutoffs.
 */
public final class CompanyRoleMatch {

    private final Company company;
    private final CompanyRole role;
    private final double candidatePri;
    private final double candidateCgpa;
    private final double priGap;
    private final double cgpaGap;
    private final double maxTopicDeficitPct;
    private final List<TopicCutoffGap> topicGaps;
    private final boolean preferredProjectMatched;
    private final boolean eligibleNow;

    public CompanyRoleMatch(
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
        this.company = Objects.requireNonNull(company, "company must not be null");
        this.role = Objects.requireNonNull(role, "role must not be null");
        this.candidatePri = candidatePri;
        this.candidateCgpa = candidateCgpa;
        this.priGap = priGap;
        this.cgpaGap = cgpaGap;
        this.maxTopicDeficitPct = maxTopicDeficitPct;
        this.topicGaps = topicGaps != null
                ? Collections.unmodifiableList(new ArrayList<>(topicGaps))
                : Collections.emptyList();
        this.preferredProjectMatched = preferredProjectMatched;
        this.eligibleNow = eligibleNow;
    }

    public Company company() {
        return company;
    }

    public CompanyRole role() {
        return role;
    }

    public double candidatePri() {
        return candidatePri;
    }

    public double candidateCgpa() {
        return candidateCgpa;
    }

    public double priGap() {
        return priGap;
    }

    public double cgpaGap() {
        return cgpaGap;
    }

    public double maxTopicDeficitPct() {
        return maxTopicDeficitPct;
    }

    public List<TopicCutoffGap> topicGaps() {
        return topicGaps;
    }

    public boolean preferredProjectMatched() {
        return preferredProjectMatched;
    }

    public boolean eligibleNow() {
        return eligibleNow;
    }

    public double maxOverallDeficitPct() {
        return Math.max(priGap, maxTopicDeficitPct);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CompanyRoleMatch)) {
            return false;
        }
        CompanyRoleMatch that = (CompanyRoleMatch) other;
        return Double.compare(candidatePri, that.candidatePri) == 0
                && Double.compare(candidateCgpa, that.candidateCgpa) == 0
                && Double.compare(priGap, that.priGap) == 0
                && Double.compare(cgpaGap, that.cgpaGap) == 0
                && Double.compare(maxTopicDeficitPct, that.maxTopicDeficitPct) == 0
                && preferredProjectMatched == that.preferredProjectMatched
                && eligibleNow == that.eligibleNow
                && Objects.equals(company, that.company)
                && Objects.equals(role, that.role)
                && Objects.equals(topicGaps, that.topicGaps);
    }

    @Override
    public int hashCode() {
        return Objects.hash(company, role, candidatePri, candidateCgpa, priGap, cgpaGap,
                maxTopicDeficitPct, topicGaps, preferredProjectMatched, eligibleNow);
    }

    @Override
    public String toString() {
        return "CompanyRoleMatch[company=" + company.name() + ", role=" + role.roleTitle() + ", eligibleNow=" + eligibleNow + "]";
    }
}
