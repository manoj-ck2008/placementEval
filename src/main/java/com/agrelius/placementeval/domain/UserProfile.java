package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable candidate or evaluator profile aligned with the users table.
 */
public record UserProfile(
        UUID id,
        String email,
        String rollNumber,
        String fullName,
        UserRole role,
        String batchCode,
        String department,
        double cgpa,
        String passwordHash,
        String passwordSalt,
        Instant createdAt
) {
    public UserProfile {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(email, "email must not be null");
        Objects.requireNonNull(rollNumber, "rollNumber must not be null");
        Objects.requireNonNull(fullName, "fullName must not be null");
        Objects.requireNonNull(role, "role must not be null");
        Objects.requireNonNull(batchCode, "batchCode must not be null");
        Objects.requireNonNull(department, "department must not be null");
        if (!Double.isFinite(cgpa) || cgpa < 0.0 || cgpa > 10.0) {
            throw new IllegalArgumentException("cgpa must be between 0.0 and 10.0: " + cgpa);
        }
        Objects.requireNonNull(passwordHash, "passwordHash must not be null");
        Objects.requireNonNull(passwordSalt, "passwordSalt must not be null");
        createdAt = createdAt != null ? createdAt : Instant.now();
    }
}
