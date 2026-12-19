package com.agrelius.placementeval.auth;

import com.agrelius.placementeval.exceptions.DuplicateAttemptException;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.domain.UserRole;
import com.agrelius.placementeval.interfaces.PlacementRepository;
import java.time.Instant;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import com.agrelius.placementeval.exceptions.AuthenticationException;
import com.agrelius.placementeval.exceptions.UnauthorizedRoleException;

/**
 * Application authentication service backed by PlacementRepository and PBKDF2 password verification.
 */
public final class AuthService {

    public static final String DEMO_CANDIDATE_EMAIL = "aarav.sharma@meridian.edu";
    public static final String DEMO_CANDIDATE_PASSWORD = "Student@2026";
    public static final String DEMO_EVALUATOR_EMAIL = "evaluator@meridian.edu";
    public static final String DEMO_EVALUATOR_PASSWORD = "Evaluator@2026";

    private static final int MIN_PASSWORD_LENGTH = 6;

    private final PlacementRepository repository;
    private final PasswordHasher passwordHasher;

    public AuthService(PlacementRepository repository) {
        this(repository, new PasswordHasher());
    }

    public AuthService(PlacementRepository repository, PasswordHasher passwordHasher) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher must not be null");
    }

    public UserProfile registerCandidate(
            String email,
            String rollNumber,
            String fullName,
            String batchCode,
            String department,
            double cgpa,
            String rawPassword
    ) {
        if (rawPassword == null) {
            throw new AuthenticationException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        char[] chars = rawPassword.toCharArray();
        try {
            return registerCandidate(email, rollNumber, fullName, batchCode, department, cgpa, chars);
        } finally {
            Arrays.fill(chars, '\0');
        }
    }

    public UserProfile registerCandidate(
            String email,
            String rollNumber,
            String fullName,
            String batchCode,
            String department,
            double cgpa,
            char[] rawPassword
    ) {
        String normalizedEmail = requireValidEmail(email);
        String cleanRoll = requireNonBlank(rollNumber, "Roll number").toUpperCase(Locale.ROOT);
        String cleanName = requireNonBlank(fullName, "Full name");
        String cleanBatch = requireNonBlank(batchCode, "Batch code");
        String cleanDept = requireNonBlank(department, "Department");
        if (!Double.isFinite(cgpa) || cgpa < 0.0 || cgpa > 10.0) {
            throw new AuthenticationException("CGPA must be between 0.00 and 10.00.");
        }
        if (rawPassword == null || rawPassword.length < MIN_PASSWORD_LENGTH) {
            throw new AuthenticationException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        if (repository.findUserByEmail(normalizedEmail) != null) {
            throw new AuthenticationException("An account already exists with email: " + normalizedEmail);
        }
        if (repository.findUserByRollNumber(cleanRoll) != null) {
            throw new AuthenticationException("An account already exists with roll number: " + cleanRoll);
        }

        PasswordHasher.HashedPassword hashed = passwordHasher.hash(rawPassword);
        UserProfile profile = new UserProfile(
                UUID.randomUUID(),
                normalizedEmail,
                cleanRoll,
                cleanName,
                UserRole.CANDIDATE,
                cleanBatch,
                cleanDept,
                cgpa,
                hashed.hashBase64(),
                hashed.saltBase64(),
                Instant.now()
        );
        try {
            return repository.createUser(profile);
        } catch (DuplicateAttemptException ex) {
            throw new AuthenticationException("Candidate email or roll number is already registered.", ex);
        }
    }

    public UserProfile signIn(String emailOrRollNumber, String password) {
        if (password == null) {
            throw new AuthenticationException("Invalid credentials.");
        }
        char[] chars = password.toCharArray();
        try {
            return signIn(emailOrRollNumber, chars);
        } finally {
            Arrays.fill(chars, '\0');
        }
    }

    public UserProfile signIn(String emailOrRollNumber, char[] password) {
        if (emailOrRollNumber == null || emailOrRollNumber.isBlank() || password == null || password.length == 0) {
            throw new AuthenticationException("Email or roll number and password are required.");
        }
        UserProfile user = repository.findUserByEmailOrRollNumber(emailOrRollNumber.trim());
        if (user == null) {
            throw new AuthenticationException("Invalid credentials.");
        }

        if (!passwordHasher.verify(password, user.passwordHash(), user.passwordSalt())) {
            throw new AuthenticationException("Invalid credentials.");
        }
        return user;
    }

    public UserProfile signInAsEvaluator(String emailOrRollNumber, String password) {
        if (password == null) {
            throw new AuthenticationException("Invalid credentials.");
        }
        char[] chars = password.toCharArray();
        try {
            return signInAsEvaluator(emailOrRollNumber, chars);
        } finally {
            Arrays.fill(chars, '\0');
        }
    }

    public UserProfile signInAsEvaluator(String emailOrRollNumber, char[] password) {
        UserProfile user = signIn(emailOrRollNumber, password);
        if (!user.role().isEvaluator()) {
            throw new UnauthorizedRoleException("Evaluator privileges required for Admin Studio access.");
        }
        return user;
    }

    public UserProfile signInDemoCandidate() {
        return signIn(DEMO_CANDIDATE_EMAIL, DEMO_CANDIDATE_PASSWORD);
    }

    public UserProfile signInDemoEvaluator() {
        return signInAsEvaluator(DEMO_EVALUATOR_EMAIL, DEMO_EVALUATOR_PASSWORD);
    }

    private static String requireValidEmail(String rawEmail) {
        String email = requireNonBlank(rawEmail, "Email").toLowerCase(Locale.ROOT);
        int at = email.indexOf('@');
        int dot = email.lastIndexOf('.');
        if (at <= 0 || dot <= at + 1 || dot >= email.length() - 1) {
            throw new AuthenticationException("Please enter a valid email address.");
        }
        return email;
    }

    private static String requireNonBlank(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new AuthenticationException(label + " is required.");
        }
        return value.trim();
    }
}
