# Meridian Placement Eval: Staged Guide

Short technical reference for running, reading, defending, and maintaining `com.agrelius.placementeval`.
Current branch: `feat/rubric-polish` (Java 21, JavaFX 21.0.5, JDBC with H2 and PostgreSQL, OpenPDF 2.0.3, JUnit 5).
Current size: 114 main files (`19,936` lines: `16,727` code, `2,499` blank, `710` comments) and 23 test files (`4,189` lines).

---

## Stage 1: Run and Access

### Local launch (Gradle)
```powershell
.\gradlew.bat run --args="--offline"
```

### Installed Windows app
```text
%LOCALAPPDATA%\Programs\Meridian Placement Eval\Meridian Placement Eval.exe
```
Data stays in `%USERPROFILE%\.meridian-placement-eval\data\meridian-placement-eval` (H2 file DB, `AUTO_SERVER=TRUE`).

### CLI flags (`cli/CliArguments.java`)
- `--offline`: forces local H2 mode instead of `.env` PostgreSQL settings.
- `--mode=interactive | student | admin`: picks login screen or skips straight into a demo role.
- `--batch=CODE`: pre-filters leaderboard and cohort analytics.
- `--seed-demo`: sets demo seed flag.
- `--help` / `-h`: prints usage and exits.

### Demo accounts (`V002__seed_catalog.sql`)
- Student: `aarav.sharma@meridian.edu` / `CS2026-001` / `Student@2026`
- Evaluator: `evaluator@meridian.edu` / `ADMIN-001` / `Evaluator@2026`

### Cloud PostgreSQL (optional)
Copy `.env.example` to `.env`, set `PLACEMENTEVAL_MODE=postgres`, `SUPABASE_DB_URL` (`sslmode=require` is enforced in `db/DatabaseConfig.java`), `SUPABASE_DB_USER`, and `SUPABASE_DB_PASSWORD`, then run `db/setup_supabase.sql` once in Supabase.

---

## Stage 2: Package Map and Startup

```text
src/main/java/com/agrelius/placementeval/
  Launcher.java        Non-Application main wrapper; writes fatal startup logs to startup.log
  MainApp.java         Parses CLI args, launches JavaFX, wires DB + services + primary Stage
  interfaces/   (4)    CodedEnum, WeightedGradable, PlacementRepository, ReportExporter
  exceptions/   (7)    All custom checked and unchecked exceptions
  threads/      (3)    CountdownTimerThread, AutosaveSyncThread, AutosaveSnapshot
  generics/     (3)    Pair<K, V>, RankedBucket<T extends Comparable<T>>, Result<T, E>
  collections/  (2)    QuestionNavigationStack, SolutionReviewFilter
  db/           (8)    DatabaseConfig, JdbcConnectionPool, SchemaMigrationRunner,
                       JdbcPlacementRepository, CohortTopicWeakness, CompanyRoleMatch,
                       LeaderboardEntry, TopicCutoffGap
  domain/      (31)    Entities, enums, 7 concrete AssessmentQuestion subclasses, validators
  auth/         (3)    AuthService, PasswordHasher (PBKDF2), SessionContext
  cli/          (1)    CliArguments
  io/           (4)    PdfReportExporter, HtmlCsvReportExporter, OfflineSnapshotStore, ReportExportBundle
  scoring/     (11)    WeightedScoringEngine, CompositePriCalculator, PortfolioEvaluator,
                       TopicWeaknessAnalyzer, RemediationAction, report DTOs
  service/      (4)    AssessmentExecutionService, CareerAndPortfolioService,
                       AdminStudioService, PriSynchronizer
  ui/          (31)    JavaFX views, navigation, physics, theme, and components/UiFactory.java
```

Startup order in `MainApp.bootstrapRuntime(...)`:
1. `DatabaseConfig.load(cliArgs.offline())` reads `.env` and env vars (defaults to H2 file DB).
2. `new JdbcConnectionPool(config)` creates a synchronized `ArrayDeque<Connection>` pool (default max `8`).
3. `new SchemaMigrationRunner(pool).migrate()` checks `DatabaseMetaData` and applies `V001`, `V002`, and `V003` once each inside transactions with SHA-256 checksums.
4. `new JdbcPlacementRepository(pool)` binds behind `interfaces.PlacementRepository`.
5. Services (`AuthService`, `AssessmentExecutionService`, `CareerAndPortfolioService`, `AdminStudioService`) receive the interface, never SQL directly.
6. If startup fails, `MainApp.showStartupRecoveryView(...)` offers a **Launch in Offline H2 Mode** button.

---

## Stage 3: Core Runtime Flows

### Auth and role checks
- `auth/PasswordHasher.java` hashes passwords with salted `PBKDF2WithHmacSHA256`.
- `auth/SessionContext.java` tracks the active `UserProfile` and guards evaluator actions (`requireEvaluator()`), throwing `exceptions/UnauthorizedRoleException`.

### Assessment arena and threads
- `ui/arena/AssessmentArenaView.java` is the only production class that constructs worker threads (`startWorkers(...)` and fast-demo restart).
- `threads/CountdownTimerThread.java` (`extends Thread`, daemon, `MAX_PRIORITY - 1`): ticks under `synchronized (stateLock)`, updates urgency (`EMERALD` -> `AMBER` -> `CRIMSON`), and fires `AssessmentTimeExpiredException` at `00:00`. UI auto-submit runs on the FX thread via `Platform.runLater(...)`.
- `threads/AutosaveSyncThread.java` (`extends Thread`, daemon, `NORM_PRIORITY - 1`): drains an `ArrayDeque<AutosaveSnapshot>` using `wait()` / `notifyAll()` and writes binary `.mpe` snapshots via `io/OfflineSnapshotStore.java`.
- `collections/QuestionNavigationStack.java` stores visited question indices in a resizing `int[]` stack for the Back button.

### Scoring and PRI
- `scoring/WeightedScoringEngine.java` iterates all questions and calls `double earned = question.evaluate(response);` (dynamic dispatch across the 7 subclasses of `AssessmentQuestion`).
- `scoring/CompositePriCalculator.java` combines weighted test score and `PortfolioEvaluator` score into a `0-100` PRI and `ReadinessBand`.
- `scoring/TopicWeaknessAnalyzer.java` classifies topics (`STRENGTH`, `DEVELOPING`, `WEAKNESS`) and builds a `PriorityQueue<RemediationAction>`.
- `service/PriSynchronizer.java` (package-private) updates stored PRI when a student edits projects or an evaluator verifies one.

### Database and exports
- `db/JdbcPlacementRepository.java` uses `PreparedStatement` with `?` placeholders everywhere, batch inserts (`addBatch()` / `executeBatch()`) for responses and metrics, and `withConnection(...)` / `inTransaction(...)` helpers that always release connections in `finally`. SQL state `23505` maps to `DuplicateAttemptException`.
- `io/PdfReportExporter.java` (OpenPDF) and `io/HtmlCsvReportExporter.java` implement `interfaces/ReportExporter` over `FileOutputStream` + `BufferedOutputStream`.
- `io/OfflineSnapshotStore.java` uses `DataOutputStream` / `DataInputStream` with header `MPE1`.

---

## Stage 4: Rubric Lookup Table

| Rubric Area | Where to Open |
| :--- | :--- |
| OOP, inheritance, polymorphism | `domain/AssessmentQuestion.java`, `ObjectiveQuestion.java`, `RubricQuestion.java`, 7 subclasses; dispatch in `scoring/WeightedScoringEngine.java` |
| Interfaces | `interfaces/CodedEnum.java`, `WeightedGradable.java`, `PlacementRepository.java`, `ReportExporter.java` |
| Custom exceptions | `exceptions/` (7 files) |
| Threads and sync | `threads/CountdownTimerThread.java`, `AutosaveSyncThread.java`; pool sync in `db/JdbcConnectionPool.java` |
| File I/O streams | `io/OfflineSnapshotStore.java`, `PdfReportExporter.java`, `HtmlCsvReportExporter.java`; `.env` read in `db/DatabaseConfig.java`; crash log in `Launcher.java` |
| Generics | `generics/Pair.java`, `RankedBucket.java` (`<T extends Comparable<T>>`), `Result.java`; generic JDBC helpers in `db/JdbcPlacementRepository.java` |
| Collections | `collections/QuestionNavigationStack.java`, `SolutionReviewFilter.java` (`LinkedList` + `Iterator`); `ArrayList`, `ArrayDeque`, `HashMap`, `LinkedHashMap`, `TreeMap`, `HashSet`, `TreeSet`, `PriorityQueue` |
| JDBC and SQL | `db/DatabaseConfig.java`, `JdbcConnectionPool.java`, `SchemaMigrationRunner.java`, `JdbcPlacementRepository.java`; migrations under `src/main/resources/db/migrations/` |
| JavaFX GUI | `ui/` (`AppShell`, 10 views, `components/UiFactory.java`, `theme/obsidian-copper.css`) |

Note on module path: `build.gradle.kts` auto-adds `--module-path` (only the OS-specific `javafx-*-21.0.5-<os>.jar` files) and `--add-modules javafx.base,javafx.graphics,javafx.controls,javafx.swing` for `run` and `test`. The packaged launcher uses `Launcher` (which does not extend `Application`), so `-classpath` works without manual `--module-path` flags.

---

## Stage 5: Tests, Packaging, and Recovery

### Verify build and tests
```powershell
.\gradlew.bat clean test installDist --no-daemon
```
Last verified result on `feat/rubric-polish`: `22` suites, `78` tests, `0` failures, `0` errors, `0` skipped.

Run a single test class:
```powershell
.\gradlew.bat test --tests "com.agrelius.placementeval.threads.ConcurrencyEngineTest"
```

### Rebuild and reinstall Windows app
```powershell
.\gradlew.bat installDist --no-daemon
jpackage --type app-image --name "Meridian Placement Eval" --app-version 1.0.0 `
  --input build\install\placementEval\lib `
  --main-jar placementEval-1.0.0.jar `
  --main-class com.agrelius.placementeval.Launcher `
  --icon src\main\resources\icons\meridian-icon.ico `
  --dest build\jpackage-out
```
Then replace `%LOCALAPPDATA%\Programs\Meridian Placement Eval` with `build\jpackage-out\Meridian Placement Eval` while preserving `exports\` if present. Do not delete `%USERPROFILE%\.meridian-placement-eval`.

### Local rollback points
- `fallback-pre-rubric-polish-2026-12-19` (`a346aad`): before JDBC/UI deduplication and package reorg.
- `fallback-pre-syllabus-align-2026-12-19` (`ea1c484`): before syllabus syntax alignment.
- `pre-oop-ui-2026-12-18` (`b2a0a48`): earlier pre-OOP/minimal-UI checkpoint.
