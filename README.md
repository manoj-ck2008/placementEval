# Meridian Placement Eval

Java 21 + JavaFX 21 desktop placement-readiness studio backed by raw JDBC, a custom connection pool, timed multi-format assessments, portfolio scoring, company cutoff matching, and PDF exports. Connects to Supabase PostgreSQL or drops cleanly to embedded H2 (`MODE=PostgreSQL`) when campus Wi-Fi gives up.

## What It Does

- **Timed 7-Format Assessment Arena:** Supports MCQ, True/False, fuzzy-graded Fill-in-the-Blank, Likert, Personality Trait, Behavioral Scenario, and Tech-Stack Case items with difficulty weights, negative marking, stack-backed backtracking (`QuestionNavigationStack`), background `AutosaveSyncThread`, and a synchronized `CountdownTimerThread` that auto-submits at `00:00`.
- **Diagnostic Scorecard & Review:** Splits topics into Strengths (`>= 75%`), Developing (`50% - 74.99%`), and Weaknesses (`< 50%`), builds a `PriorityQueue` remediation plan, renders behavioral trait bars, and filters Solution Review items (`ALL`, `INCORRECT`, `FLAGGED`, `WEAK_TOPICS`) through a custom `Iterator`.
- **Portfolio Proof-of-Work Hub:** Validates repository and live demo URLs, scores complexity and verification proof, and recomputes the candidate's Placement Readiness Index (PRI) and role eligibility live.
- **Company Cutoff Matcher & Leaderboard:** Runs SQL `GREATEST(0.0, cutoff - actual)` gap checks across `companies`, `company_roles`, and `role_topic_cutoffs` alongside a `DENSE_RANK()` batch leaderboard.
- **Exports & Offline Snapshots:** Streams multi-page OpenPDF reports, HTML/CSV summaries, and binary `.mpe` attempt snapshots over `BufferedOutputStream` / `BufferedInputStream`.
- **Evaluator Admin Studio:** RBAC-gated (`SessionContext.requireEvaluator()`) management for the question bank, assessment blueprints, company cutoffs, portfolio verification, and cohort weakness heatmaps.

## Stack & Structure

- **Runtime & UI:** Java 21, Gradle 9.4, JavaFX 21 (`RefractiveGlassPane`, `SpringPhysicsEngine`, `UiFactory`, bundled `Fraunces`, `Manrope`, and `JetBrains Mono` fonts)
- **Persistence:** Raw JDBC (`JdbcConnectionPool`, `SchemaMigrationRunner`, `JdbcPlacementRepository`) targeting PostgreSQL and embedded H2, zero ORM
- **Exports & Tests:** OpenPDF + JUnit 5

Package layout under `src/main/java/com/agrelius/placementeval`:

- `interfaces/` (`CodedEnum`, `WeightedGradable`, `PlacementRepository`, `ReportExporter`)
- `exceptions/` (7 custom domain and validation exceptions)
- `threads/` (`CountdownTimerThread`, `AutosaveSyncThread`, `AutosaveSnapshot`)
- `generics/` (`Pair<K, V>`, `RankedBucket<T extends Comparable<T>>`, `Result<T, E>`)
- `collections/` (`QuestionNavigationStack`, `SolutionReviewFilter`)
- `db/` (`DatabaseConfig`, `JdbcConnectionPool`, `SchemaMigrationRunner`, `JdbcPlacementRepository`)
- `domain/`, `scoring/`, `service/`, `auth/`, `cli/`, `io/`, `ui/`

See [docs/ARCHITECTURE_DIAGRAMS.md](docs/ARCHITECTURE_DIAGRAMS.md) for system diagrams and the relational ER schema.

## Quick Start

### 1. Run Offline (Embedded H2, Zero Setup)

```powershell
.\gradlew.bat run --args="--offline"
```

Useful CLI flags:
- `--offline`: Force embedded H2 `MODE=PostgreSQL` (`data/meridian-placement-eval`)
- `--mode=student` or `--mode=admin`: Jump straight into Demo Candidate or Demo Evaluator mode
- `--seed-demo`: Ensure the demo catalog is seeded
- `--batch=CS-2026`: Pre-filter leaderboard and cohort views

### 2. Connect to Supabase PostgreSQL

1. Run [db/setup_supabase.sql](db/setup_supabase.sql) once in your Supabase SQL Editor.
2. Copy `.env.example` to `.env` and fill in your Postgres credentials:
```dotenv
PLACEMENTEVAL_MODE=postgres
SUPABASE_DB_URL=jdbc:postgresql://db.<project-ref>.supabase.co:5432/postgres?sslmode=require
SUPABASE_DB_USER=postgres
SUPABASE_DB_PASSWORD=<your-supabase-db-password>
```
3. Launch:
```powershell
.\gradlew.bat run
```

### Demo Credentials

- **Candidate:** `aarav.sharma@meridian.edu` (or `CS2026-001`) / `Student@2026`
- **Evaluator:** `evaluator@meridian.edu` (or `ADMIN-001`) / `Evaluator@2026`

## Test & Package

```powershell
.\gradlew.bat test
.\gradlew.bat packageDist
```

## License

MIT. See [LICENSE](LICENSE).
