package com.agrelius.placementeval.auth;

import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.domain.UserRole;
import java.util.Objects;
import com.agrelius.placementeval.exceptions.UnauthorizedRoleException;

/**
 * Thread-safe active user session context with role-based access control guards.
 */
public final class SessionContext {

    private UserProfile activeUser;

    public synchronized void startSession(UserProfile user) {
        this.activeUser = Objects.requireNonNull(user, "user must not be null");
    }

    public synchronized void clearSession() {
        this.activeUser = null;
    }

    public synchronized UserProfile currentUser() {
        return activeUser;
    }

    public synchronized boolean isSignedIn() {
        return activeUser != null;
    }

    public synchronized boolean isEvaluator() {
        return activeUser != null && activeUser.role() == UserRole.EVALUATOR;
    }

    public synchronized boolean isCandidate() {
        return activeUser != null && activeUser.role() == UserRole.CANDIDATE;
    }

    public synchronized UserProfile requireSignedIn() {
        if (activeUser == null) {
            throw new UnauthorizedRoleException("Authentication required before accessing workspace.");
        }
        return activeUser;
    }

    public synchronized UserProfile requireEvaluator() {
        UserProfile user = requireSignedIn();
        if (!user.role().isEvaluator()) {
            throw new UnauthorizedRoleException("Evaluator role is required for Admin Studio actions.");
        }
        return user;
    }

    public synchronized UserProfile requireCandidate() {
        UserProfile user = requireSignedIn();
        if (user.role() != UserRole.CANDIDATE) {
            throw new UnauthorizedRoleException("Candidate role is required for this workflow.");
        }
        return user;
    }

    public synchronized void updateActiveUser(UserProfile updated) {
        Objects.requireNonNull(updated, "updated must not be null");
        if (activeUser != null && activeUser.id().equals(updated.id())) {
            this.activeUser = updated;
        }
    }
}
