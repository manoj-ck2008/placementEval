package com.agrelius.placementeval.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Target hiring company profile aligned with the companies table.
 */
public record Company(
        UUID id,
        String name,
        String tier,
        String industry,
        String hiringCycle,
        String overview
) {
    public Company {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(tier, "tier must not be null");
        Objects.requireNonNull(industry, "industry must not be null");
        Objects.requireNonNull(hiringCycle, "hiringCycle must not be null");
        Objects.requireNonNull(overview, "overview must not be null");
    }
}
