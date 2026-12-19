package com.agrelius.placementeval.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.domain.UserRole;
import com.agrelius.placementeval.db.DatabaseConfig;
import com.agrelius.placementeval.db.JdbcConnectionPool;
import com.agrelius.placementeval.db.JdbcPlacementRepository;
import com.agrelius.placementeval.db.SchemaMigrationRunner;
import java.util.Arrays;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.agrelius.placementeval.exceptions.AuthenticationException;
import com.agrelius.placementeval.exceptions.UnauthorizedRoleException;

/**
 * Unit and integration tests for PasswordHasher, AuthService, and SessionContext.
 */
class AuthServiceAndPasswordHasherTest {

    private JdbcConnectionPool pool;
    private JdbcPlacementRepository repository;
    private PasswordHasher hasher;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        DatabaseConfig config = DatabaseConfig.h2InMemory("auth_test_" + System.nanoTime(), 4);
        pool = new JdbcConnectionPool(config);
        new SchemaMigrationRunner(pool).migrate();
        repository = new JdbcPlacementRepository(pool);
        hasher = new PasswordHasher();
        authService = new AuthService(repository, hasher);
    }

    @AfterEach
    void tearDown() {
        if (pool != null) {
            pool.close();
        }
    }

    @Test
    void passwordHasherGeneratesRandomSaltsAndVerifiesInConstantTime() {
        char[] raw = "StrongPass#2026".toCharArray();
        PasswordHasher.HashedPassword h1 = hasher.hash(raw);
        PasswordHasher.HashedPassword h2 = hasher.hash(raw);

        assertNotEquals(h1.saltBase64(), h2.saltBase64());
        assertNotEquals(h1.hashBase64(), h2.hashBase64());

        assertTrue(hasher.verify("StrongPass#2026", h1.hashBase64(), h1.saltBase64()));
        assertTrue(hasher.verify("StrongPass#2026", h2.hashBase64(), h2.saltBase64()));
        assertFalse(hasher.verify("WrongPass#2026", h1.hashBase64(), h1.saltBase64()));
    }

    @Test
    void seededDemoCredentialsAuthenticateThroughPbkdf2() {
        UserProfile demoStudent = authService.signInDemoCandidate();
        assertEquals("aarav.sharma@meridian.edu", demoStudent.email());
        assertEquals(UserRole.CANDIDATE, demoStudent.role());

        UserProfile byRoll = authService.signIn("CS2026-001", "Student@2026");
        assertEquals(demoStudent.id(), byRoll.id());

        UserProfile demoEvaluator = authService.signInDemoEvaluator();
        assertEquals("evaluator@meridian.edu", demoEvaluator.email());
        assertEquals(UserRole.EVALUATOR, demoEvaluator.role());

        UserProfile evalByRoll = authService.signInAsEvaluator("ADMIN-001", "Evaluator@2026");
        assertEquals(demoEvaluator.id(), evalByRoll.id());
    }

    @Test
    void candidateRegistrationSignInAndDuplicateValidation() {
        char[] secret = "MeridianPass!99".toCharArray();
        UserProfile registered = authService.registerCandidate(
                "tanvi.rao@meridian.edu",
                "CS2026-088",
                "Tanvi Rao",
                "CS-2026",
                "Computer Science",
                8.82,
                secret
        );

        assertEquals(UserRole.CANDIDATE, registered.role());
        assertEquals("tanvi.rao@meridian.edu", registered.email());

        UserProfile signedIn = authService.signIn("tanvi.rao@meridian.edu", "MeridianPass!99");
        assertEquals(registered.id(), signedIn.id());

        assertThrows(AuthenticationException.class,
                () -> authService.signIn("tanvi.rao@meridian.edu", "IncorrectPassword"));

        assertThrows(AuthenticationException.class,
                () -> authService.registerCandidate(
                        "tanvi.rao@meridian.edu", "CS2026-089", "Duplicate Email",
                        "CS-2026", "CS", 8.0, "ValidPass123".toCharArray()));

        assertThrows(AuthenticationException.class,
                () -> authService.registerCandidate(
                        "other@meridian.edu", "CS2026-088", "Duplicate Roll",
                        "CS-2026", "CS", 8.0, "ValidPass123".toCharArray()));

        assertThrows(AuthenticationException.class,
                () -> authService.registerCandidate(
                        "short@meridian.edu", "CS2026-090", "Short Pass",
                        "CS-2026", "CS", 8.0, "123".toCharArray()));

        // Verify defensive handling does not leave caller secret corrupted unnecessarily
        assertFalse(Arrays.equals(secret, new char[secret.length]));
    }

    @Test
    void sessionContextEnforcesRoleGuards() {
        SessionContext session = new SessionContext();
        assertFalse(session.isSignedIn());
        assertThrows(UnauthorizedRoleException.class, session::requireSignedIn);
        assertThrows(UnauthorizedRoleException.class, session::requireEvaluator);

        UserProfile candidate = authService.signInDemoCandidate();
        session.startSession(candidate);
        assertTrue(session.isSignedIn());
        assertTrue(session.isCandidate());
        assertFalse(session.isEvaluator());
        assertEquals(candidate.id(), session.requireCandidate().id());
        assertThrows(UnauthorizedRoleException.class, session::requireEvaluator);
        assertThrows(UnauthorizedRoleException.class,
                () -> authService.signInAsEvaluator("aarav.sharma@meridian.edu", "Student@2026"));

        UserProfile evaluator = authService.signInDemoEvaluator();
        session.startSession(evaluator);
        assertTrue(session.isEvaluator());
        assertEquals(evaluator.id(), session.requireEvaluator().id());
        assertThrows(UnauthorizedRoleException.class, session::requireCandidate);

        session.clearSession();
        assertFalse(session.isSignedIn());
    }
}
