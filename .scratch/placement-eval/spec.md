# Meridian Placement Eval - Technical Specification

## Problem Statement

Final-year engineering candidates preparing for campus and off-campus placements lack a single calibrated evaluation tool that measures both timed technical/behavioral readiness and real proof-of-work portfolios against transparent company role cutoffs. Existing quiz tools rely on unweighted MCQ counts, omit topic-level weakness diagnostics, ignore real GitHub/project artifacts, and fail to provide standardized downloadable reports or evaluator cohort analytics.

## Solution

**Meridian Placement Eval** (`com.agrelius.placementeval`) is a standalone Java 21 + JavaFX desktop application backed by Supabase PostgreSQL via raw JDBC (with a zero-credential H2 `MODE=PostgreSQL` offline adapter). It combines:
1. A timed multi-format assessment engine (7 polymorphic question types) with weighted rubrics, negative marking, partial option credits, and a dynamic Emerald/Amber/Crimson countdown header with synchronized auto-submission.
2. A composite Placement Readiness Index (PRI) unifying weighted test accuracy with a verified Portfolio Proof-of-Work evaluator.
3. Instant diagnostic scorecards separating topics into Strengths, Developing, and Weaknesses, interactive Solution Review filtering, SQL-backed company cutoff matching (Eligible Now, Within Reach, Target Roadmap), and a batch leaderboard.
4. Multi-page OpenPDF reports plus HTML/CSV exports over explicit buffered Java byte streams, alongside a full Admin Studio for Evaluator CRUD and cohort weakness heatmaps.
5. An Obsidian Copper Atelier desktop interface built with pure Java `PixelBuffer<IntBuffer>` Snell refractive glass, RK4 spring physics, and a gooey metaball liquid navigation rail.

## User Stories

1. **Candidate Authentication & Demo Presets**: As a Candidate or Evaluator, I can register, sign in with PBKDF2-HMAC-SHA256 verified credentials, or click 1-click Demo Student / Demo Evaluator presets (or launch via `--mode=admin` / `--offline` CLI flags) so I can evaluate the system immediately.
2. **Timed 7-Format Assessment Arena**: As a Candidate, I can start a published Assessment Blueprint and answer Fill-in-the-Blank, Multiple Choice, True/False, Agree/Disagree Likert, Personality Trait, Behavioral Scenario, and Tech Stack Case questions with a question backtrack stack, flag-for-review toggle, background autosave, and a live countdown header that shifts Emerald (> 5:00) -> Amber (<= 5:00) -> Crimson (<= 1:00) and auto-submits at `00:00`.
3. **Instant Scorecard & Topic Weakness Diagnostics**: As a Candidate, immediately upon submission I see my weighted Test Score %, Portfolio Score %, Composite PRI, Readiness Band, and per-topic breakdown separated cleanly into Strengths (>= 75%), Developing (50% to 74.99%), and Weaknesses (< 50%), plus a prioritized remediation roadmap.
4. **Solution Review Mode**: As a Candidate, I can open Solution Review after submission and filter items (All, Incorrect, Flagged, Strengths/Weaknesses) via an explicit iterator filter to compare my answer, the optimal answer, earned-vs-max weight, and the detailed rationale.
5. **Portfolio Proof-of-Work Hub**: As a Candidate, I can add, edit, and delete Portfolio Artifacts with project type, tech stack, repository URL, live demo URL, proof evidence, and complexity rating, and immediately see my Portfolio Score and Composite PRI recalculate.
6. **Company Cutoff Matcher & Batch Leaderboard**: As a Candidate, I can see real SQL-matched company roles separated into Eligible Now, Within Reach (topic/PRI deficit <= 15%), and Target Roadmap with exact per-topic gap deltas and recommended courses, plus my live batch rank on the leaderboard.
7. **Standardized Downloadable Reports & Attempt History**: As a Candidate, I can view my chronological Attempt History (`TreeMap`) and export standardized multi-page PDF reports (OpenPDF) and HTML/CSV summaries via buffered byte streams, plus restore offline attempt snapshots.
8. **Evaluator Admin Studio**: As an Evaluator, I can create/edit/delete questions across all 7 types and weights, configure Assessment Blueprints, manage Company Roles and per-topic cutoffs, verify Candidate Portfolio Artifacts, and inspect the batch-wide Cohort Weakness Heatmap.

## Implementation Decisions

- **Java 21 + JavaFX 21 via Standard Gradle 9.4.1**: Use `java` and `application` plugins with OS-classified OpenJFX 21 dependencies on Maven Central (see ADR 0001).
- **Pure Domain & Scoring Seams**: Keep `domain` and `scoring` strictly decoupled from `javafx.*` and `java.sql.*` (see ADR 0003).
- **Raw JDBC Repository Seam**: Use `PlacementRepository` backed by `JdbcPlacementRepository` with parameterized `PreparedStatement`, explicit transactions, and shared PostgreSQL/H2-compatible migrations `V001` and `V002` (see ADR 0002).
- **Obsidian Copper Craft**: Enforce `#070709`/`#0E0E12`/`#15151B`/`#1D1C24` obsidian surfaces, `#D98A4E` burnished copper, `#F4EFE6` warm ivory, bundled `Fraunces`/`Manrope`/`JetBrains Mono` fonts, `SVGPath` icons, RK4 springs, and `PixelBuffer` Snell glass.

## Testing Decisions

- Red-green-refactor JUnit 5 TDD for every ticket (`01` through `14`).
- Pure in-memory unit tests for polymorphic grading, weighted scoring, PRI math, exceptions, generics, RK4 stability, and SDF glass normal math.
- H2 `MODE=PostgreSQL` integration tests for all SQL migrations, CRUD operations, transaction rollbacks, leaderboard queries, and company cutoff gap calculations.
- Thread lifecycle and byte-stream export assertions (`%PDF-` header validation, HTML/CSV sections, `CountdownTimerThread` `isAlive()`/`join()` teardown).
- Live Windows desktop launch and visual verification across all screens and timer states in Ticket 14.

## Out of Scope

- Web/browser deployment or Spring Boot server hosting (desktop JavaFX + direct JDBC architecture only).
- Real third-party OAuth or external GitHub API scraping (URL validation and proof checks operate cleanly offline/locally).
- Live video proctoring or webcam monitoring.
