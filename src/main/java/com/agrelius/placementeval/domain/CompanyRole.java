package com.agrelius.placementeval.domain;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Target role hiring cutoff profile for a specific company.
 */
public record CompanyRole(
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
    public CompanyRole {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(companyId, "companyId must not be null");
        Objects.requireNonNull(roleTitle, "roleTitle must not be null");
        if (!Double.isFinite(minPri) || minPri < 0.0 || minPri > 100.0) {
            throw new IllegalArgumentException("minPri must be in [0, 100]: " + minPri);
        }
        if (!Double.isFinite(minCgpa) || minCgpa < 0.0 || minCgpa > 10.0) {
            throw new IllegalArgumentException("minCgpa must be in [0, 10]: " + minCgpa);
        }
        Objects.requireNonNull(preferredProjectType, "preferredProjectType must not be null");
        Objects.requireNonNull(requiredStack, "requiredStack must not be null");
        Objects.requireNonNull(ctcBand, "ctcBand must not be null");
        Objects.requireNonNull(recommendedCourses, "recommendedCourses must not be null");
        topicCutoffs = topicCutoffs != null ? List.copyOf(topicCutoffs) : List.of();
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
        this(id, companyId, roleTitle, minPri, minCgpa, preferredProjectType, requiredStack, ctcBand, recommendedCourses, List.of());
    }
}
