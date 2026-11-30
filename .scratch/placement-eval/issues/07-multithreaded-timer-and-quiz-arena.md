# Ticket 07: Multithreaded Countdown Engine & Live Assessment Arena

- **Status**: `blocked`
- **Triage Label**: `concurrency-io`
- **Blocked by**: `01, 02, 03, 06`

## Allowed Files
- `src/main/java/com/agrelius/placementeval/concurrency/**`
- `src/main/java/com/agrelius/placementeval/ui/arena/**`
- `src/test/java/com/agrelius/placementeval/concurrency/**`

## Java Rubric Coverage
- **Unit 1**: `QuestionNavigationStack` backtrack history during active assessment.
- **Unit 3**: `AssessmentTimeExpiredException` escalation on `00:00`.
- **Unit 4**: `CountdownTimerThread` (configured priority, `synchronized` state guard, `isAlive()`, `join()`), `AutosaveSyncThread` (background persistence queue).
- **JavaFX GUI (6/6)**: Dynamic Countdown Header (Emerald `> 5:00` -> Amber `<= 5:00` -> Crimson `<= 1:00` + auto-submit) and interactive controls for all 7 question types.

## Acceptance Criteria
1. Implement `CountdownTimerThread` with `synchronized` remaining-seconds guard, `Thread.MAX_PRIORITY - 1`, `isAlive()` health status, `stopAndJoin()`, and `AssessmentTimeExpiredException` trigger at `00:00`.
2. Implement `AutosaveSyncThread` draining a thread-safe autosave buffer to `PlacementRepository` / `OfflineSnapshotStore` without blocking the JavaFX Application Thread.
3. Implement `DynamicCountdownHeader` inside a `RefractiveGlassPane` with tabular `JetBrains Mono` `MM:SS` readout, spring-interpolated `ProgressBar`, and Emerald -> Amber -> Crimson urgency transitions (plus a `--fast-timer` / debug speed preset for demo verification).
4. Implement `AssessmentArenaView` rendering all 7 `AssessmentQuestion` formats (`FillInBlank`, `MultipleChoice`, `TrueFalse`, `LikertAgreement`, `PersonalityTrait`, `BehavioralScenario`, `TechStackCase`), question palette sidebar, `QuestionNavigationStack` Back button, Flag toggle, and synchronized Submit / Auto-submit flow.
5. Write concurrency tests verifying countdown ticks, urgency state transitions, `AssessmentTimeExpiredException`, `isAlive()` -> `join()` teardown, and autosave thread safety.

## Verification Command
```powershell
.\gradlew.bat test --tests "com.agrelius.placementeval.concurrency.*"
```
