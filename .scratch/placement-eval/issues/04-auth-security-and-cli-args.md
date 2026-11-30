# Ticket 04: Authentication, Role Access Control & CLI Bootstrapper

- **Status**: `blocked`
- **Triage Label**: `domain-core`
- **Blocked by**: `03`

## Allowed Files
- `src/main/java/com/agrelius/placementeval/auth/**`
- `src/main/java/com/agrelius/placementeval/cli/**`
- `src/test/java/com/agrelius/placementeval/auth/**`
- `src/test/java/com/agrelius/placementeval/cli/**`

## Java Rubric Coverage
- **Unit 1**: Command-line arguments parsing (`CliArguments` handling `--mode=admin`, `--mode=student`, `--offline`, `--seed-demo`).
- **Unit 3 & 4**: Secure string/char[] handling, custom security/validation exceptions, `UserRole` enum access control.

## Acceptance Criteria
1. Implement `PasswordHasher` using `PBKDF2WithHmacSHA256` with random 16-byte salt and constant-time comparison.
2. Implement `AuthService` backed by `PlacementRepository` supporting Candidate registration, email/roll-number sign-in, Evaluator role verification, and 1-click Demo Student / Demo Evaluator sign-in.
3. Ensure seeded demo credentials in `V002__seed_catalog.sql` authenticate cleanly through `AuthService` (verify or bootstrap matching PBKDF2 hashes).
4. Implement `SessionContext` holding the active `UserProfile` and enforcing Evaluator-only guards for Admin Studio actions.
5. Implement `CliArguments` parsing `main(String[] args)` flags cleanly with unit tests covering all combinations.

## Verification Command
```powershell
.\gradlew.bat test --tests "com.agrelius.placementeval.auth.*" --tests "com.agrelius.placementeval.cli.*"
```
