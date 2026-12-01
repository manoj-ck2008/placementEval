# Meridian Placement Eval

![Java 21](https://img.shields.io/badge/Java-21-007396?logo=openjdk)
![JavaFX 21](https://img.shields.io/badge/JavaFX-21-4285F4)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL%20%2F%20H2-JDBC-336791?logo=postgresql)
![Tests](https://img.shields.io/badge/JUnit%205-81%20Tests%20Passing-success)
![License](https://img.shields.io/badge/License-MIT-blue)

**Meridian Placement Eval** (`com.agrelius.placementeval`) is a standalone **Java 21 + JavaFX 21** desktop readiness evaluation platform backed by **Supabase PostgreSQL** via raw JDBC, with a zero-credential **H2 `MODE=PostgreSQL`** offline adapter.

It unifies a timed 7-format polymorphic technical and behavioral assessment engine, verified proof-of-work portfolio scoring, a composite **Placement Readiness Index (PRI)**, SQL-backed company role cutoff matching, a `DENSE_RANK()` batch leaderboard, standardized multi-page PDF/HTML/CSV exports, and an Evaluator Admin Studio inside an **Obsidian Copper Atelier** desktop interface.

---

## Core Capabilities

- **Timed 7-Format Assessment Arena**: Supports `MULTIPLE_CHOICE`, `TRUE_FALSE`, `FILL_IN_BLANK` (fuzzy `StringNormalizer` grading), `LIKERT_AGREEMENT`, `PERSONALITY_TRAIT`, `BEHAVIORAL_SCENARIO`, and `TECH_STACK_CASE` items with difficulty multipliers (`EASY=1.0`, `MEDIUM=1.25`, `HARD=1.5`), partial option credits, negative marking, `QuestionNavigationStack` backtracking, background `AutosaveSyncThread`, and a synchronized `CountdownTimerThread` header shifting Emerald (`> 5:00`) -> Amber (`<= 5:00`) -> Crimson (`<= 1:00`) with automatic submission at `00:00`.
- **Diagnostic Scorecard & Solution Review**: Separates topics into **Strengths** (`>= 75%`), **Developing** (`50% - 74.99%`), and **Weaknesses** (`< 50%`), generates a `PriorityQueue` remediation roadmap, renders 5-axis behavioral trait bars, and filters Solution Review items (`ALL`, `INCORRECT`, `FLAGGED`, `WEAK_TOPICS`) via an explicit `Iterator`.
- **Portfolio Proof-of-Work Hub**: Validates repository and live demo URLs (`ProofUrlValidator` / `PortfolioValidationException`), computes complexity + proof + verification scores (`PortfolioEvaluator`), and recalculates the candidate's Composite PRI and company eligibility in real time.
- **Company Cutoff Matcher & Batch Leaderboard**: Computes SQL `GREATEST(0.0, cutoff - actual)` gaps across `companies`, `company_roles`, and `role_topic_cutoffs`, grouping roles into **Eligible Now**, **Within Reach** (`<= 15%` deficit), and **Target Roadmap**, alongside a `DENSE_RANK()` batch leaderboard.
- **Stream-Based Exports & Offline Snapshots**: Generates multi-page OpenPDF reports (`PdfReportExporter`), Obsidian Copper HTML and RFC-4180 CSV summaries (`HtmlCsvReportExporter`), and binary `.mpe` attempt snapshots (`OfflineSnapshotStore`) over explicit `BufferedOutputStream`/`FileOutputStream` and `BufferedInputStream`/`FileInputStream` pipelines.
- **Evaluator Admin Studio**: Enforces `SessionContext.requireEvaluator()` across 5 tabs: Question Bank CRUD (all 7 types), Assessment Blueprints (enforcing 100% test/portfolio weight split), Company Cutoffs CRUD, Portfolio Artifact Verification, and Cohort Weakness Heatmap analytics.

---

## Tech Stack & Architecture

- **Language & Runtime**: Java 21 (Adoptium JDK 21), Gradle 9.4.1 (`java` + `application` plugins)
- **Desktop UI**: OpenJFX 21 (`javafx-base`, `javafx-graphics`, `javafx-controls`, `javafx-swing`) with pure Java `PixelBuffer<IntBuffer>` 3-tap Snell RGB refraction (`RefractiveGlassPane`), RK4 damped harmonic springs (`SpringPhysicsEngine`), analytic 2D metaball navigation (`GooeyCapsuleModel`, `GooeyNavRail`, `GooeyTabStrip`), `SVGPath` glyphs (`VectorIcons`), and bundled SIL-OFL `Fraunces`, `Manrope`, and `JetBrains Mono` fonts
- **Persistence**: Raw JDBC (`PlacementRepository` / `JdbcPlacementRepository`), `JdbcConnectionPool`, and `SchemaMigrationRunner` (`DatabaseMetaData`) targeting Supabase PostgreSQL (`org.postgresql:postgresql:42.7.4`) and embedded H2 (`com.h2database:h2:2.3.232`)
- **Documents**: OpenPDF (`com.github.librepdf:openpdf:2.0.3`)
- **Testing**: JUnit 5 (`org.junit.jupiter:junit-jupiter:5.11.3`), 81 tests across 22 suites verified passing

See [docs/ARCHITECTURE_DIAGRAMS.md](docs/ARCHITECTURE_DIAGRAMS.md) and [docs/VIVA_AND_RUBRIC_MAP.md](docs/VIVA_AND_RUBRIC_MAP.md) for system diagrams, ER schema, and architectural mapping.

---

## Quick Start

### 1. Run Offline with Embedded H2 (`MODE=PostgreSQL`)
Zero external credentials are required for local offline evaluation:
```powershell
.\gradlew.bat run --args="--offline"
```

Optional CLI flags:
- `--offline` : Force embedded H2 `MODE=PostgreSQL` (`data/meridian-placement-eval`)
- `--mode=student` or `--mode=admin` : Open directly into Demo Student or Demo Evaluator mode
- `--seed-demo` : Ensure seeded demo catalog is active
- `--batch=CS-2026` : Pre-filter leaderboard / cohort views to a specific batch

### 2. Connect to Live Supabase PostgreSQL
1. Run [db/setup_supabase.sql](db/setup_supabase.sql) once in your Supabase SQL Editor (idempotent DDL + seed catalog).
2. Copy `.env.example` to `.env` and configure your credentials:
```dotenv
PLACEMENTEVAL_MODE=postgres
SUPABASE_DB_URL=jdbc:postgresql://db.<project-ref>.supabase.co:5432/postgres?sslmode=require
SUPABASE_DB_USER=postgres
SUPABASE_DB_PASSWORD=<your-supabase-db-password>
```
3. Launch the application:
```powershell
.\gradlew.bat run
```

### 3. Demo Credentials
- **Demo Candidate**: `aarav.sharma@meridian.edu` (or `CS2026-001`) / `Student@2026`
- **Demo Evaluator**: `evaluator@meridian.edu` (or `ADMIN-001`) / `Evaluator@2026`

---

## Verification & Packaging Commands

```powershell
# Run full JUnit 5 test suite (81 tests across 22 suites)
.\gradlew.bat test

# Assemble standalone distribution archive
.\gradlew.bat packageDist
```

---

## License

MIT. See [LICENSE](LICENSE).
