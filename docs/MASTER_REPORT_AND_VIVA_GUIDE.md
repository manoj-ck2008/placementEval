# Meridian Placement Eval: Master Technical Report, Java Zero-to-Mastery Handbook & AAT Viva Guide

**Course Alignment:** BMSCE Semester 3 Object-Oriented Programming (`26CS3PCOOP`) & Object-Oriented Java Programming Lab (`26CS3PLOPL`)  
**Platform:** Java 21 + JavaFX 21.0.5 + JDBC (H2 PostgreSQL Mode & Supabase PostgreSQL) + OpenPDF 2.0.3 + JUnit 5  
**Target Branch:** `feat/rubric-polish`  
**Verified Status:** 22 test suites, 78 tests passing (0 failures, 0 errors, 0 skipped)  

---

## Table of Contents

1. [Executive Overview & Problem Statement](#1-executive-overview--problem-statement)
2. [How to Build, Test, and Run on Windows](#2-how-to-build-test-and-run-on-windows)
3. [Complete System Architecture & Package Map](#3-complete-system-architecture--package-map)
4. [Java from Zero to Full Mastery (Mapped to Units 1 to 5)](#4-java-from-zero-to-full-mastery-mapped-to-units-1-to-5)
   - [Unit 1: Java Basics, Types, Arrays, Classes, Constructors, `this`, Overloading, `static`, `final`, CLI Args](#unit-1-java-basics-types-arrays-classes-constructors-this-overloading-static-final-cli-args)
   - [Unit 2: Inheritance, `super`, Overriding, Dynamic Method Dispatch, Abstract Classes, Packages & Interfaces](#unit-2-inheritance-super-overriding-dynamic-method-dispatch-abstract-classes-packages--interfaces)
   - [Unit 3: Exception Handling & String Handling](#unit-3-exception-handling--string-handling)
   - [Unit 4: Multithreading, File I/O Streams, Enumerations, Wrappers & Autoboxing](#unit-4-multithreading-file-io-streams-enumerations-wrappers--autoboxing)
   - [Unit 5: Generics & Collections Framework](#unit-5-generics--collections-framework)
5. [Scoring Mathematics, Portfolio Engine & Security Internals](#5-scoring-mathematics-portfolio-engine--security-internals)
6. [Database Schema, Views & JDBC Layer (AAT Rubric Core)](#6-database-schema-views--jdbc-layer-aat-rubric-core)
7. [JavaFX Desktop GUI & Physics Layer (AAT Rubric Core)](#7-javafx-desktop-gui--physics-layer-aat-rubric-core)
8. [Crosswalk: `26CS3PLOPL` Lab Programs (1 to 14) & `V003` Syllabus Assessment](#8-crosswalk-26cs3plopl-lab-programs-1-to-14--v003-syllabus-assessment)
9. [AAT Grading Rubric Scorecard (40/40 Defense Checklist)](#9-aat-grading-rubric-scorecard-4040-defense-checklist)
10. [7-Minute Live Presentation & Demo Script](#10-7-minute-live-presentation--demo-script)
11. [Comprehensive Viva / Examiner Q&A Bank (30 Questions)](#11-comprehensive-viva--examiner-qa-bank-30-questions)

---

## 1. Executive Overview & Problem Statement

### Why This Application Exists
Final-year and pre-final engineering students preparing for campus placements face three fragmented problems:
1. Mock tests usually measure only raw total marks, without separating conceptual accuracy across subjects (`DSA`, `CORE_JAVA`, `DBMS`, `OPERATING_SYSTEMS`, `SYSTEM_DESIGN`, `WEB_BACKEND`, `BEHAVIORAL`) or supporting partial-credit behavioral/architectural rubrics.
2. Coding assessments ignore practical **proof-of-work portfolios** (GitHub repositories, live demos, engineering summaries, faculty verification), even though recruiters weigh both test performance and projects.
3. Students rarely know *which exact company roles* they already qualify for, which roles are within reach, and *which specific topic deficits* are blocking them.

**Meridian Placement Eval** solves this end-to-end inside a single desktop platform built with Java OOP, JavaFX 21, and JDBC:
* **Two Role-Based Workspaces:** `CANDIDATE` (students) and `EVALUATOR` (placement faculty/admins), guarded by salted PBKDF2 password authentication and `SessionContext` role-based access checks.
* **7 Polymorphic Question Formats:** `MULTIPLE_CHOICE`, `TRUE_FALSE`, `FILL_IN_BLANK`, `LIKERT_AGREEMENT`, `PERSONALITY_TRAIT`, `BEHAVIORAL_SCENARIO`, and `TECH_STACK_CASE`.
* **Timed Assessment Arena:** Real-time background countdown thread (`CountdownTimerThread`), difficulty-weighted scoring with negative marking, custom `QuestionNavigationStack` backtrack history, question flagging, and background binary autosave snapshots (`AutosaveSyncThread` + `OfflineSnapshotStore`).
* **Composite Placement Readiness Index (PRI):** Combines weighted test percentage and verified portfolio score into a 0-to-100 PRI, readiness band, 5-axis behavioral trait profile, topic mastery breakdown, prioritized study roadmap, and SQL-backed company role matching.
* **Standardized Multi-Format Reporting:** Exports multi-page PDF reports (via OpenPDF), self-contained HTML reports, RFC-4180 CSV reports, and binary `.mpe` offline attempt snapshots using buffered Java I/O streams.
* **Evaluator Admin Studio:** Full JDBC CRUD workspace for questions, test blueprints (with strict 100% weight split validation), company hiring roles, topic cutoffs, student portfolio verification (automatically recalculating PRI), and cohort weakness heatmaps.

### Project Snapshot
| Metric / Component | Observed Value |
| :--- | :--- |
| Main source codebase (`src/main`) | 114 Java files (`19,936` lines) |
| Test suite (`src/test`) | 23 Java files (`4,189` lines), JUnit Jupiter 5.11.3 |
| Verified build & test run | 22 test suites, 78 tests passing, 0 failures, 0 errors, 0 skipped |
| Relational tables + views (`V001`) | 12 core tables + `schema_migrations` + 3 SQL analytical views |
| Seeded catalog (`V002` + `V003`) | 12 users, 61 questions (36 industry + 25 BMSCE OOP syllabus), 3 blueprints, 10 companies, 18 roles |
| GUI toolkit | JavaFX 21.0.5 (`base`, `graphics`, `controls`, `swing`) |
| Supported databases | Embedded H2 (PostgreSQL compatibility mode) and Supabase PostgreSQL 15+ (`sslmode=require`) |

---

## 2. How to Build, Test, and Run on Windows

### Build, Run All Tests, and Assemble Distribution
```powershell
.\gradlew.bat test --rerun-tasks installDist --no-daemon
```
* Runs `compileJava`, `compileTestJava`, executes all 22 JUnit 5 suites (`78` tests), and generates a runnable distribution in `build\install\placementEval\`.

### Launch the Desktop App (Two Ways)
1. **Via Gradle (passes JavaFX `--module-path` and `--add-modules` cleanly):**
   ```powershell
   .\gradlew.bat run --no-daemon
   ```
2. **Via assembled Windows launcher script:**
   ```powershell
   .\build\install\placementEval\bin\placementEval.bat
   ```
   Optional CLI flags parsed by `CliArguments.parse(String[] args)`:
   * `--offline`: Forces local H2 file-backed mode regardless of `.env` settings.
   * `--mode=student` or `--mode=admin`: Controls requested startup mode.
   * `--batch=CS-2026`: Default batch filter in leaderboard/analytics views.
   * `--seed-demo`: Marks demo catalog seeding flag.
   * `--help` / `-h`: Displays CLI usage in logs.

### Pre-Seeded Demo Accounts (`V002__seed_catalog.sql`)
* **Demo Candidate (Student):** `aarav.sharma@meridian.edu` (or roll number `CS2026-001`) / `Student@2026` (1-click **Demo Student** preset in Login view)
* **Demo Evaluator (Admin):** `evaluator@meridian.edu` (or roll number `ADMIN-001`) / `Evaluator@2026` (1-click **Demo Evaluator** preset in Login view)

---

## 3. Complete System Architecture & Package Map

Think of the application like a five-story building where each floor has one clear job and talks cleanly to the floor below it:

```text
+-----------------------------------------------------------------------+
| 1. Entrypoint & CLI (Launcher, MainApp, CliArguments)                 |
+-----------------------------------+-----------------------------------+
                                    |
                                    v
+-----------------------------------------------------------------------+
| 2. JavaFX Presentation Layer (ui.*)                                   |
|    LoginRegisterView -> AppShell -> Dashboard, Arena, Scorecard,      |
|    SolutionReview, CompanyMatcher, PortfolioHub, Leaderboard,         |
|    AttemptHistory, AdminStudio + Physics & Custom Components          |
+-----------------------------------+-----------------------------------+
                                    |
                                    v
+-----------------------------------------------------------------------+
| 3. Application Services & Auth (service.*, auth.*)                    |
|    AuthService, SessionContext, AssessmentExecutionService,           |
|    CareerAndPortfolioService, AdminStudioService, PriSynchronizer     |
+-----------------------+---------------------------+-------------------+
                        |                           |
                        v                           v
+-------------------------------+   +-----------------------------------+
| 4. Scoring, Threads & I/O       |   | 5. JDBC Database Layer (`db.*`)   |
|    scoring.* (PRI, TopicGap,  |   |    DatabaseConfig                 |
|      PortfolioEvaluator)      |   |    JdbcConnectionPool (sync)      |
|    threads.* (Timer &         |   |    SchemaMigrationRunner (V001..3)|
|      AutosaveSyncThread)      |   |    interfaces.PlacementRepository |
|    io.* (PDF, HTML, CSV,      |   |    JdbcPlacementRepository        |
|      OfflineSnapshotStore)    |   +-----------------------------------+
+-------------------------------+                   |
                        |                           v
                        +----------> +----------------------------------+
                                     | 6. Domain Core (domain.*)        |
                                     |    42 pure OOP models, enums,    |
                                     |    polymorphic questions,        |
                                     |    custom exceptions, utilities  |
                                     +----------------------------------+
```

### Complete Package Inventory (`src/main/java/com/agrelius/placementeval`)
1. **Root (`com.agrelius.placementeval`)**: `Launcher`, `MainApp` (contains `AppRuntime`).
2. **`interfaces`** (4 files): `CodedEnum`, `WeightedGradable`, `PlacementRepository`, `ReportExporter`.
3. **`exceptions`** (7 files): `AuthenticationException`, `UnauthorizedRoleException`, `AssessmentTimeExpiredException`, `DatabaseConnectionException`, `DuplicateAttemptException`, `InvalidRubricWeightException`, `PortfolioValidationException`.
4. **`threads`** (3 files): `AutosaveSnapshot`, `AutosaveSyncThread` (`SnapshotSink`, `ErrorHandler`), `CountdownTimerThread` (`TickListener`, `ExpirationListener`).
5. **`generics`** (3 files): `Pair<K, V>`, `RankedBucket<T extends Comparable<T>>`, `Result<T, E>`.
6. **`collections`** (2 files): `QuestionNavigationStack`, `SolutionReviewFilter`.
7. **`db`** (8 files): `DatabaseConfig`, `JdbcConnectionPool`, `SchemaMigrationRunner`, `JdbcPlacementRepository`, `LeaderboardEntry`, `CompanyRoleMatch`, `TopicCutoffGap`, `CohortTopicWeakness`.
8. **`auth`** (3 files): `AuthService`, `PasswordHasher` (contains `HashedPassword`), `SessionContext`.
9. **`cli`** (1 file): `CliArguments` (contains `LaunchMode` enum).
10. **`domain`** (31 files):
    * *Abstract root & question hierarchy*: `AssessmentQuestion`, `ObjectiveQuestion`, `RubricQuestion`, `MultipleChoiceQuestion`, `TrueFalseQuestion`, `FillInBlankQuestion`, `LikertAgreementQuestion`, `PersonalityTraitQuestion`, `BehavioralScenarioQuestion`, `TechStackCaseQuestion`.
    * *Core entities*: `UserProfile`, `QuestionOption`, `AssessmentBlueprint`, `Attempt`, `AttemptResponse`, `TopicMetric`, `PortfolioArtifact`, `Company`, `CompanyRole`, `RoleTopicCutoff`.
    * *Enums*: `DifficultyTier`, `MasteryStatus`, `ProjectType`, `QuestionType`, `ReadinessBand`, `TimerUrgencyState`, `TopicDomain`, `TraitAxis`, `UserRole`.
    * *Utilities*: `StringNormalizer`, `ProofUrlValidator`.
11. **`io`** (4 files): `HtmlCsvReportExporter`, `PdfReportExporter`, `OfflineSnapshotStore`, `ReportExportBundle`.
12. **`scoring`** (11 files): `WeightedScoringEngine`, `WeightedScoringResult`, `TopicWeaknessAnalyzer`, `TopicAnalysisResult`, `PortfolioEvaluator`, `PortfolioEvaluationSummary`, `CompositePriCalculator`, `PlacementReadinessReport`, `RemediationAction`, `ReviewEntry`, `ReviewFilterMode`.
13. **`service`** (4 files): `AssessmentExecutionService`, `CareerAndPortfolioService`, `AdminStudioService`, `PriSynchronizer`.
14. **`ui.*`** (31 files):
    * `ui.shell`: `AppShell`
    * `ui.auth`: `LoginRegisterView`
    * `ui.dashboard`: `DashboardOverviewView`
    * `ui.arena`: `AssessmentArenaView`, `ArenaSessionModel`, `DynamicCountdownHeader`
    * `ui.scorecard`: `ScorecardView`, `TopicMetricsView`
    * `ui.review`: `SolutionReviewView`
    * `ui.companies`: `CompanyMatcherView`
    * `ui.portfolio`: `PortfolioHubView`
    * `ui.leaderboard`: `BatchLeaderboardView`
    * `ui.history`: `AttemptHistoryView`
    * `ui.admin`: `AdminStudioView`
    * `ui.nav`: `NavDestination`, `GooeyNavRail`, `GooeyTabStrip`, `GooeyMetaballLayer`
    * `ui.physics`: `SpringPhysicsEngine`, `GooeyCapsuleModel`
    * `ui.components`: `FiveStatePane`, `MetricGaugeCard`, `TactileCopperButton`, `ToastBanner`, `UiFactory`
    * `ui.shader`: `AmbientObsidianBackdrop`, `RefractiveGlassPane`
    * `ui.theme`: `ObsidianCopperTokens`, `FontRegistry`, `VectorIcons`, `ConcentricRadius`

---

## 4. Java from Zero to Full Mastery (Mapped to Units 1 to 5)

This section explains every Java concept starting from absolute basics, then immediately shows the real class and method inside Meridian Placement Eval where you can demonstrate it live.

### Unit 1: Java Basics, Types, Arrays, Classes, Constructors, `this`, Overloading, `static`, `final`, CLI Args

#### A. How Java Runs ("Write Once, Run Anywhere")
When you compile a `.java` source file with `javac`, Java does not produce OS-specific machine code (like `.exe` for Windows or ELF for Linux). Instead, it produces platform-neutral **bytecode** (`.class` files). On execution, the target computer's **JVM (Java Virtual Machine)** loads `Launcher.main(String[] args)` and interprets or JIT-compiles that bytecode into native CPU instructions.

#### B. Primitive Types vs Reference Variables
* **Primitives (`int`, `double`, `boolean`, `char`, `long`, `byte`)** hold raw values directly in memory:
  * `int elapsedSeconds` (counters, array indices, seconds)
  * `double baseWeight`, `double cgpa`, `double compositePri` (IEEE 754 floating-point percentages and weights)
  * `boolean active`, `boolean flagged` (`true`/`false` state)
  * `char` (16-bit Unicode characters inside `StringNormalizer`)
  * `long tickIntervalMillis` (64-bit timestamps and wait deadlines)
  * `byte[]` (raw cryptographic salt/key bytes in `PasswordHasher`, PDF bytes, binary `MPE1` header bytes in `OfflineSnapshotStore`)
* **References** point to objects allocated on the **Heap** (`UserProfile`, `AssessmentQuestion`, `PreparedStatement`).
* **Crucial Pass-by-Value Rule (tested in `V003` Question `Q105`):** Java always passes copies of values. For an object parameter, Java passes a *copy of the reference*. Mutating fields through that reference modifies the original object, whereas reassigning the local parameter (`param = new Foo()`) never changes the caller's variable.

#### C. Type Conversion & Explicit Casting
* **Widening (automatic):** `int` -> `double` (e.g., `(artifact.complexityScore() / 10.0) * 55.0`). Note why `10.0` matters: `complexityScore / 10` would do integer division (`7 / 10 == 0`), whereas dividing by `10.0` promotes to `double` (`0.7`).
* **Narrowing (explicit cast required):** `(int) Math.max(0L, (now - questionEnteredMillis) / 1000L)` in `ArenaSessionModel.java`, or `(TopicDomain) CodedEnum.lookup(...)` when converting the `CodedEnum` return type to the specific enum.

#### D. One-Dimensional Arrays (`[]`)
* **Fixed-size 1D `int[]` array as a Stack (`QuestionNavigationStack.java`):**
  ```java
  private int[] indices;
  private int top;
  ```
  `QuestionNavigationStack` stores visited question indices in a 1D `int[]` array (default capacity `16`). When `top == indices.length`, `push(int questionIndex)` expands capacity dynamically via `Arrays.copyOf(indices, indices.length * 2)` and stores `indices[top++] = questionIndex`. `pop()` returns `-1` safely on underflow when `isEmpty()` is true.
* **`char[]` array for character normalization & password hygiene:**
  * `StringNormalizer.extractChars(String input)` copies characters into `new char[input.length()]` using `input.getChars(0, input.length(), buffer, 0)`.
  * `PasswordHasher` converts passwords to `char[]` and wipes them in a `finally` block using `Arrays.fill(chars, '\0')` so plaintext secrets do not linger on the heap until Garbage Collection.

#### E. Classes, Objects, Constructors & `this` Keyword
* A **class** is a blueprint (`Company`, `PortfolioArtifact`, `UserProfile`); an **object** is an instance created with `new` on the heap.
* **`this` keyword** serves two roles in this project:
  1. **Disambiguating instance fields from parameters** when both have the same name: e.g., `this.email = email;` in `UserProfile`.
  2. **Constructor chaining (`this(...)`)**: Avoiding duplicate validation logic by having concise overloaded constructors delegate to one canonical constructor! Look at `MultipleChoiceQuestion`: its 9-argument constructor calls `this(..., true, Instant.now(), options)` which delegates to `ObjectiveQuestion`.
* **Garbage Collection:** Objects with zero reachable references (such as disposed `Hero` glass cards or cleared `AttemptResponse` lists after submission) become eligible for automatic JVM heap reclamation without `free()` calls.

#### F. Method Overloading
Method overloading means defining multiple methods in the same class with the **same name** but **different parameter lists** (number, type, or order of parameters). Return type alone cannot overload a method.
Examples in Meridian Placement Eval:
* `CompositePriCalculator.calculate(Attempt, ...)` overloads `calculate(UUID attemptId, UUID userId, ...)`
* `TopicWeaknessAnalyzer.analyze(UUID, List, List)` (uses default `75.0%` target) overloads `analyze(UUID, List, List, Map<TopicDomain, Double>)` (custom company targets)
* `WeightedScoringEngine.evaluate(UUID, List<AssessmentQuestion>, List<AttemptResponse>)` overloads `evaluate(UUID, List<AssessmentQuestion>, Map<UUID, AttemptResponse>)`
* `GooeyCapsuleModel.setTargetPosition(double)` overloads `setTargetPosition(double, double)`

#### G. Access Control, `static`, `final` & Command-Line Arguments (`args`)
* **Access modifiers:**
  * `private`: Encapsulates internal fields (all domain fields are `private final`) and helper methods (`deriveKey` in `PasswordHasher`).
  * `protected`: Allows subclasses to share parent behavior (`ObjectiveQuestion.evaluateSelectedOption(...)`, `AssessmentQuestion` constructor).
  * Package-private (no modifier): Used intentionally for internal collaborators (`PriSynchronizer`, `Launcher.writeCrashLog`).
  * `public`: Exposed API contracts across packages (`AuthService`, `WeightedGradable`, `PlacementRepository`).
* **`static`:** Belongs to the class rather than an instance. Used for constants (`PasswordHasher.ITERATIONS = 65_536`), stateless utilities (`WeightedGradable.roundScore`, `StringNormalizer.normalize`, `DatabaseConfig.load()`), and factory methods (`Result.ok(...)`, `DifficultyTier.fromCode(...)`).
* **`final`:**
  * On a **field**: assigned once in declaration/constructor (e.g., immutable `Attempt` and `TopicMetric` fields).
  * On a **method**: cannot be overridden by subclasses (`AssessmentQuestion.findOption(...)`, `RubricQuestion.resolveTraitAxis(...)`, `ObjectiveQuestion.evaluateSelectedOption(...)`).
  * On a **class**: cannot be subclassed (`public final class PasswordHasher`, concrete question types `MultipleChoiceQuestion`, `FillInBlankQuestion`).
* **Command-Line Arguments (`String[] args`):** Passed into `Launcher.main(String[] args)` and forwarded by JavaFX `Application.getParameters().getRaw()` into `MainApp.start(...)`, which converts them to `String[]` and hands them to `CliArguments.parse(rawArgs)` to parse `--offline`, `--mode=...`, `--batch=...`, `--seed-demo`, and `--help`.

---

### Unit 2: Inheritance, `super`, Overriding, Dynamic Method Dispatch, Abstract Classes, Packages & Interfaces

#### A. Inheritance & the 7-Format Polymorphic Question Hierarchy
Inheritance lets subclasses reuse and specialize behavior from a parent (`IS-A` relationship). Here is the exact inheritance tree inside `com.agrelius.placementeval.domain`:

```text
                    <<interface>> WeightedGradable
                                  ^
                                  | implements
                    <<abstract>> AssessmentQuestion
                      ^                       ^
                      | extends               | extends
        <<abstract>> ObjectiveQuestion   <<abstract>> RubricQuestion
         ^         ^          ^           ^        ^         ^          ^
         |         |          |           |        |         |          |
    Multiple   TrueFalse  FillInBlank  Likert   Trait  Behavioral  TechStack
     Choice                             Agree            Scenario     Case
```

* **`super` keyword:** Every concrete question subclass invokes `super(...)` as the **first statement** in its constructor so `AssessmentQuestion` validates `WeightedGradable.validateWeights(baseWeight, negativePenalty)` and initializes shared identity, prompt, topic domain, and option lists once cleanly.
* **Why `ObjectiveQuestion` and `RubricQuestion` are intermediate `abstract` classes:**
  * `ObjectiveQuestion` factors out shared binary/option-weight grading with negative marking (`evaluateSelectedOption`: multiplies `maxWeightedScore() * option.optionWeight()` if optimal/positive, or applies `-weightedPenalty()` if wrong). `MultipleChoiceQuestion` and `TrueFalseQuestion` call it, while `FillInBlankQuestion` overrides `evaluate(...)` differently using `StringNormalizer.matches(...)` against `acceptedAnswer()`.
  * `RubricQuestion` enforces `negativePenalty = 0.0` (behavioral/design scenarios never give negative marks!), implements partial-credit evaluation `clampWeightedScore(roundScore(maxWeightedScore() * chosen.optionWeight()))`, and adds `resolveTraitAxis(UUID selectedOptionId)` for 5-axis personality profiling.

#### B. Method Overriding & Dynamic Method Dispatch (Runtime Polymorphism)
When `WeightedScoringEngine.evaluateQuestion(AssessmentQuestion question, AttemptResponse response)` executes:
```java
double earned = question.evaluate(response);
```
At compile time, Java only sees the abstract reference type `AssessmentQuestion`. At **runtime**, the JVM inspects the actual heap object (`MultipleChoiceQuestion`, `FillInBlankQuestion`, `BehavioralScenarioQuestion`, etc.) and invokes that subclass's overridden `evaluate(AttemptResponse)` method! No giant `if/else` chain switching on question type is needed to compute marks.

Similarly, `ReportExporter exporter = new PdfReportExporter();` (or `new HtmlCsvReportExporter(...)`) lets `AttemptHistoryView.exportSelectedAttempt(ReportExporter exporter, File explicitTarget)` write PDF, HTML, or CSV cleanly through one polymorphic interface call `exporter.export(bundle, target)`.

#### C. `abstract` Classes vs `interface`s (+ Java 8/9+ Interface Methods)
* **Abstract classes** (`AssessmentQuestion`, `ObjectiveQuestion`, `RubricQuestion`) hold shared instance fields (`id`, `baseWeight`, `topicDomain`), constructors, and partial state. A class can extend only **one** superclass.
* **Interfaces** (`WeightedGradable`, `ReportExporter`, `CodedEnum`, `PlacementRepository`, plus listener/callback interfaces) define pure behavioral contracts and allow a class to implement **multiple** interfaces (e.g., `AssessmentQuestion implements WeightedGradable`).
* **All 4 Interface Method Types Demonstrated (matches Unit 2 syllabus explicitly):**
  1. **Abstract methods** (must be implemented): `WeightedGradable.evaluate(AttemptResponse)`, `ReportExporter.export(ReportExportBundle, File)`, `PlacementRepository.findUserById(UUID)`.
  2. **`default` interface methods** (reusable implementation over abstract methods):
     * `WeightedGradable`: `maxWeightedScore()`, `weightedPenalty()`, `clampWeightedScore(double)`.
     * `ReportExporter`: `suggestFileName(ReportExportBundle)`, `validateExportRequest(ReportExportBundle, File)`.
  3. **`static` interface methods** (utility helpers invoked on the interface itself):
     * `WeightedGradable.validateWeights(...)`, `WeightedGradable.roundScore(...)`.
     * `ReportExporter.formatScore(...)`, `escapeCsvField(...)`, `escapeHtml(...)`.
     * `CodedEnum.lookup(String typeName, CodedEnum[] values, String rawCode)`.
  4. **`private` interface methods** (encapsulated helper code shared only between methods of the same interface):
     * `WeightedGradable`: `private double scaleByDifficulty(double rawWeight)` (used by both `maxWeightedScore()` and `weightedPenalty()`) and `private static double clamp(double, double, double)`.
     * `ReportExporter`: helper `private static String sanitizeSlug(String raw)`.

#### D. Packages & Anonymous Inner Classes Implementing Interfaces
* Every domain, service, scoring, persistence, IO, and UI subsystem resides in its own package (`com.agrelius.placementeval.*`), enforcing encapsulation and clean imports (`import ...`). Package-private `PriSynchronizer` demonstrates package-level visibility restricting helper access to `service.*`.
* **Anonymous classes implementing Unit 2 interfaces:**
  * Inside `JdbcPlacementRepository`, database queries pass anonymous implementations of `SqlFunction<Connection, T>` and `SqlBinder` into `withConnection(...)` and `inTransaction(...)`.
  * Navigation/UI callbacks use clean single-purpose interfaces (`GooeyNavRail.DestinationListener`, `GooeyTabStrip.TabSelectionListener`, `LoginRegisterView.AuthListener`, `AutosaveSyncThread.SnapshotSink`, `CountdownTimerThread.TickListener`, `RankedBucket`'s anonymous `Comparator<T>`).

---

### Unit 3: Exception Handling & String Handling

#### A. Built-in Exception Hierarchy & Mechanics
All throwables derive from `Throwable`:
* `Error` (unrecoverable JVM failures such as `OutOfMemoryError`, not caught in business logic) vs `Exception`.
* **Checked Exceptions** (extend `Exception`, *not* `RuntimeException`): The compiler forces callers to handle them with `try/catch` or declare `throws ...` on the method signature. Used when recovery/escalation is part of the domain contract:
  * `InvalidRubricWeightException` (invalid question/blueprint weights)
  * `PortfolioValidationException` (malformed URL, blank project title, complexity out of `1..10`)
  * `AssessmentTimeExpiredException` (timer hit `00:00`, carrying `elapsedSeconds` and `allowedSeconds` metadata!)
  * `IOException` / `SQLException` (file exports, snapshots, JDBC queries)
* **Unchecked Exceptions** (extend `RuntimeException`): Represent precondition violations, security denials, or infrastructure errors:
  * `AuthenticationException` (bad credentials, duplicate email/roll)
  * `UnauthorizedRoleException` (e.g., Candidate calling `AdminStudioService`, blocked by `SessionContext.requireEvaluator()`)
  * `DatabaseConnectionException` (pool timeout, invalid config, SQL error wrapping)
  * `DuplicateAttemptException` (SQL state `23505` unique constraint violation)
  * Standard Java `IllegalArgumentException`, `NullPointerException` (via `Objects.requireNonNull`), `NoSuchElementException`.

#### B. Key Control Flows (`try`, multiple `catch`, `finally`, `throw`, `throws`, `try-with-resources`)
1. **`throw` vs `throws`:** `throw new InvalidRubricWeightException(...)` creates and throws an instance at a failure site; `throws InvalidRubricWeightException` in a method header warns callers that the checked exception may propagate.
2. **Multiple `catch` order rule:** Subclasses must be caught *before* superclasses! For example, `AssessmentArenaView.submitActiveAttempt` catches `InvalidRubricWeightException`, `PortfolioValidationException`, and then general `RuntimeException`.
3. **`finally` guarantee:** Executes whether `try` succeeds or catches an exception:
   * `PasswordHasher` zeros `char[]` password buffers in `finally`.
   * `JdbcPlacementRepository.inTransaction` restores `conn.setAutoCommit(previousAutoCommit)` and calls `pool.release(conn)` in `finally` so no borrowed connection is ever leaked back out of pool control!
4. **`try-with-resources` (`AutoCloseable`):** Automatically closes `PreparedStatement`, `ResultSet`, `FileInputStream`, `FileOutputStream`, `BufferedInputStream`, `BufferedOutputStream`, and `BufferedReader` cleanly even when exceptions occur (`JdbcPlacementRepository`, `OfflineSnapshotStore`, `PdfReportExporter`, `HtmlCsvReportExporter`, `DatabaseConfig`).

#### C. String Handling & `StringBuilder` (`StringNormalizer` & `ProofUrlValidator`)
* **`String` Immutability:** `java.lang.String` objects cannot be mutated in place. Calling `s.trim()`, `s.toLowerCase()`, or `s.replace(...)` always returns a brand-new `String`. Whenever many parts are concatenated in loops (building SQL filters, HTML reports, CSV rows, normalized answers), `StringBuilder` (`StringNormalizer`, `HtmlCsvReportExporter`, `JdbcPlacementRepository`) builds characters in a single mutable buffer instead of allocating `O(N^2)` temporary strings.
* **Core `String` APIs actively used:**
  * `length()`, `isEmpty()`, `isBlank()`
  * `charAt(int)` & `getChars(srcBegin, srcEnd, char[], dstBegin)` inside `StringNormalizer` and `ProofUrlValidator`
  * `indexOf('|', cursor)`, `indexOf('/')`, `substring(start, end)` for parsing pipe-delimited accepted answers (`"PreparedStatement|java.sql.PreparedStatement"`) and extracting URL authority hosts
  * `equals()`, `equalsIgnoreCase()`, `compareTo()` / `compareToIgnoreCase()`, `startsWith()`, `endsWith()`, `contains()`, `trim()`, `toLowerCase(Locale.ROOT)`, `toUpperCase(Locale.ROOT)`.

---

### Unit 4: Multithreading, File I/O Streams, Enumerations, Wrappers & Autoboxing

#### A. Multithreaded Programming (Threads, Priorities, Synchronization, `wait`/`notifyAll`, `join`)
Java runs the UI on the **JavaFX Application Thread** (and main setup on the `main` thread). Long-running disk saves or countdown sleeps must **never** freeze the UI thread.

1. **`CountdownTimerThread extends Thread` (`threads/CountdownTimerThread.java`):**
   * Priority set to `Thread.MAX_PRIORITY - 1` (`setDaemon(true)`) so countdown ticks remain responsive.
   * Synchronizes every read/write of `remainingSeconds`, `elapsedSeconds`, `paused`, `stopRequested`, and `expired` using an explicit monitor object `synchronized (stateLock)`.
   * Sleeps for `tickIntervalMillis`, computes `TimerUrgencyState` (`EMERALD` > 5 min, `AMBER` > 1 min, `CRIMSON` <= 1 min), invokes `TickListener.onTick(...)`, and at `0` instantiates and passes a checked `AssessmentTimeExpiredException` to `ExpirationListener` (which uses `Platform.runLater(...)` to auto-submit safely on the JavaFX UI thread!).
   * `stopAndJoin()` signals `stopRequested = true`, wakes locks with `stateLock.notifyAll()`, calls `interrupt()`, checks `isAlive()`, and blocks deterministically via `join(3000L)`.

2. **`AutosaveSyncThread extends Thread` (`threads/AutosaveSyncThread.java`):**
   * Priority `Thread.NORM_PRIORITY - 1`, `setDaemon(true)`.
   * Implements a classic **Producer-Consumer pattern** using an `ArrayDeque<AutosaveSnapshot>` guarded by `synchronized (queueLock)`:
     * **Producer (UI/Session):** Calls `enqueue(AutosaveSnapshot)`, acquires `queueLock`, appends with `queue.addLast(snapshot)`, and wakes the sleeping worker with `queueLock.notifyAll()`.
     * **Consumer (`run()`):** Loops inside `synchronized (queueLock)`. Whenever `queue.isEmpty() && !stopRequested`, it calls `queueLock.wait()` (inside a `while` loop to guard against spurious wakeups!) releasing the monitor lock until new snapshots arrive. Once woken, it polls the snapshot, drops the lock before slow disk I/O (`persistenceSink.persist(next)`), and increments `processedCount`.

3. **Synchronized JDBC Connection Pool (`db/JdbcConnectionPool.java`):**
   * Uses `synchronized` on `borrow()`, `release(Connection)`, and `close()`, plus `wait(remaining)` and `notifyAll()` so concurrent threads safely share up to `maxPoolSize` connections without race conditions!

#### B. File I/O Streams (`java.io`)
All file operations follow Unit 4 `java.io.File` and byte/character stream pipelines:
* **`OfflineSnapshotStore` (`io/OfflineSnapshotStore.java`):** Binary serialization pipeline using `FileOutputStream` -> `BufferedOutputStream` -> `DataOutputStream` for writing and `FileInputStream` -> `BufferedInputStream` -> `DataInputStream` for reading. Writes a 4-byte magic header `"MPE1"`, format version `1`, `UUID` pairs as two `long`s (MSB/LSB), timestamps as `long` epoch millis, response counts (validated `0..10_000`), and per-response booleans/strings/doubles.
* **`HtmlCsvReportExporter` (`io/HtmlCsvReportExporter.java`):** Builds HTML5 and RFC-4180 CSV content via `StringBuilder`, encodes as UTF-8 bytes, and flushes through `FileOutputStream` -> `BufferedOutputStream`.
* **`PdfReportExporter` (`io/PdfReportExporter.java`):** Streams multi-page A4 OpenPDF `Document` output directly through `FileOutputStream` -> `BufferedOutputStream`.
* **`DatabaseConfig.parseDotEnv(File)` (`db/DatabaseConfig.java`):** Reads `.env` line-by-line via `FileInputStream` -> `InputStreamReader(UTF-8)` -> `BufferedReader` (`readLine()`).
* **`Launcher.writeCrashLog(Throwable)` (`Launcher.java`):** Uses `File.mkdirs()` and `FileOutputStream` -> `OutputStreamWriter` -> `BufferedWriter` to write crash diagnostics to `~/.meridian-placement-eval/startup.log`.

#### C. Enumerations (`enum`)
Enums are special type-safe classes representing fixed sets of constants with constructors, fields, and behavior:
* Every domain enum implements **`CodedEnum`** (`code()`), with static `fromCode(String)` powered by `CodedEnum.lookup(...)`.
* **9 Domain Enums + 2 UI/CLI Enums:**
  * `DifficultyTier` (`EASY=1.00`, `MEDIUM=1.25`, `HARD=1.50` multipliers)
  * `QuestionType` (7 formats with `objective` boolean flag)
  * `TopicDomain` (7 placement domains)
  * `MasteryStatus` (`STRENGTH >= 75.0`, `DEVELOPING >= 50.0`, `WEAKNESS < 50.0`)
  * `ReadinessBand` (`ELITE_READY >= 85.0`, `PLACEMENT_READY >= 70.0`, `DEVELOPING >= 50.0`, `NEEDS_INTERVENTION < 50.0`)
  * `TimerUrgencyState` (`EMERALD`, `AMBER`, `CRIMSON` with color hex codes)
  * `ProjectType` (6 project categories)
  * `TraitAxis` (5 rubric personality dimensions)
  * `UserRole` (`CANDIDATE`, `EVALUATOR`)
  * `CliArguments.LaunchMode`, `HtmlCsvReportExporter.OutputFormat`, `FiveStatePane.ViewState`, `ToastBanner.Tone`, `TactileCopperButton.Variant`, `NavDestination`.

#### D. Type Wrappers & Autoboxing/Unboxing
Java primitives cannot be placed inside generic collections like `List<Integer>` or `Map<TopicDomain, Double>`. Type wrappers (`Integer`, `Double`, `Boolean`) bridge that gap:
* **Autoboxing:** Converting primitive `double` -> `Double` or `int` -> `Integer` automatically when inserting into maps (`earnedByTopic.put(topic, delta)`, `timeSpentByQuestion.put(id, prev + delta)`).
* **Unboxing:** Extracting primitive values for arithmetic (`double max = maxVal != null ? maxVal : 0.0`). Note why explicit `!= null` checks matter before unboxing: unboxing a `null` `Integer` or `Double` throws `NullPointerException`. Also remember `Integer` caches values `-128..127` for `==`, so always compare wrapper objects with `.equals(...)` (covered in `V003` Question `Q118`).

---

### Unit 5: Generics & Collections Framework

#### A. Custom Generic Types (`<T>`, `<T, E>`, Bounded Type Parameters)
* **`Pair<A, B>` (`domain/Pair.java`):** Generic two-element immutable value holder.
* **`Result<T, E>` (`domain/Result.java`):** Generic sum type holding either an `ok(T)` result or a typed `err(E)` failure, with `map`, `flatMap`, `mapError`, and `orElse`, parameterized by the `Result.ValueMapper<A, B>` generic interface (compile-time type safety without casting).
* **`RankedBucket<T extends Comparable<T>>` (`domain/RankedBucket.java`):** Demonstrates a **bounded type parameter** (`<T extends Comparable<T>>`), guaranteeing that any `T` stored in the bucket supports `compareTo(...)`. Supports `natural()` and `descending()` ranking and `topN(int limit)` slicing.

#### B. How Each Collection Class Is Applied & Why
| Collection / Interface | Where Used in Meridian | Exact Purpose & Time/Ordering Property |
| :--- | :--- | :--- |
| **`ArrayList<E>`** | Questions list, options list, blueprint IDs, batch leaderboard buffer | Resizable array with `O(1)` indexed random access (`questions.get(i)` in Arena palette) and compact iteration. |
| **`LinkedList<E>` + `Iterator`** | `SolutionReviewFilter`, `WeightedScoringEngine`, `CompositePriCalculator`, `PlacementReadinessReport` | Doubly-linked list enabling `O(1)` structural removal via explicit `iterator.remove()` during `while (iterator.hasNext())` filtering without `ConcurrentModificationException`. |
| **`ArrayDeque<E>`** | `AutosaveSyncThread`, `JdbcConnectionPool` | High-performance FIFO/double-ended queue (`addLast`, `pollFirst`, `removeFirst`) without `LinkedList` node allocation overhead. |
| **`HashMap<K, V>`** | `DatabaseConfig` env map, `ArenaSessionModel` answer/time maps, `WeightedScoringEngine` trait accumulators, `TopicWeaknessAnalyzer` | `O(1)` expected key-value lookups (`questionById.get(id)`, `selectedOptionByQuestion.get(qId)`). |
| **`LinkedHashMap<K, V>`** | `JdbcPlacementRepository` grouped SQL joins (`fetchAllOptionsGrouped`, `evaluateCompanyCutoffsForUser`) | Preserves SQL `ORDER BY` insertion order while still giving `O(1)` grouping by parent UUID. |
| **`TreeMap<K, V>`** | `AssessmentExecutionService.getChronologicalAttemptHistory`, `DashboardOverviewView`, `AttemptHistoryView` | Red-Black tree keeping `Attempt` entries strictly sorted by `Instant` timestamp (`timeline.lastEntry()`, `timeline.descendingMap()`). |
| **`HashSet<E>`** | `PortfolioEvaluator`, `ArenaSessionModel.flaggedQuestions`, `JdbcPlacementRepository` | `O(1)` uniqueness set ensuring duplicate tech stack tags are never double-counted. |
| **`TreeSet<E>` + `Comparable`** | `CareerAndPortfolioService.getBatchLeaderboard`, `BatchLeaderboardView` | Self-sorting unique set relying on `LeaderboardEntry implements Comparable<LeaderboardEntry>` (`batchRank` ascending, `compositePri` descending). |
| **`PriorityQueue<E>`** | `TopicWeaknessAnalyzer.analyze` -> `RemediationAction` | Binary min-heap polling weakest topics first (largest target deficit % first via `RemediationAction.compareTo`) to generate an ordered study roadmap. |
| **`Comparator<T>`** | `CareerAndPortfolioService.RecommendationComparator`, `RankedBucket` | External custom comparison objects allowing multiple sort orders (`maxOverallDeficitPct`, then `cgpaGap`, then company/role name) without modifying domain classes. |

---

## 5. Scoring Mathematics, Portfolio Engine & Security Internals

### Step-by-Step Scoring Math (Verified Directly from Code)

1. **Per-Question Maximum & Penalty (`WeightedGradable.java`):**
   * `maxWeightedScore = roundScore(baseWeight * difficultyTier.multiplier())`
     * Multipliers: `EASY = 1.00`, `MEDIUM = 1.25`, `HARD = 1.50`.
   * `weightedPenalty = roundScore(negativePenalty * difficultyTier.multiplier())`
   * Example: A `HARD` MCQ with `baseWeight = 4.0` and `negativePenalty = 1.0` has `maxWeightedScore = 6.0` and `weightedPenalty = 1.5`.

2. **Per-Question Earned Score (`AssessmentQuestion` Subclasses):**
   * `MultipleChoiceQuestion` / `TrueFalseQuestion` (`ObjectiveQuestion`):
     * Unanswered (`selectedOptionId == null`): `0.0`
     * Optimal or positive-weight option: `roundScore(maxWeightedScore * option.optionWeight())`
     * Wrong option: `-weightedPenalty`
   * `FillInBlankQuestion`:
     * Blank response: `0.0`
     * Matches `acceptedAnswer` (or any `|`-separated variant via `StringNormalizer.matches`): `maxWeightedScore`
     * Mismatch: `-weightedPenalty` (note `0.0` penalty when configured as non-negative-marked)
   * `LikertAgreementQuestion`, `PersonalityTraitQuestion`, `BehavioralScenarioQuestion`, `TechStackCaseQuestion` (`RubricQuestion`):
     * `clampWeightedScore(roundScore(maxWeightedScore * chosen.optionWeight()))` (always `negativePenalty == 0.0`)
     * Also maps `chosen.resolvedTraitAxis()` into the 5-axis `TraitAxis` accumulators (`ANALYTICAL_RIGOR`, `SYSTEMS_THINKING`, `OWNERSHIP`, `COLLABORATION`, `ADAPTABILITY`).

3. **Overall Test Percentage (`WeightedScoringEngine.java`):**
   $$\text{testScorePct} = \text{clampPercentage}\left(\frac{\sum \text{earnedWeight}}{\sum \text{maxWeightedScore}} \times 100.0\right)$$
   Note: Negative marks can push `totalEarned` down, but `clampPercentage` bounds percentages cleanly to `[0.00, 100.00]` rounded to 2 decimal places (`Math.round(clamped * 100.0) / 100.0`).

4. **Topic Mastery Classification (`TopicWeaknessAnalyzer.java`):**
   For each `TopicDomain` present in the blueprint:
   $$\text{accuracyPct} = \text{clampPercentage}\left(\frac{\text{earnedPoints}}{\text{maxPoints}} \times 100.0\right)$$
   * **Strength:** `accuracyPct >= 75.0`
   * **Developing:** `50.0 <= accuracyPct < 75.0`
   * **Weakness:** `accuracyPct < 50.0`
   Every topic below target (`75.0%` default) enters `PriorityQueue<RemediationAction>` ordered by largest gap first.

5. **Portfolio Proof-of-Work Score (`PortfolioEvaluator.java`):**
   Each validated `PortfolioArtifact` (`ProofUrlValidator` verifies HTTP/HTTPS host + non-localhost, `complexityScore` in `1..10`) earns up to `100` points:
   * Complexity: `(complexityScore / 10.0) * 55.0` (up to **55 pts**)
   * Git Hosting (`github.com`, `gitlab.com`, `bitbucket.org`, `codeberg.org`, or `*.github.com`): **15 pts** (other valid HTTP(S) repo URLs earn **10 pts**)
   * Live Demo URL provided: **10 pts** (else **0 pts**)
   * Proof Evidence >= 20 characters: **5 pts** (else **2 pts**)
   * Evaluator Verified (`verifiedByEvaluator == true`): **15 pts** (else **0 pts**)
   Aggregate portfolio score adds:
   * Average score across all submitted artifacts
   * Tech-stack breadth bonus: `min(5.0, max(0, uniqueStacks.size() - 2) * 1.25)`
   * Optional target-role alignment bonus: `min(5.0, matchedTargetStacks * 1.5)`
   Clamped to `[0.00, 100.00]`.

6. **Composite Placement Readiness Index & Band (`CompositePriCalculator.java`, `ReadinessBand.java`):**
   $$\text{compositePri} = \text{clampPercentage}\left(\frac{\text{testScorePct} \times \text{testWeightPct}}{100.0} + \frac{\text{portfolioScorePct} \times \text{portfolioWeightPct}}{100.0}\right)$$
   *(Default blueprint split: 70% Test + 30% Portfolio, enforced by `testWeightPct + portfolioWeightPct == 100.0` in both Java and SQL constraint `chk_blueprint_weights_sum`!)*
   * **Bands:** `ELITE_READY` (`>= 85.0`), `PLACEMENT_READY` (`>= 70.0`), `DEVELOPING` (`>= 50.0`), `NEEDS_INTERVENTION` (`< 50.0`).

### Authentication Security (`PasswordHasher.java` & `SessionContext.java`)
* **Never stores plaintext passwords:** Generates a fresh 16-byte cryptographic salt (`SecureRandom`), derives a 256-bit key using `PBKDF2WithHmacSHA256` with **65,536 iterations** (`SecretKeyFactory`), and encodes both hash and salt in Base64.
* **Constant-time verification:** Compares derived digest bytes against stored digest bytes using `MessageDigest.isEqual(...)` to resist timing side-channel attacks.
* **Role-Based Access Control (RBAC):** `SessionContext` wraps the signed-in `UserProfile` with `synchronized` accessors (`requireSignedIn()`, `requireEvaluator()`, `requireCandidate()`), throwing `UnauthorizedRoleException` if a candidate tries to invoke Admin Studio operations.

---

## 6. Database Schema, Views & JDBC Layer (AAT Rubric Core)

### Relational Schema (`V001__initial_schema.sql`)
12 normalized tables linked by foreign keys and integrity `CHECK`/`UNIQUE` constraints:
1. `users` (UUID PK, unique `email`, unique `roll_number`, `role` check, `cgpa` check `0..10`, salted PBKDF2 hash/salt)
2. `questions` (UUID PK, `question_type`, `topic_domain`, `difficulty_tier`, `base_weight > 0`, `negative_penalty >= 0`)
3. `question_options` (`question_id` FK ON DELETE CASCADE, `option_weight` `0..1`, optional `trait_axis`, `is_optimal`)
4. `assessment_blueprints` (`duration_seconds >= 60`, `test_weight_pct + portfolio_weight_pct = 100.00`)
5. `blueprint_questions` (composite PK `(blueprint_id, question_id)`, ordered by `display_order`)
6. `attempts` (`user_id` FK, `blueprint_id` FK, `elapsed_seconds >= 0`, `test_score_pct`, `portfolio_score_pct`, `composite_pri`, `readiness_band`)
7. `attempt_responses` (`attempt_id` FK ON DELETE CASCADE, `question_id` FK, unique `(attempt_id, question_id)`)
8. `attempt_topic_metrics` (`attempt_id` FK ON DELETE CASCADE, `topic_domain`, `accuracy_pct`, `mastery_status`)
9. `portfolio_projects` (`user_id` FK ON DELETE CASCADE, `project_type`, `complexity_score` `1..10`, `verified_by_admin`, `computed_score`)
10. `companies` (`name` UNIQUE, `tier`, `industry`, `hiring_cycle`)
11. `company_roles` (`company_id` FK ON DELETE CASCADE, `min_pri`, `min_cgpa`, `preferred_project_type`)
12. `role_topic_cutoffs` (`role_id` FK ON DELETE CASCADE, `topic_domain`, `min_topic_pct`)

*(Plus `schema_migrations` created by `SchemaMigrationRunner`.)*

### Analytical SQL Views (`V001__initial_schema.sql`)
1. **`v_batch_leaderboard`**: Uses two SQL window functions (`ROW_NUMBER() OVER (PARTITION BY a.user_id ORDER BY a.composite_pri DESC, a.submitted_at DESC)` to select each candidate's best attempt, and `DENSE_RANK() OVER (PARTITION BY u.batch_code ORDER BY ...)` to compute tie-aware ranks per batch), joined with portfolio verification counts.
2. **`v_cohort_topic_weakness`**: Aggregates `AVG(accuracy_pct)`, `MIN`, `MAX`, `sample_count`, and `weakness_count` grouped by `(batch_code, topic_domain)`.
3. **`v_company_role_catalog`**: Joins `companies` and `company_roles`.

### JDBC Engineering Highlights (`db.*`)
* **Dual Adapter Portability (`DatabaseConfig`):** Works out-of-the-box offline with embedded H2 in PostgreSQL compatibility mode (`MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH`), or connects online to Supabase PostgreSQL with mandatory `sslmode=require` verification.
* **Connection Pooling (`JdbcConnectionPool`):** Thread-safe synchronized pool borrowing/returning `Connection`s, validating health with `isValid(2)` and `SELECT 1`, and rolling back dirty auto-commit state on `release`.
* **Idempotent Schema Migrations (`SchemaMigrationRunner`):** Reads `V001`, `V002`, and `V003` SQL scripts from classpath resources, checks `DatabaseMetaData.getTables(...)`, computes SHA-256 checksums (`MessageDigest` + `HexFormat`), splits statements safely honoring quoted strings, and executes each migration inside an explicit JDBC transaction.
* **SQL Injection Prevention & Atomic Multi-Table Writes (`JdbcPlacementRepository`):**
  * **100% `PreparedStatement` with `?` placeholders** (zero string-concatenated user input in SQL).
  * **`saveSubmittedAttempt(...)` Transaction:** Disables `autoCommit`, inserts row into `attempts`, batch-inserts `attempt_responses` (`addBatch()` + `executeBatch()`), batch-inserts `attempt_topic_metrics`, and calls `conn.commit()` (or rolls back everything via `rollbackQuietly(conn)` if any step fails!). Translates SQL state `23505` into `DuplicateAttemptException`.

---

## 7. JavaFX Desktop GUI & Physics Layer (AAT Rubric Core)

### Visual Design System ("Obsidian Copper Atelier")
* **Typography & Color Tokens (`ObsidianCopperTokens.java`, `FontRegistry.java`, `obsidian-copper.css`):**
  * Fonts bundled directly under `src/main/resources/fonts/`: *Fraunces 72pt NonWonky* (display titles), *Manrope* (UI controls & tables), and *JetBrains Mono* (tabular countdown clock, code stacks, numeric scores).
  * Color palette: Deep Obsidian `#070709` void background, `#15151B` elevated cards, `#F4EFE6` ivory ink, `#D98A4E` copper accent, plus semantic Emerald `#3DD68C`, Amber `#F2B84B`, and Crimson `#FF5D73`.
* **Vector Icons & Concentric Radii (`VectorIcons.java`, `ConcentricRadius.java`):** All UI icons use scalable JavaFX `SVGPath` vectors (zero OS-dependent Unicode emojis that render inconsistently), and nested containers calculate inner corner radii mathematically (`outerRadius - padding`).
* **Pure JavaFX Glass & Physics (`AmbientObsidianBackdrop`, `RefractiveGlassPane`, `GooeyMetaballLayer`, `SpringPhysicsEngine`):**
  * `SpringPhysicsEngine` runs a fixed-substep (`1/240s`) 4th-order Runge-Kutta (RK4) damped harmonic oscillator loop driven by JavaFX `AnimationTimer`, supporting reduced-motion accessibility mode (`setReducedMotion(true)`) and deterministic unit-test stepping (`step(dtSeconds)`).
  * `FiveStatePane` wraps views with five explicit UI states (`LOADING_SKELETON`, `EMPTY`, `POPULATED`, `ERROR`, `OFFLINE`) so no screen ever shows a blank crash or frozen spinner.

### Walkthrough of All 9 Application Screens
1. **`LoginRegisterView`**: Dual-tab Sign In & Candidate Registration with inline validation, error banners, PBKDF2 auth, and 1-click Demo Student / Demo Evaluator sign-in.
2. **`DashboardOverviewView`**: Candidate home showing latest Composite PRI gauge, attempt history summary, top Company Match cards, and Portfolio Proof summary.
3. **`AssessmentArenaView` (+ `DynamicCountdownHeader` & `ArenaSessionModel`)**: Blueprint picker, live timed assessment workspace, color-coded question palette (current/answered/flagged), `Back` button powered by `QuestionNavigationStack`, `Flag for Review` toggle, background autosave status readout, `Fast-Demo (1:05)` button to preview `Emerald -> Amber -> Crimson -> Auto-Submit` live, and instant grading.
4. **`ScorecardView` (+ `TopicMetricsView`)**: Overall PRI, Test %, Portfolio %, threshold pass/fail badge, per-topic accuracy progress bars grouped into Strengths/Developing/Weaknesses, 5-axis Trait Profile, and Remediation Roadmap queue.
5. **`SolutionReviewView`**: Question-by-question inspection backed by `GooeyTabStrip` + `SolutionReviewFilter` (`All`, `Incorrect`, `Flagged`, `Weak Topics`), showing candidate choice vs optimal answer, earned weight, and written explanation.
6. **`CompanyMatcherView`**: Buckets all company roles via SQL cutoff evaluation into `Eligible Now`, `Within Reach` (`<= 15%` deficit and CGPA met), and `Target Roadmap`, displaying exact topic deficits, required tech stack chips, and personalized action steps.
7. **`PortfolioHubView`**: Candidate project manager with live complexity slider (`1..10`), repo/demo URL validator, card list CRUD, and instant PRI recalculation (`PriSynchronizer`).
8. **`BatchLeaderboardView`**: Filterable batch standings displaying `DENSE_RANK()` rankings, Top-3 podium cards, and highlighted current-student row.
9. **`AttemptHistoryView`**: Chronological `TreeMap` timeline of past attempts with **Export PDF**, **Export HTML**, **Export CSV**, and **Save/Load Binary Snapshot (`.mpe`)** using JavaFX `FileChooser` and `OfflineSnapshotStore`.
10. **`AdminStudioView`** *(Evaluator Role Only)*: 5-tab administration studio (`Questions` CRUD for all 7 formats + options, `Blueprints` builder with live `testWeight + portfolioWeight == 100%` check, `Cutoffs` for Companies/Roles/Topic Cutoffs, `Verify Proof` toggle updating candidate PRI immediately, and `Analytics` cohort distribution + topic weakness heatmap).

---

## 8. Crosswalk: `26CS3PLOPL` Lab Programs (1 to 14) & `V003` Syllabus Assessment

Every single concept taught across BMSCE's 14 Java Lab programs has a direct counterpart inside this codebase (and a dedicated 25-question assessment blueprint `"26CS3PCOOP"` in [V003__oop_syllabus_assessment.sql](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/resources/db/migrations/V003__oop_syllabus_assessment.sql)):

| Lab / Unit | Official BMSCE Lab / Theory Requirement | Exact Implementation in Meridian Placement Eval |
| :--- | :--- | :--- |
| **Lab 1** | `Student` class with members, accept/display methods, multiple objects | `UserProfile`, `Company`, `PortfolioArtifact` classes created & displayed across UI cards/tables |
| **Lab 2** | `Book` class, constructors, overloaded `search()`, object arguments/returns, `static` counter | Overloaded methods in `CompositePriCalculator`, `TopicWeaknessAnalyzer`, `WeightedScoringEngine`; constructor chaining in all 7 question classes; `Result.map(...)` returning objects |
| **Lab 3a** | Abstract class `EnergySource` + subclasses + dynamic method dispatch | `WeightedGradable` -> `AssessmentQuestion` (abstract) -> `ObjectiveQuestion`/`RubricQuestion` -> 7 concrete subclasses dispatched at runtime in `WeightedScoringEngine` |
| **Lab 3b** | Interface + implementing classes + runtime polymorphism | `ReportExporter` interface implemented by `PdfReportExporter` & `HtmlCsvReportExporter`; polymorphic export in `AttemptHistoryView` |
| **Lab 4** | Multiple packages (`transaction`, `reports`), access modifiers, importing packages | Rubric-aligned modular packages (`interfaces`, `exceptions`, `threads`, `generics`, `collections`, `db`, `domain`, `auth`, `scoring`, `service`, `io`, `cli`, `ui.*`); package-private `PriSynchronizer` |
| **Lab 5** | Exception handling: invalid inputs, custom exception, multiple `catch`, `finally` | 7 custom exceptions (`InvalidRubricWeightException`, `AssessmentTimeExpiredException`, `PortfolioValidationException`, etc.), ordered `catch` blocks, `finally` connection release & password clearing |
| **Lab 8** | String handling: `length`, `substring`, `indexOf`, `equalsIgnoreCase`, `toLowerCase`, `startsWith`, `endsWith`, `replace`, `trim` | `StringNormalizer` (`charAt`, `getChars`, `substring`, `indexOf`, `compareTo`, `StringBuilder`), `ProofUrlValidator` (scheme & host parsing), `AuthService` (email validation) |
| **Lab 9** | Multithreaded reservation race-condition prevention via `synchronized`, `wait`/`notify`, `join` | `JdbcConnectionPool` (`synchronized` + `wait` + `notifyAll`), `AutosaveSyncThread` (`synchronized` queue + `wait`/`notifyAll`), `CountdownTimerThread` (`synchronized` + `isAlive` + `join`) |
| **Lab 10** | Enumerations & type wrappers / autoboxing | 9 `CodedEnum` enums (`ReadinessBand`, `MasteryStatus`, `DifficultyTier`, `TimerUrgencyState`, etc.) + `Integer`/`Double`/`Boolean` wrapper usage with null-safe unboxing |
| **Lab 11** | Generic class `<T1, T2>` + `BufferedReader` I/O | `Result<T, E>`, `Pair<A, B>`, `RankedBucket<T extends Comparable<T>>`, plus `BufferedReader` reading `.env` in `DatabaseConfig` |
| **Lab 12a & 12b** | `LinkedList`, `ArrayList`, `HashMap`, `Iterator` removal & traversal | `SolutionReviewFilter` (`LinkedList` + explicit `Iterator.remove()`), `ArrayList` question lists, `HashMap` ID indexes (`WeightedScoringEngine`, `ArenaSessionModel`) |

### Deliberate Syllabus Alignment vs Required Production Features
To follow the syllabus cleanly without breaking functionalities, security, DB, or GUI quality:
* **Replaced/Simplified to Syllabus Style (now 0 occurrences in `src/main`):** Software `PixelBuffer<IntBuffer>` shaders (`SdfRefractionKernel`), `CopyOnWriteArrayList`, `AtomicBoolean`, Java 16+ `record`s (all 33 converted to standard OOP classes), `var`, pattern `instanceof`, `switch ->`/`yield`, text blocks, multi-catch, varargs, `Stream` API, `Optional`/`OptionalInt`, Java 9+ collection factories (`List.of`/`Map.of`/`Set.of`/`List.copyOf`), `EnumMap`/`EnumSet`/`LinkedHashSet`, Java 8 `Map` lambdas (`merge`/`computeIfAbsent`/`getOrDefault`), `@FunctionalInterface`, `java.util.function.*`, `::` method refs, `BigDecimal` in JDBC, and `java.nio.file` (`Path`/`Files`).
* **Kept Intentionally (Required by Rubric, Features, or Security):**
  * **JavaFX 21** controls, layouts, CSS, properties, and JavaFX button/listener lambdas (explicitly required by AAT GUI rubric).
  * **JDBC (`Connection`, `PreparedStatement`, `ResultSet`, `DatabaseMetaData`)**, SQL views, and H2/PostgreSQL migrations (explicitly required by AAT Database & JDBC rubric).
  * **`try-with-resources`** (covered in BMSCE Unit 3 syllabus notes).
  * **`PasswordHasher` (`PBKDF2WithHmacSHA256`)**, `UUID` IDs, `java.time.Instant`/`DateTimeFormatter`, **`OpenPDF`**, and **JUnit 5** test suite.

---

## 9. AAT Grading Rubric Scorecard (40/40 Defense Checklist)

Use this checklist directly against `final java aat rubrics and week wise plan.docx`:

| Rubric Criterion | Max | How Meridian Placement Eval Satisfies "Exemplary" |
| :--- | :---: | :--- |
| **1. Problem Analysis & Solution Design** | 6 | Clear real-world problem (placement readiness evaluation across tests + verified proof-of-work + company cutoffs); clean layered architecture with documented ADRs and schema diagrams. |
| **2. Java OOP & Core Concepts** | 8 | Complete OOP design: `WeightedGradable` interface (all 4 method types), `AssessmentQuestion` abstract hierarchy (7 subclasses), dynamic method dispatch in `WeightedScoringEngine`, `CodedEnum` polymorphism, overloaded methods, constructor chaining (`this`/`super`), encapsulation (`private final` fields), and `static` helpers. |
| **3. JavaFX / Swing GUI Implementation** | 6 | 27 JavaFX classes across 10 full interactive views, `TableView` data bindings, input validation, `FiveStatePane` empty/loading/error/populated UX, toast notifications, RK4 spring animations, and live countdown colors. |
| **4. JDBC & Database Implementation** | 6 | 12 normalized tables + 3 SQL analytical views (`DENSE_RANK()`, `ROW_NUMBER()`, cohort aggregations); thread-safe `JdbcConnectionPool`; idempotent SHA-256 `SchemaMigrationRunner`; 100% SQL-injection-safe `PreparedStatement` CRUD & atomic `commit()`/`rollback()` transactions supporting both H2 offline and Supabase PostgreSQL. |
| **5. Advanced Java Features & Exception Handling** | 4 | Comprehensive Collections (`ArrayList`, `LinkedList`+`Iterator`, `HashMap`, `LinkedHashMap`, `TreeMap`, `HashSet`, `TreeSet`, `PriorityQueue`, `ArrayDeque`), bounded Generics (`RankedBucket`, `Result`, `Pair`), 9 Enums, Unit 4 `File` buffered/binary streams, 7 custom exceptions, and synchronized multithreading (`CountdownTimerThread`, `AutosaveSyncThread`). |
| **6. Teamwork & Collaboration** | 3 | Clear separation across rubric-aligned packages (`interfaces`, `exceptions`, `threads`, `generics`, `collections`, `db`, `domain`, `scoring`, `service`, `io`, `ui.*`, `test`) enabling clean multi-member ownership during presentation. |
| **7. Presentation & Demonstration** | 3 | Built-in Demo Student / Demo Evaluator buttons, **Fast-Demo Timer (01:05)** to show live timer urgency + auto-submit in seconds, real-time PRI updates when verifying portfolio projects, and instant PDF/HTML/CSV/snapshot export. |
| **8. Report & Documentation** | 4 | Full schema scripts (`V001`, `V002`, `V003`), architecture diagrams (`docs/ARCHITECTURE_DIAGRAMS.md`), ADRs (`docs/adr/`), and this complete Master Technical & Viva Guide (`docs/MASTER_REPORT_AND_VIVA_GUIDE.md`). |
| **Total** | **40** | **All technical criteria mapped to runnable, tested code.** |

---

## 10. 7-Minute Live Presentation & Demo Script

Follow this sequence during your final AAT presentation so the examiner sees every rubric requirement in action without delays:

1. **Minute 0:00 - 1:00 | Problem & Architecture:**
   * State the 3 placement problems solved (topic-blind scores, unverified portfolios, unknown company cutoff gaps) and briefly show the layered package diagram (`domain` -> `db` -> `scoring` -> `service` -> `ui`).
2. **Minute 1:00 - 2:00 | Candidate Sign-In & Readiness Hub:**
   * Click **Demo Student** (`aarav.sharma@meridian.edu` / `CS2026-001`) on `LoginRegisterView`.
   * Point out PBKDF2 hashed login, `DashboardOverviewView` gauges, latest PRI (`76.08` Placement Ready), and Top Company Matches.
3. **Minute 2:00 - 3:30 | Timed 7-Format Assessment Arena (`Concurrency` + `Polymorphism` + `Stack`):**
   * Navigate to **Assessment Arena**, select the **26CS3PCOOP OOP Syllabus Assessment** (`25` questions across Units 1-5) or **Full-Stack Blueprint**.
   * Answer an MCQ, Fill-in-the-Blank (`StringNormalizer`), and Scenario (`RubricQuestion`), click **Flag**, jump questions via the palette, and click **Back** (`QuestionNavigationStack` `int[]` array stack!).
   * Click **Fast-Demo (1:05)** if demonstrating timer transitions (`EMERALD` -> `AMBER` -> `CRIMSON` -> `AssessmentTimeExpiredException` auto-submit) and background `AutosaveSyncThread` status!
4. **Minute 3:30 - 4:30 | Scorecard, Solution Review & Company Cutoff Matcher:**
   * Show the calculated PRI, Topic Mastery buckets, `PriorityQueue` remediation roadmap, and 5-axis Trait Profile.
   * Switch to **Solution Review** and toggle tabs (`All`, `Incorrect`, `Flagged`, `Weak Topics`) powered by `LinkedList` + `Iterator`.
   * Open **Company Matcher** (`Eligible Now` vs `Within Reach` vs `Roadmap`) showing exact SQL deficit deltas.
5. **Minute 4:30 - 5:30 | Batch Leaderboard, Attempt History & File I/O Exports:**
   * Open **Leaderboard** (`v_batch_leaderboard` `DENSE_RANK()` SQL view), filter by `CS-2026`.
   * Open **Attempt History** (`TreeMap` timeline), click **Export PDF** (OpenPDF over `BufferedOutputStream`), **Export CSV**, and **Save Snapshot** (`.mpe` binary `DataOutputStream` file).
6. **Minute 5:30 - 6:30 | Evaluator Admin Studio (RBAC + Portfolio Verification PRI Recalculation):**
   * Sign out, click **Demo Evaluator** (`evaluator@meridian.edu`), show **Admin Studio** (5 tabs: Questions, Blueprints showing the 100% split check, Cutoffs, Verify Proof, Analytics Heatmap).
   * Toggle verification on a student's portfolio project and show that candidate's Composite PRI updates in the database!
7. **Minute 6:30 - 7:00 | Test Suite Proof:**
   * Optionally run `.\gradlew.bat test` (or show the 22 suites / 78 tests report) confirming automated verification across H2 JDBC and JavaFX views.

---

## 11. Comprehensive Viva / Examiner Q&A Bank (30 Questions)

### Core OOP & Inheritance (Units 1 & 2)
1. **Q: Where do you use inheritance and why?**  
   **A:** In `com.agrelius.placementeval.domain`, `AssessmentQuestion` is the abstract root extended by `ObjectiveQuestion` and `RubricQuestion`, which are further specialized by 7 `final` concrete classes (`MultipleChoiceQuestion`, `TrueFalseQuestion`, `FillInBlankQuestion`, `LikertAgreementQuestion`, `PersonalityTraitQuestion`, `BehavioralScenarioQuestion`, `TechStackCaseQuestion`). It eliminates duplicate validation/fields while keeping grading formulas modular.
2. **Q: Show an exact example of Dynamic Method Dispatch (Runtime Polymorphism) in your project.**  
   **A:** In `WeightedScoringEngine.evaluateQuestion(AssessmentQuestion question, AttemptResponse response)` (line 111), `question.evaluate(response)` is invoked through an `AssessmentQuestion` reference. At runtime, the JVM dispatches to `FillInBlankQuestion.evaluate`, `MultipleChoiceQuestion.evaluate`, or `RubricQuestion.evaluate` based on the actual object instance.
3. **Q: What is the difference between an `abstract` class and an `interface` in your codebase?**  
   **A:** `AssessmentQuestion` is an `abstract` class because all questions share state (`id`, `baseWeight`, `topicDomain`, `options`) and constructor validation. `WeightedGradable`, `ReportExporter`, and `PlacementRepository` are `interface`s defining pure behavioral contracts that multiple classes implement independently.
4. **Q: Give examples of `default`, `static`, and `private` methods inside an interface.**  
   **A:** Both `WeightedGradable` and `ReportExporter` use all three: e.g., `WeightedGradable` has `default maxWeightedScore()`, `static validateWeights(...)`, and `private scaleByDifficulty(...)` to share multiplier math cleanly inside the interface.
5. **Q: How is `super` used, and why must it be the first statement?**  
   **A:** Concrete question classes call `super(...)` first so parent `AssessmentQuestion` validates rubric invariants (`WeightedGradable.validateWeights`) and guarantees parent fields are initialized before any subclass logic executes.
6. **Q: Where did you use method overloading and constructor overloading?**  
   **A:** Method overloading: `CompositePriCalculator.calculate(...)` (two signatures), `TopicWeaknessAnalyzer.analyze(...)` (default 75% vs custom cutoff map), `WeightedScoringEngine.evaluate(...)` (list vs pre-indexed map). Constructor overloading: all 7 question subclasses delegate concise constructors to canonical constructors via `this(...)`.
7. **Q: Why are all domain entity classes declared `final` with `private final` fields?**  
   **A:** Immutability prevents accidental state corruption across threads (`AutosaveSyncThread`, UI thread) and guarantees collections/scoring snapshots remain consistent.
8. **Q: What is a `static` member vs an instance member in your app?**  
   **A:** Constants like `PasswordHasher.ITERATIONS` (`65_536`) and utility helpers like `StringNormalizer.normalize(...)` or `ReadinessBand.fromPri(...)` are `static` (belong to the class). `user.cgpa()` and `attempt.compositePri()` are instance members belonging to specific objects.

### Exceptions & Strings (Unit 3)
9. **Q: What checked vs unchecked exceptions did you create and why?**  
   **A:** Checked (`extends Exception`): `InvalidRubricWeightException`, `PortfolioValidationException`, `AssessmentTimeExpiredException` because callers must explicitly catch and handle validation errors or timer expiration. Unchecked (`extends RuntimeException`): `AuthenticationException`, `UnauthorizedRoleException`, `DatabaseConnectionException`, `DuplicateAttemptException`.
10. **Q: Why must custom catch clauses appear in subclass-before-superclass order?**  
    **A:** In Java (`AssessmentArenaView.submitActiveAttempt`), if a broad `RuntimeException` or `Exception` catch appeared first, more specific catches below it would become unreachable and fail to compile.
11. **Q: How do you prevent resource leaks if an SQL query or file write throws an exception?**  
    **A:** File/PDF/stream writers and `PreparedStatement`/`ResultSet` blocks use `try-with-resources`, and `JdbcPlacementRepository.inTransaction` uses a `finally` block to restore `autoCommit` and return the `Connection` via `pool.release(conn)`.
12. **Q: Why did you build `StringNormalizer` with `StringBuilder` and `char[]` instead of simple `+` concatenation?**  
    **A:** `String` is immutable, so `+` inside a loop allocates a new `String` each character. `StringNormalizer` uses `String.getChars` into a `char[]` array and builds normalized text cleanly in a `StringBuilder`, while supporting `|`-separated variant matching for `FillInBlankQuestion`.

### Multithreading, File I/O, Enums & Autoboxing (Unit 4)
13. **Q: How do `CountdownTimerThread` and `AutosaveSyncThread` avoid race conditions?**  
    **A:** Both protect mutable shared state (`remainingSeconds`, `paused`, `stopRequested`, `ArrayDeque<AutosaveSnapshot>`) with `synchronized (lock)` blocks. `AutosaveSyncThread` uses `while (queue.isEmpty() && !stopRequested) { queueLock.wait(); }` and `queueLock.notifyAll()` on enqueue/stop.
14. **Q: Why does `stopAndJoin()` use `isAlive()` and `join(3000L)`?**  
    **A:** Setting `stopRequested` and calling `notifyAll()` signals the thread to exit cleanly; `join(3000L)` waits deterministically for pending cleanup instead of killing a thread mid-write.
15. **Q: Why did you wrap `FileInputStream`/`FileOutputStream` in `BufferedInputStream`/`BufferedOutputStream`?**  
    **A:** Unbuffered file streams trigger an OS system call per read/write byte. Buffered wrappers batch transfers in an internal byte buffer (`OfflineSnapshotStore`, `PdfReportExporter`, `HtmlCsvReportExporter`), improving throughput while keeping Unit 4 `java.io.File` semantics.
16. **Q: Explain your binary `.mpe` snapshot format in `OfflineSnapshotStore`.**  
    **A:** Using `DataOutputStream`/`DataInputStream` over `BufferedOutputStream`/`BufferedInputStream`, it writes a 4-byte `"MPE1"` header, version `1`, 128-bit `UUID`s (two `long`s), elapsed seconds, timestamp, response count, and all `AttemptResponse` fields, rejecting tampered headers or invalid counts with `IOException`.
17. **Q: How are Java `enum`s more powerful here than plain integer constants?**  
    **A:** `CodedEnum` enums carry fields, constructors, and behavior (`DifficultyTier.multiplier()`, `ReadinessBand.fromPri(...)`, `TimerUrgencyState.fromRemainingSeconds(...)`) with compile-time type safety.
18. **Q: Name one autoboxing/unboxing pitfall you handled carefully.**  
    **A:** First, unboxing a `null` `Double` or `Integer` throws `NullPointerException`, so map lookups (`timeSpentByQuestion.get(id)`) check `!= null` before unboxing. Second, `Integer` caches `-128..127`, so wrapper objects must be compared via `.equals()`, not `==`.

### Generics & Collections (Unit 5)
19. **Q: Explain `<T extends Comparable<T>>` in `RankedBucket<T>`.**  
    **A:** It is an upper-bounded type parameter restricting `T` to types that can compare themselves via `compareTo(...)`, allowing `RankedBucket.natural()` and `descending()` to sort items safely at compile time without casts.
20. **Q: Why does `SolutionReviewFilter` use `LinkedList` and explicit `Iterator` instead of a `for-each` loop?**  
    **A:** Removing items inside a `for-each` loop triggers `ConcurrentModificationException`. Using `Iterator<ReviewEntry>` and calling `iterator.remove()` safely deletes non-matching items in place in `O(1)` per node.
21. **Q: Why do `AttemptHistoryView` and `BatchLeaderboardView` use `TreeMap` and `TreeSet` instead of `HashMap`/`HashSet`?**  
    **A:** `TreeMap<Instant, Attempt>` keeps attempts chronologically sorted (`descendingMap()`), and `TreeSet<LeaderboardEntry>` keeps leaderboard rows automatically sorted by `Comparable` (`batchRank`, `compositePri`) without duplicates.
22. **Q: Why use `PriorityQueue<RemediationAction>` in `TopicWeaknessAnalyzer`?**  
    **A:** To automatically order weak/developing topics from largest target deficit % to smallest so the student sees the highest-priority study topics first.

### JDBC, Security & JavaFX (AAT Required Rubrics)
23. **Q: How does your JDBC code prevent SQL Injection?**  
    **A:** Every single query and mutation in `JdbcPlacementRepository` uses `PreparedStatement` with `?` parameter bindings (`ps.setString(...)`, `ps.setObject(...)`, `ps.setDouble(...)`), never concatenating user text into SQL.
24. **Q: How do you guarantee atomicity when submitting an attempt across multiple tables?**  
    **A:** `saveSubmittedAttempt` uses `inTransaction(...)`: sets `conn.setAutoCommit(false)`, inserts into `attempts`, batch-inserts `attempt_responses` and `attempt_topic_metrics`, calls `conn.commit()`, and rolls back everything in `catch` if any statement fails.
25. **Q: How does your app run both offline and online without changing SQL queries?**  
    **A:** `DatabaseConfig` switches between embedded H2 in PostgreSQL compatibility mode (`MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH`) and Supabase PostgreSQL (`sslmode=require`), while `JdbcPlacementRepository` talks only to the `PlacementRepository` interface.
26. **Q: Explain `v_batch_leaderboard` in `V001__initial_schema.sql`.**  
    **A:** It uses `ROW_NUMBER() OVER (PARTITION BY a.user_id ...)` to pick each student's highest-PRI submitted attempt and `DENSE_RANK() OVER (PARTITION BY u.batch_code ...)` to assign batch ranks cleanly without skipping rank numbers on ties.
27. **Q: How are user passwords secured?**  
    **A:** `PasswordHasher` generates a 16-byte `SecureRandom` salt per user, derives a 256-bit key via `PBKDF2WithHmacSHA256` (65,536 iterations), compares hashes in constant time via `MessageDigest.isEqual`, and clears `char[]` arrays in `finally`.
28. **Q: How does JavaFX avoid freezing the UI window during countdowns or autosaves?**  
    **A:** Background tasks run on `CountdownTimerThread` and `AutosaveSyncThread`; any JavaFX node/label update triggered from a background thread is marshaled onto the JavaFX Application Thread using `Platform.runLater(...)`.
29. **Q: How does `QuestionNavigationStack` work in the Assessment Arena?**  
    **A:** Every time the candidate jumps via the question palette, `ArenaSessionModel` pushes the previous question index onto the `int[]`-backed `QuestionNavigationStack`. Clicking **Back** pops the top index and returns directly to that question.
30. **Q: How are your features verified automatically?**  
    **A:** JUnit 5 (`22` suites, `78` tests) verifies domain validation, `StringNormalizer` / `ProofUrlValidator`, polymorphic scoring, PRI calculation, thread synchronization (`stopAndJoin`, `wait`/`notifyAll`), JDBC CRUD & transactions against H2, PDF/HTML/CSV/snapshot I/O, and headless JavaFX views.
