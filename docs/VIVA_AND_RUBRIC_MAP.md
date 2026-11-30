# Meridian Placement Eval - Academic Rubric, Syllabus Map & Viva Guide

This reference maps every evaluation rubric criterion and syllabus topic (Units 1 through 5) directly to verified production files, classes, and methods in **Meridian Placement Eval** (`com.agrelius.placementeval`), followed by a live 6-week presentation walkthrough guide.

---

## 1. Academic Rubric Coverage Matrix

### A. Java OOP & Core Concepts (8 / 8)
| Criterion | Verified Implementation |
|---|---|
| Abstract Root & Multilevel Hierarchy | [AssessmentQuestion.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/domain/AssessmentQuestion.java) -> `ObjectiveQuestion` (`MultipleChoiceQuestion`, `TrueFalseQuestion`, `FillInBlankQuestion`) and `RubricQuestion` (`LikertAgreementQuestion`, `PersonalityTraitQuestion`, `BehavioralScenarioQuestion`, `TechStackCaseQuestion`) |
| Dynamic Method Dispatch & Overriding | `question.evaluate(AttemptResponse)` dispatched polymorphically inside `WeightedScoringEngine.evaluate(...)` and `AssessmentQuestion.score(...)` |
| Method & Constructor Overloading | Overloaded constructors in `AssessmentQuestion`, `QuestionNavigationStack`, `CompanyRole`, `JdbcPlacementRepository`, `AuthService`; overloaded `evaluate(...)` in `WeightedScoringEngine`, `TopicWeaknessAnalyzer`, `PortfolioEvaluator`, and `score(...)` in `AssessmentQuestion` |
| Interface Default, Static & Private Methods | [WeightedGradable.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/domain/WeightedGradable.java) (`validateWeights`, `roundScore`, `maxWeightedScore`, `weightedPenalty`, `clampWeightedScore`, `private scaleByDifficulty`, `private static clamp`) and [ReportExporter.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/io/ReportExporter.java) (`suggestFileName`, `validateExportRequest`, `formatScore`, `escapeCsvField`, `escapeHtml`, `private static sanitizeSlug`) |
| `final` Classes & Methods | `final class PlacementReadinessReport`, `final class StringNormalizer`, `final class SpringPhysicsEngine`; `final` guard methods `validateRubricInvariants`, `safeWeightedCeiling`, `applyDifficultyMultiplier` on `AssessmentQuestion` |
| Explicit Array-Backed Stack | [QuestionNavigationStack.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/domain/QuestionNavigationStack.java) (`int[] indices`, `push`, `pushIfDistinct`, `pop`, `popOrDefault`, `peek`, `isEmpty`, `size`) |
| Command-Line Argument Parsing | [CliArguments.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/cli/CliArguments.java) parsing `--mode=interactive|student|admin`, `--offline`, `--seed-demo`, `--batch=CODE`, `--help` |
| Immutable Value Records & Encapsulation | `UserProfile`, `QuestionOption`, `AssessmentBlueprint`, `Attempt`, `AttemptResponse`, `TopicMetric`, `PortfolioArtifact`, `Company`, `CompanyRole`, `RoleTopicCutoff` |

### B. JavaFX GUI Implementation (6 / 6)
| Criterion | Verified Implementation |
|---|---|
| Obsidian Copper Shell & Navigation | `AppShell` and `MainApp` hosting `AmbientObsidianBackdrop`, `GooeyNavRail` inside `RefractiveGlassPane`, `FiveStatePane` (Loading Skeleton / Empty / Populated / Error / Offline), and live DB mode badge |
| Custom PixelBuffer Snell Glass & RK4 Springs | [RefractiveGlassPane.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/ui/shader/RefractiveGlassPane.java), [SdfRefractionKernel.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/ui/shader/SdfRefractionKernel.java), [SpringPhysicsEngine.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/ui/physics/SpringPhysicsEngine.java), [GooeyCapsuleModel.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/ui/physics/GooeyCapsuleModel.java) |
| Craft Typography, Concentricity & Vector Icons | [FontRegistry.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/ui/theme/FontRegistry.java) (`Fraunces`, `Manrope`, `JetBrains Mono`), [ConcentricRadius.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/ui/theme/ConcentricRadius.java), [VectorIcons.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/ui/theme/VectorIcons.java), [obsidian-copper.css](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/resources/styles/obsidian-copper.css) |
| Timed 7-Format Arena & Countdown Header | `DynamicCountdownHeader` (`ProgressBar` shifting `.timer-normal` Emerald -> `.timer-warning` Amber -> `.timer-critical` Crimson) and `AssessmentArenaView` |
| Diagnostic Scorecard, Review & Career Hubs | `ScorecardView`, `TopicMetricsView`, `SolutionReviewView`, [CompanyMatcherView.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/ui/companies/CompanyMatcherView.java), [PortfolioHubView.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/ui/portfolio/PortfolioHubView.java), [BatchLeaderboardView.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/ui/leaderboard/BatchLeaderboardView.java), [AttemptHistoryView.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/ui/history/AttemptHistoryView.java) |
| Role-Guarded Evaluator Admin Studio | `AdminStudioView` with 5 `GooeyTabStrip` tabs (Question Bank, Assessment Blueprints, Company Cutoffs, Portfolio Verifier, Cohort Analytics) |

### C. JDBC & Database Implementation (6 / 6)
| Criterion | Verified Implementation |
|---|---|
| Dual JDBC Adapters (`DatabaseConfig`) | [DatabaseConfig.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/persistence/DatabaseConfig.java) reading `.env` + environment overrides for Supabase PostgreSQL (`sslmode=require`) and H2 `MODE=PostgreSQL` |
| Synchronized Connection Pool & `DatabaseMetaData` | [JdbcConnectionPool.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/persistence/JdbcConnectionPool.java) (`AutoCloseable`, `synchronized borrow/release`, health check) and [SchemaMigrationRunner.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/persistence/SchemaMigrationRunner.java) using `DatabaseMetaData.getTables` |
| Normalized 12-Table Relational Schema | [V001__initial_schema.sql](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/resources/db/migrations/V001__initial_schema.sql) and [V002__seed_catalog.sql](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/resources/db/migrations/V002__seed_catalog.sql) + [setup_supabase.sql](file:///c:/Users/manoj/AgreliusLabs/placementEval/db/setup_supabase.sql) |
| Parameterized `PreparedStatement` CRUD | [JdbcPlacementRepository.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/persistence/JdbcPlacementRepository.java) implementing [PlacementRepository.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/persistence/PlacementRepository.java) |
| Explicit JDBC Transactions & Rollback | `setAutoCommit(false)` / `commit()` / `rollback()` around `saveSubmittedAttempt`, `createQuestion`, `updateBlueprint`, and `createCompanyRole` |
| Analytical Window Functions & Multi-Table Joins | `v_batch_leaderboard` (`DENSE_RANK() OVER (PARTITION BY u.batch_code ...)`), `v_cohort_topic_weakness`, and `evaluateCompanyCutoffsForUser` (`GREATEST(0.0, cutoff - actual)`) |

### D. Advanced Java Features & Exception Handling (4 / 4)
| Criterion | Verified Implementation |
|---|---|
| Custom Checked & Unchecked Exceptions | Checked: `InvalidRubricWeightException`, `PortfolioValidationException`, `AssessmentTimeExpiredException`; Unchecked: `DatabaseConnectionException`, `DuplicateAttemptException`, `AuthenticationException`, `UnauthorizedRoleException` |
| Multithreaded Timer & Background Autosave | [CountdownTimerThread.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/concurrency/CountdownTimerThread.java) (`Thread.MAX_PRIORITY - 1`, `isAlive()`, `stopAndJoin()` via `join()`) and [AutosaveSyncThread.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/concurrency/AutosaveSyncThread.java) (`wait()` / `notifyAll()`) |
| Buffered Byte Streams & OpenPDF Reports | [PdfReportExporter.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/io/PdfReportExporter.java), [HtmlCsvReportExporter.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/io/HtmlCsvReportExporter.java), and [OfflineSnapshotStore.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/io/OfflineSnapshotStore.java) (`BufferedOutputStream` / `FileOutputStream` & `BufferedInputStream` / `FileInputStream`) |
| Generics, Enums & Collections | `Result<T, E>`, `Pair<K, V>`, `RankedBucket<T extends Comparable<T>>`, `CodedEnum` enums, `TreeMap<Instant, Attempt>`, `TreeSet<LeaderboardEntry>`, `PriorityQueue<RemediationAction>`, `HashMap<TopicDomain, TopicMetric>`, `HashSet<String>`, `LinkedList<ReviewEntry>` + `Iterator` |

---

## 2. Detailed Syllabus Mapping (Units 1 through 5)

### Unit 1: Fundamentals, Primitives, Casting, Arrays, Stack, Overloading & CLI Args
- **Primitives, Casting & Byte Packing**: `ObsidianCopperTokens.argb` / `premultipliedArgb`, `SdfRefractionKernel` bit shifts and `int` ARGB packing, `SpringPhysicsEngine` `double` RK4 substeps.
- **1D Arrays & Buffers**: `int[] indices` in `QuestionNavigationStack`; `int[] pixels` and `float[] sdf`/`normalX`/`normalY`/`edgeAlpha` LUTs in `RefractiveGlassPane` and `SdfRefractionKernel`; `char[]` buffer in `StringNormalizer.extractChars` and `PasswordHasher`.
- **Stack Application**: `QuestionNavigationStack` for assessment question backtrack history (`push`, `pushIfDistinct`, `pop`, `peek`).
- **Overloading & `this`**: Overloaded constructors and `score(...)` / `evaluate(...)` methods across `AssessmentQuestion`, `WeightedScoringEngine`, `TopicWeaknessAnalyzer`, `PortfolioEvaluator`, `CompositePriCalculator`, and `AuthService`.
- **CLI Arguments**: `CliArguments.parse(String[] args)` invoked from `MainApp.main(String[] args)`.

### Unit 2: Inheritance, Polymorphism, Interfaces & `final` Invariants
- **Single, Multilevel & Hierarchical Inheritance**: `AssessmentQuestion` -> `ObjectiveQuestion` -> (`MultipleChoiceQuestion`, `TrueFalseQuestion`, `FillInBlankQuestion`), and `AssessmentQuestion` -> `RubricQuestion` -> (`LikertAgreementQuestion`, `PersonalityTraitQuestion`, `BehavioralScenarioQuestion`, `TechStackCaseQuestion`), using `super(...)` and `@Override`.
- **Dynamic Method Dispatch**: `AssessmentQuestion.create(...)` factory instantiates concrete subclasses, and `WeightedScoringEngine` grades via `question.evaluate(response)` without `instanceof` branching for objective/rubric scoring.
- **Interface Methods (`default`, `static`, `private`)**: `WeightedGradable` and `ReportExporter`.

### Unit 3: Exception Handling & Character-Level String Processing
- **Exception Handling (`try`/`catch`/multiple/nested/`throw`/`throws`/`finally`)**:
  - `JdbcPlacementRepository.inTransaction(...)` uses `try`/`catch`/`finally` with SQLState `23505` mapped to `DuplicateAttemptException` and SQL/connectivity faults wrapped in `DatabaseConnectionException`.
  - `PortfolioArtifact.validate()` and `ProofUrlValidator` throw checked `PortfolioValidationException`, caught in `PortfolioHubView` for inline UI validation.
  - `CountdownTimerThread` passes checked `AssessmentTimeExpiredException` to `ExpirationListener` at `00:00`.
  - `PasswordHasher.deriveKey` wipes temporary `char[]` and `PBEKeySpec` inside `finally`.
- **String & `StringBuilder` APIs**: [StringNormalizer.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/domain/StringNormalizer.java) and [ProofUrlValidator.java](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/java/com/agrelius/placementeval/domain/ProofUrlValidator.java) explicitly use `charAt`, `getChars`, `compareTo`, `equalsIgnoreCase`, `substring`, and `StringBuilder`.

### Unit 4: Multithreading, Binary Stream I/O, Enums & Autoboxing
- **Multithreading (`Thread`, `synchronized`, `isAlive()`, `join()`, Priorities)**:
  - `CountdownTimerThread` (`Thread.MAX_PRIORITY - 1`, `synchronized (stateLock)`).
  - `AutosaveSyncThread` (`Thread.NORM_PRIORITY - 1`, `synchronized (queueLock)` with `wait()`/`notifyAll()`).
  - `JdbcConnectionPool` (`synchronized borrow()`, `synchronized release()`, `wait(remaining)`/`notifyAll()`).
- **Stream I/O (`FileInputStream`, `FileOutputStream`, `BufferedInputStream`, `BufferedOutputStream`)**:
  - `PdfReportExporter`, `HtmlCsvReportExporter`, and `OfflineSnapshotStore`.
- **Enums & Type Wrappers**: `CodedEnum` implemented by `UserRole`, `QuestionType`, `TopicDomain`, `DifficultyTier`, `ReadinessBand`, `MasteryStatus`, `ProjectType`; wrapper usage in `OptionalInt`, `Boolean activeFilter`, and `EnumMap` / `EnumSet`.

### Unit 5: Generics & Java Collections Framework
- **Generics**: `Result<T, E>`, `Pair<K, V>`, `RankedBucket<T extends Comparable<T>>`, `PlacementRepository` / `JdbcPlacementRepository` `SqlFunction<I, O>`.
- **Collections & `Iterator`**:
  - `ArrayList`: ordered questions, role lists, topic metric lists.
  - `LinkedList` + explicit `Iterator<ReviewEntry>`: `SolutionReviewFilter.filter(...)` iterates and removes non-matching entries via `iterator.remove()`.
  - `HashSet`: unique candidate tech stacks in `PortfolioEvaluator`.
  - `TreeSet`: sorted `LeaderboardEntry` ranking in `CareerAndPortfolioService.getBatchLeaderboard(...)`.
  - `PriorityQueue`: `RemediationAction` queue sorted by largest deficit in `TopicWeaknessAnalyzer`.
  - `HashMap` / `EnumMap`: `Map<TopicDomain, TopicMetric>` and `Map<TraitAxis, Double>` aggregations.
  - `TreeMap`: `TreeMap<Instant, Attempt>` chronological attempt timeline in `AssessmentExecutionService` and `AttemptHistoryView`.

---

## 3. Presentation & Live Viva Walkthrough Guide

### Problem & Solution Summary
- **Problem**: Campus placement preparation tools evaluate unweighted MCQ counts only, ignore topic-level weaknesses, exclude GitHub/demo proof-of-work portfolios, and lack transparent company role cutoff matching or standardized reports.
- **Solution**: Meridian Placement Eval combines a timed 7-format polymorphic assessment engine, verified portfolio scoring, composite Placement Readiness Index (`PRI`), SQL-driven company cutoff gap matching, multi-page OpenPDF/HTML/CSV exports, and an Evaluator Admin Studio inside an Obsidian Copper JavaFX 21 desktop shell.

### Demo Credentials & CLI Launch Flags
| Account / Flag | Value | Purpose |
|---|---|---|
| Demo Candidate | `aarav.sharma@meridian.edu` (or `CS2026-001`) / `Student@2026` | 1-click **Demo Student** preset with historical attempts, portfolio artifacts, and mixed Strengths/Weaknesses |
| Demo Evaluator | `evaluator@meridian.edu` (or `ADMIN-001`) / `Evaluator@2026` | 1-click **Demo Evaluator** preset unlocking all 5 Admin Studio tabs |
| Offline H2 Mode | `--offline` | Forces embedded H2 `MODE=PostgreSQL` with zero network credentials |
| Direct Mode Flags | `--mode=student`, `--mode=admin`, `--seed-demo`, `--batch=CS-2026` | Launches directly into student or evaluator workflow for live demos |

### 6-Step Live Viva Tour
1. **Launch & Auth (`LoginRegisterView`)**: Start with `--offline` (or live Supabase PostgreSQL configured in `.env`), verify DB mode badge (`H2 Offline` vs `Supabase PostgreSQL`), and click **Demo Student**.
2. **Timed Assessment Arena (`AssessmentArenaView`)**: Select a blueprint, answer across all 7 formats, toggle Flag, test the `QuestionNavigationStack` Back button, click **Fast-Demo Timer** to showcase Emerald -> Amber -> Crimson transitions and automatic `AssessmentTimeExpiredException` submission.
3. **Scorecard & Solution Review (`ScorecardView`, `TopicMetricsView`, `SolutionReviewView`)**: Inspect the composite PRI, 5-axis Trait Profile, Strengths/Developing/Weaknesses buckets, `PriorityQueue` remediation roadmap, and filter Solution Review via `INCORRECT` / `FLAGGED` / `WEAK_TOPICS`.
4. **Portfolio & Company Matcher (`PortfolioHubView`, `CompanyMatcherView`)**: Submit a malformed URL to trigger inline `PortfolioValidationException`, then add a valid GitHub project, watch PRI recalculate live, and inspect **Eligible Now** vs **Within Reach** SQL gap deltas.
5. **Leaderboard & Stream Exports (`BatchLeaderboardView`, `AttemptHistoryView`)**: Verify `DENSE_RANK()` batch standing, export a multi-page PDF (`PdfReportExporter`), HTML, CSV, and `.mpe` binary snapshot (`OfflineSnapshotStore`).
6. **Evaluator Admin Studio (`AdminStudioView`)**: Sign in via **Demo Evaluator**, create/toggle a question, verify Aarav's pending portfolio artifact (boosting his PRI in real time), and inspect the SQL Cohort Weakness Heatmap.
