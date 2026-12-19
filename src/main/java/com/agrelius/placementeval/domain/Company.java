package com.agrelius.placementeval.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Target hiring company profile aligned with the companies table.
 */
public final class Company {

    private final UUID id;
    private final String name;
    private final String tier;
    private final String industry;
    private final String hiringCycle;
    private final String overview;

    public Company(
            UUID id,
            String name,
            String tier,
            String industry,
            String hiringCycle,
            String overview
    ) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.tier = Objects.requireNonNull(tier, "tier must not be null");
        this.industry = Objects.requireNonNull(industry, "industry must not be null");
        this.hiringCycle = Objects.requireNonNull(hiringCycle, "hiringCycle must not be null");
        this.overview = Objects.requireNonNull(overview, "overview must not be null");
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String tier() {
        return tier;
    }

    public String industry() {
        return industry;
    }

    public String hiringCycle() {
        return hiringCycle;
    }

    public String overview() {
        return overview;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Company)) {
            return false;
        }
        Company that = (Company) other;
        return Objects.equals(id, that.id)
                && Objects.equals(name, that.name)
                && Objects.equals(tier, that.tier)
                && Objects.equals(industry, that.industry)
                && Objects.equals(hiringCycle, that.hiringCycle)
                && Objects.equals(overview, that.overview);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, tier, industry, hiringCycle, overview);
    }

    @Override
    public String toString() {
        return "Company[id=" + id + ", name=" + name + ", tier=" + tier + "]";
    }
}
