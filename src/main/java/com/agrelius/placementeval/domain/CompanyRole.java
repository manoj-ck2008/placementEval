package com.agrelius.placementeval.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Target role hiring cutoff profile for a specific company.
 */
public final class CompanyRole {

    private final UUID id;
    private final UUID companyId;
    private final String roleTitle;
    private final double minPri;
    private final double minCgpa;
    private final ProjectType preferredProjectType;
    private final String requiredStack;
    private final String ctcBand;
    private final String recommendedCourses;
    private final List<RoleTopicCutoff> topicCutoffs;

    public CompanyRole(
            UUID id,
            UUID companyId,
            String roleTitle,
            double minPri,
            double minCgpa,
            ProjectType preferredProjectType,
            String requiredStack,
            String ctcBand,
            String recommendedCourses,
            List<RoleTopicCutoff> topicCutoffs
    ) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.companyId = Objects.requireNonNull(companyId, "companyId must not be null");
        this.roleTitle = Objects.requireNonNull(roleTitle, "roleTitle must not be null");
        if (!Double.isFinite(minPri) || minPri < 0.0 || minPri > 100.0) {
            throw new IllegalArgumentException("minPri must be in [0, 100]: " + minPri);
        }
        if (!Double.isFinite(minCgpa) || minCgpa < 0.0 || minCgpa > 10.0) {
            throw new IllegalArgumentException("minCgpa must be in [0, 10]: " + minCgpa);
        }
        this.minPri = minPri;
        this.minCgpa = minCgpa;
        this.preferredProjectType = Objects.requireNonNull(preferredProjectType, "preferredProjectType must not be null");
        this.requiredStack = Objects.requireNonNull(requiredStack, "requiredStack must not be null");
        this.ctcBand = Objects.requireNonNull(ctcBand, "ctcBand must not be null");
        this.recommendedCourses = Objects.requireNonNull(recommendedCourses, "recommendedCourses must not be null");
        this.topicCutoffs = topicCutoffs != null
                ? Collections.unmodifiableList(new ArrayList<>(topicCutoffs))
                : Collections.emptyList();
    }

    public CompanyRole(
            UUID id,
            UUID companyId,
            String roleTitle,
            double minPri,
            double minCgpa,
            ProjectType preferredProjectType,
            String requiredStack,
            String ctcBand,
            String recommendedCourses
    ) {
        this(id, companyId, roleTitle, minPri, minCgpa, preferredProjectType,
                requiredStack, ctcBand, recommendedCourses, Collections.emptyList());
    }

    public UUID id() {
        return id;
    }

    public UUID companyId() {
        return companyId;
    }

    public String roleTitle() {
        return roleTitle;
    }

    public double minPri() {
        return minPri;
    }

    public double minCgpa() {
        return minCgpa;
    }

    public ProjectType preferredProjectType() {
        return preferredProjectType;
    }

    public String requiredStack() {
        return requiredStack;
    }

    public String ctcBand() {
        return ctcBand;
    }

    public String recommendedCourses() {
        return recommendedCourses;
    }

    public List<RoleTopicCutoff> topicCutoffs() {
        return topicCutoffs;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CompanyRole)) {
            return false;
        }
        CompanyRole that = (CompanyRole) other;
        return Double.compare(minPri, that.minPri) == 0
                && Double.compare(minCgpa, that.minCgpa) == 0
                && Objects.equals(id, that.id)
                && Objects.equals(companyId, that.companyId)
                && Objects.equals(roleTitle, that.roleTitle)
                && preferredProjectType == that.preferredProjectType
                && Objects.equals(requiredStack, that.requiredStack)
                && Objects.equals(ctcBand, that.ctcBand)
                && Objects.equals(recommendedCourses, that.recommendedCourses)
                && Objects.equals(topicCutoffs, that.topicCutoffs);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, companyId, roleTitle, minPri, minCgpa, preferredProjectType,
                requiredStack, ctcBand, recommendedCourses, topicCutoffs);
    }

    @Override
    public String toString() {
        return "CompanyRole[id=" + id + ", roleTitle=" + roleTitle + ", minPri=" + minPri + "]";
    }
}
