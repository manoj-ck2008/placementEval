# Ticket 10: Portfolio Proof-of-Work Hub & Batch Leaderboard

- **Status**: `blocked`
- **Triage Label**: `ui-craft`
- **Blocked by**: `02, 03, 06`

## Allowed Files
- `src/main/java/com/agrelius/placementeval/ui/portfolio/**`
- `src/main/java/com/agrelius/placementeval/ui/leaderboard/**`
- `src/test/java/com/agrelius/placementeval/ui/portfolio/**`

## Java Rubric Coverage
- **Unit 3**: `ProofUrlValidator` & `PortfolioValidationException` form validation with inline error feedback.
- **Unit 5**: `TreeSet<LeaderboardEntry>` ranking and `HashSet<String>` unique tech stack extraction.
- **JDBC & Database (6/6)**: Portfolio CRUD persistence + `DENSE_RANK()` batch leaderboard SQL query.

## Acceptance Criteria
1. Implement `PortfolioHubView` allowing Candidates to create, edit, and delete `PortfolioArtifact` entries (`ProjectType`, tech stack, summary, repo URL, live demo URL, proof evidence, complexity slider 1..10), validating URLs via `ProofUrlValidator` and displaying live `PortfolioEvaluator` score breakdown and verification badge.
2. Recalculate and persist updated `portfolioScorePct` and `compositePri` immediately when portfolio artifacts change so Company Matcher and Scorecard stay in sync.
3. Implement `BatchLeaderboardView` displaying batch-ranked `LeaderboardEntry` rows (`TableView` styled in Obsidian Copper, tabular `JetBrains Mono` scores, Test %, Portfolio %, Composite PRI, verified project count, and Readiness Band).
4. Add unit/integration tests verifying portfolio validation, PRI recalculation on portfolio mutation, and deterministic `TreeSet`/SQL leaderboard ordering.

## Verification Command
```powershell
.\gradlew.bat test --tests "com.agrelius.placementeval.ui.portfolio.*"
```
