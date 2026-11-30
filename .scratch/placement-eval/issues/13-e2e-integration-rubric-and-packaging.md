# Ticket 13: End-to-End Integration, Academic Rubric Proof & Packaging

- **Status**: `blocked`
- **Triage Label**: `verification-qa`
- **Blocked by**: `07, 11, 12`

## Allowed Files
- `src/test/java/com/agrelius/placementeval/integration/**`
- `docs/VIVA_AND_RUBRIC_MAP.md`
- `docs/ARCHITECTURE_DIAGRAMS.md`
- `db/setup_supabase.sql`

## Java Rubric Coverage
- Full verification across Units 1 to 5, OOP (8/8), JavaFX GUI (6/6), JDBC & Database (6/6), and Advanced Java & Exceptions (4/4).

## Acceptance Criteria
1. Write `EndToEndJourneyTest` exercising the full pipeline against H2 `MODE=PostgreSQL`: Auth sign-in -> load Blueprint -> answer all 7 question types -> CountdownTimerThread tick & teardown -> evaluate `PlacementReadinessReport` -> save Attempt transactionally -> add Portfolio Artifact & verify PRI update -> compute Company Matches & Batch Leaderboard -> export PDF/HTML/CSV reports -> Admin Studio CRUD update.
2. Author `docs/VIVA_AND_RUBRIC_MAP.md` mapping every Java Unit 1-5 concept and grading rubric item to exact verified file paths and class/method names.
3. Author `docs/ARCHITECTURE_DIAGRAMS.md` with clean Mermaid class diagrams, 11-table ER diagram, and execution flowcharts for viva presentation.
4. Confirm zero `TODO`/`FIXME`/`UnsupportedOperationException` stubs across `src/main/java` and verify `.\gradlew.bat check` and `.\gradlew.bat packageDist` succeed 100%.

## Verification Command
```powershell
.\gradlew.bat check packageDist
```
