package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable candidate or evaluator profile aligned with the users table.
 */
public final class UserProfile {

    private final UUID id;
    private final String email;
    private final String rollNumber;
    private final String fullName;
    private final UserRole role;
    private final String batchCode;
    private final String department;
    private final double cgpa;
    private final String passwordHash;
    private final String passwordSalt;
    private final Instant createdAt;

    public UserProfile(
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
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.email = Objects.requireNonNull(email, "email must not be null");
        this.rollNumber = Objects.requireNonNull(rollNumber, "rollNumber must not be null");
        this.fullName = Objects.requireNonNull(fullName, "fullName must not be null");
        this.role = Objects.requireNonNull(role, "role must not be null");
        this.batchCode = Objects.requireNonNull(batchCode, "batchCode must not be null");
        this.department = Objects.requireNonNull(department, "department must not be null");
        if (!Double.isFinite(cgpa) || cgpa < 0.0 || cgpa > 10.0) {
            throw new IllegalArgumentException("cgpa must be between 0.0 and 10.0: " + cgpa);
        }
        this.cgpa = cgpa;
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash must not be null");
        this.passwordSalt = Objects.requireNonNull(passwordSalt, "passwordSalt must not be null");
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public UUID id() {
        return id;
    }

    public String email() {
        return email;
    }

    public String rollNumber() {
        return rollNumber;
    }

    public String fullName() {
        return fullName;
    }

    public UserRole role() {
        return role;
    }

    public String batchCode() {
        return batchCode;
    }

    public String department() {
        return department;
    }

    public double cgpa() {
        return cgpa;
    }

    public String passwordHash() {
        return passwordHash;
    }

    public String passwordSalt() {
        return passwordSalt;
    }

    public Instant createdAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof UserProfile)) {
            return false;
        }
        UserProfile that = (UserProfile) other;
        return Double.compare(cgpa, that.cgpa) == 0
                && Objects.equals(id, that.id)
                && Objects.equals(email, that.email)
                && Objects.equals(rollNumber, that.rollNumber)
                && Objects.equals(fullName, that.fullName)
                && role == that.role
                && Objects.equals(batchCode, that.batchCode)
                && Objects.equals(department, that.department)
                && Objects.equals(passwordHash, that.passwordHash)
                && Objects.equals(passwordSalt, that.passwordSalt)
                && Objects.equals(createdAt, that.createdAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, email, rollNumber, fullName, role, batchCode,
                department, cgpa, passwordHash, passwordSalt, createdAt);
    }

    @Override
    public String toString() {
        return "UserProfile[id=" + id + ", rollNumber=" + rollNumber + ", role=" + role + "]";
    }
}
