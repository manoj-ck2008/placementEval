# Meridian Placement Eval - Architecture & System Diagrams

This document provides the verified architectural reference for **Meridian Placement Eval** (`com.agrelius.placementeval`), a Java 21 + JavaFX 21 desktop readiness evaluation platform backed by Supabase PostgreSQL and an embedded H2 `MODE=PostgreSQL` adapter.

---

## 1. System Architecture & Deep-Module Seams

The codebase is organized around narrow, testable seams so that domain logic, weighted scoring, JDBC persistence, concurrency, stream exports, and Obsidian Copper UI layers stay strictly decoupled.

```mermaid
flowchart TB
    subgraph UI["JavaFX 21 Obsidian Copper UI (com.agrelius.placementeval.ui.*)"]
        Shell["LoginRegisterView & DashboardOverviewView"]
        Arena["AssessmentArenaView & DynamicCountdownHeader"]
        Review["ScorecardView, TopicMetricsView & SolutionReviewView"]
        Career["CompanyMatcherView, PortfolioHubView, BatchLeaderboardView & AttemptHistoryView"]
        Admin["AdminStudioView (5 Evaluator Tabs)"]
        Graphics["RefractiveGlassPane (PixelBuffer) + SpringPhysicsEngine + GooeyNavRail"]
    end

    subgraph Services["Application Orchestration & Auth"]
        Auth["AuthService & SessionContext (PBKDF2WithHmacSHA256)"]
        Exec["AssessmentExecutionService"]
        CareerSvc["CareerAndPortfolioService & PriSynchronizer"]
        AdminSvc["AdminStudioService (requireEvaluator Guard)"]
    end

    subgraph Core["Pure Domain, Scoring, Concurrency & Stream I/O"]
        Domain["domain.* (7-Type AssessmentQuestion, WeightedGradable, QuestionNavigationStack)"]
        Scoring["scoring.* (WeightedScoringEngine, TopicWeaknessAnalyzer, PortfolioEvaluator, CompositePriCalculator)"]
        Threads["concurrency.* (CountdownTimerThread, AutosaveSyncThread)"]
        IO["io.* (ReportExporter, PdfReportExporter, HtmlCsvReportExporter, OfflineSnapshotStore)"]
    end

    subgraph Persistence["JDBC Seam & Dual Adapters"]
        RepoIf["PlacementRepository Interface"]
        JdbcRepo["JdbcPlacementRepository (PreparedStatement + Explicit Transactions)"]
        Pool["JdbcConnectionPool & SchemaMigrationRunner (DatabaseMetaData)"]
        PG["Supabase PostgreSQL (sslmode=require)"]
        H2["Embedded H2 (MODE=PostgreSQL)"]
    end

    UI --> Services
    Arena --> Threads
    Career --> IO
    Services --> Domain
    Services --> Scoring
    Services --> RepoIf
    RepoIf --> JdbcRepo
    JdbcRepo --> Pool
    Pool --> PG
    Pool --> H2
```

### Key Architectural Invariants
- **Pure Domain & Scoring**: `com.agrelius.placementeval.domain` and `com.agrelius.placementeval.scoring` have zero imports from `javafx.*` or `java.sql.*`.
- **Single Persistence Seam**: UI views and services never execute SQL directly; all persistence goes through `PlacementRepository` (`JdbcPlacementRepository`).
- **Dual-Adapter Parity**: `DatabaseConfig` switches cleanly between `AdapterMode.POSTGRES` (`sslmode=require`) and `AdapterMode.H2` (`MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH`) over shared migrations `V001__initial_schema.sql` and `V002__seed_catalog.sql`.

---

## 2. Normalized 12-Table PostgreSQL Entity-Relationship Diagram

Defined in [V001__initial_schema.sql](file:///c:/Users/manoj/AgreliusLabs/placementEval/src/main/resources/db/migrations/V001__initial_schema.sql) and [setup_supabase.sql](file:///c:/Users/manoj/AgreliusLabs/placementEval/db/setup_supabase.sql), alongside migration tracking in `schema_migrations` (`SchemaMigrationRunner`) and three analytical SQL views (`v_batch_leaderboard`, `v_cohort_topic_weakness`, `v_company_role_catalog`).

```mermaid
erDiagram
    USERS ||--o{ ATTEMPTS : takes
    USERS ||--o{ PORTFOLIO_PROJECTS : owns
    ASSESSMENT_BLUEPRINTS ||--o{ BLUEPRINT_QUESTIONS : orders
    QUESTIONS ||--o{ BLUEPRINT_QUESTIONS : included_in
    QUESTIONS ||--o{ QUESTION_OPTIONS : has
    ASSESSMENT_BLUEPRINTS ||--o{ ATTEMPTS : configures
    ATTEMPTS ||--o{ ATTEMPT_RESPONSES : records
    ATTEMPTS ||--o{ ATTEMPT_TOPIC_METRICS : summarizes
    QUESTIONS ||--o{ ATTEMPT_RESPONSES : answered_by
    QUESTION_OPTIONS ||--o{ ATTEMPT_RESPONSES : selected_option
    COMPANIES ||--o{ COMPANY_ROLES : offers
    COMPANY_ROLES ||--o{ ROLE_TOPIC_CUTOFFS : requires

    USERS {
        uuid id PK
        varchar email UK
        varchar roll_number UK
        varchar full_name
        varchar role
        varchar batch_code
        numeric cgpa
    }
    QUESTIONS {
        uuid id PK
        varchar question_type
        varchar topic_domain
        varchar difficulty_tier
        numeric base_weight
        numeric negative_penalty
        boolean active
    }
    QUESTION_OPTIONS {
        uuid id PK
        uuid question_id FK
        varchar option_label
        numeric option_weight
        varchar trait_axis
        boolean is_optimal
        int display_order
    }
    ASSESSMENT_BLUEPRINTS {
        uuid id PK
        varchar title
        int duration_seconds
        numeric test_weight_pct
        numeric portfolio_weight_pct
        numeric passing_pri
        boolean published
    }
    BLUEPRINT_QUESTIONS {
        uuid blueprint_id PK_FK
        uuid question_id PK_FK
        int display_order
    }
    ATTEMPTS {
        uuid id PK
        uuid user_id FK
        uuid blueprint_id FK
        timestamp started_at
        timestamp submitted_at
        int elapsed_seconds
        boolean auto_submitted
        numeric test_score_pct
        numeric portfolio_score_pct
        numeric composite_pri
        varchar readiness_band
    }
    ATTEMPT_RESPONSES {
        uuid id PK
        uuid attempt_id FK
        uuid question_id FK
        uuid selected_option_id FK
        text raw_text_answer
        numeric earned_weight
        numeric max_weight
        boolean flagged
    }
    ATTEMPT_TOPIC_METRICS {
        uuid id PK
        uuid attempt_id FK
        varchar topic_domain
        numeric earned_points
        numeric max_points
        numeric accuracy_pct
        varchar mastery_status
    }
    PORTFOLIO_PROJECTS {
        uuid id PK
        uuid user_id FK
        varchar project_type
        varchar tech_stack
        varchar repo_url
        int complexity_score
        boolean verified_by_admin
        numeric computed_score
    }
    COMPANIES {
        uuid id PK
        varchar name UK
        varchar tier
        varchar industry
    }
    COMPANY_ROLES {
        uuid id PK
        uuid company_id FK
        varchar role_title
        numeric min_pri
        numeric min_cgpa
        varchar preferred_project_type
    }
    ROLE_TOPIC_CUTOFFS {
        uuid id PK
        uuid role_id FK
        varchar topic_domain
        numeric min_topic_pct
    }
```

---

## 3. Weighted Scoring & Composite PRI Pipeline

Dynamic Method Dispatch evaluates each polymorphic `AssessmentQuestion` (`MultipleChoiceQuestion`, `TrueFalseQuestion`, `FillInBlankQuestion`, `LikertAgreementQuestion`, `PersonalityTraitQuestion`, `BehavioralScenarioQuestion`, `TechStackCaseQuestion`) and fuses test accuracy with `PortfolioEvaluator` inside `CompositePriCalculator`.

```mermaid
flowchart LR
    Q["Ordered Blueprint Questions (7 Formats)"] --> WSE["WeightedScoringEngine.evaluate()"]
    R["Candidate AttemptResponses"] --> WSE
    WSE -->|"Dynamic Dispatch: question.evaluate(response)"| Raw["Weighted Earned / Max + 5-Axis TraitProfile"]
    Raw -->|"Clamp [0, 100]"| TestPct["testScorePct"]
    Raw --> TWA["TopicWeaknessAnalyzer"]
    TWA --> Buckets["Strength (>=75%) | Developing (50-74.99%) | Weakness (<50%)"]
    TWA --> PQ["PriorityQueue<RemediationAction> (Largest Deficit First)"]

    Artifacts["PortfolioArtifacts + ProofUrlValidator"] --> PE["PortfolioEvaluator.evaluate()"]
    PE --> PfPct["portfolioScorePct (Complexity + Git + Demo + Evidence + Verified Bonus)"]

    TestPct --> PRI["CompositePriCalculator"]
    PfPct --> PRI
    BP["Blueprint Weights (testWeightPct + portfolioWeightPct = 100%)"] --> PRI
    PRI --> Report["final PlacementReadinessReport (PRI + ReadinessBand + LinkedList<ReviewEntry>)"]
    Report --> Filter["SolutionReviewFilter (Iterator: ALL | INCORRECT | FLAGGED | WEAK_TOPICS)"]
    Report --> Tx["JdbcPlacementRepository.saveSubmittedAttempt() (setAutoCommit=false -> commit/rollback)"]
```

---

## 4. Company Cutoff Gap SQL Matching Flow

`JdbcPlacementRepository.evaluateCompanyCutoffsForUser(userId, attemptId)` executes a parameterized multi-table SQL join computing `GREATEST(0.0, ...)` gaps directly in PostgreSQL / H2 `MODE=PostgreSQL`, then `CareerAndPortfolioService.evaluateCompanyMatches()` classifies roles into three actionable buckets.

```mermaid
flowchart TD
    In["Candidate (userId, attemptId)"] --> UserQ["Load UserProfile CGPA & Portfolio ProjectTypes"]
    UserQ --> SqlJoin["SQL Join: companies -> company_roles -> role_topic_cutoffs LEFT JOIN attempt_topic_metrics"]
    SqlJoin --> Deltas["Compute pri_gap, cgpa_gap, and topic_deficit_pct via GREATEST(0.0, cutoff - actual)"]
    Deltas --> Check{"priGap == 0 AND cgpaGap == 0 AND maxTopicDeficit == 0?"}
    Check -->|Yes| Eligible["ELIGIBLE_NOW (Emerald)"]
    Check -->|No| ReachCheck{"cgpaGap == 0 AND max(priGap, maxTopicDeficit) <= 15%?"}
    ReachCheck -->|Yes| Reach["WITHIN_REACH (Amber + Exact Deficit Pills)"]
    ReachCheck -->|No| Roadmap["TARGET_ROADMAP (Copper + Course & Project Actions)"]
```

---

## 5. Multithreaded Countdown & Autosave State Diagram

During an active assessment, `CountdownTimerThread` (`Thread.MAX_PRIORITY - 1`, `synchronized` `stateLock`) and `AutosaveSyncThread` (`Thread.NORM_PRIORITY - 1`, `synchronized` `queueLock` with `wait()`/`notifyAll()`) execute off the JavaFX Application Thread, marshaling UI updates via `Platform.runLater()` and terminating deterministically via `stopAndJoin()` (`join()`).

```mermaid
stateDiagram-v2
    [*] --> NormalEmerald : "Start CountdownTimerThread (> 300s)"
    NormalEmerald --> WarningAmber : "remainingSeconds <= 300 (5:00)"
    WarningAmber --> CriticalCrimson : "remainingSeconds <= 60 (1:00)"
    NormalEmerald --> Paused : "pauseTimer()"
    WarningAmber --> Paused : "pauseTimer()"
    CriticalCrimson --> Paused : "pauseTimer()"
    Paused --> NormalEmerald : "resumeTimer() (> 300s)"
    Paused --> WarningAmber : "resumeTimer() (<= 300s)"
    Paused --> CriticalCrimson : "resumeTimer() (<= 60s)"

    NormalEmerald --> ManualSubmit : "Candidate Submits"
    WarningAmber --> ManualSubmit : "Candidate Submits"
    CriticalCrimson --> ManualSubmit : "Candidate Submits"
    CriticalCrimson --> AutoExpired : "00:00 -> AssessmentTimeExpiredException"

    ManualSubmit --> Teardown : "AutosaveSyncThread.stopAndJoin() + CountdownTimerThread.stopAndJoin()"
    AutoExpired --> Teardown : "Auto-submit Attempt + stopAndJoin()"
    Teardown --> [*]
```

---

## 6. PixelBuffer Snell Refraction & RK4 Spring Physics Pipeline

UI glass surfaces (`RefractiveGlassPane`) and liquid navigation (`GooeyNavRail` / `GooeyTabStrip`) avoid CSS blur stalls by combining precomputed SDF normal LUTs with fixed-substep 4th-order Runge-Kutta (`SpringPhysicsEngine`) integration.

```mermaid
flowchart LR
    Resize["Pane Resize Event"] --> LUT["SdfRefractionKernel.buildLut(): Rounded-Box SDF + Inward Normals (nx, ny) + Edge Alpha"]
    Pointer["Mouse Move / Exit"] --> PointerSprings["SpringPhysicsEngine (SPRING_GENTLE RK4 1/240s substeps)"]
    NavClick["Nav / Tab Hover or Click"] --> Capsule["GooeyCapsuleModel (Leading SPRING_SNAPPY + Trailing SPRING_GOOEY)"]
    Capsule --> Metaball["GooeyMetaballLayer: Analytic Iso-Surface F(x, y) >= T"]

    LUT --> Frame["RefractiveGlassPane.renderFrame() (Zero Heap Allocations)"]
    PointerSprings --> Frame
    Backdrop["AmbientObsidianBackdrop"] --> Frame
    Frame --> Optics["Convex Magnification + 3-Tap Snell RGB Dispersion (nR=1.012, nG=1.018, nB=1.024) + Fresnel Rim"]
    Optics --> PixelBuf["JavaFX PixelBuffer<IntBuffer>.updateBuffer() -> WritableImage"]
```
