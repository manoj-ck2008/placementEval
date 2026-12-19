# OOP Assessment & Minimalistic UI Refinement Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a 25-question `26CS3PCOOP` Object-Oriented Programming in Java assessment blueprint via `V003` migration and refine the entire JavaFX UI/UX into a clean, high-contrast minimalistic Obsidian Copper aesthetic with subtle shadows, tactile spring feel, and zero glowing circles or heavy gradients.

**Architecture:** Seed the new OOP questions and blueprint idempotently via `V003__oop_syllabus_assessment.sql` (plus `SchemaMigrationRunner` and `db/setup_supabase.sql`) under `CORE_JAVA` so existing company cutoffs and cohort analytics work immediately. Refine `AmbientObsidianBackdrop`, `GooeyMetaballLayer`, `GooeyNavRail`, `GooeyTabStrip`, `RefractiveGlassPane`, `obsidian-copper.css`, and view layouts to eliminate radial blobs, metaball circles, bevel halos, and linear gradients while adding crisp contrast, specular hairlines, soft `DropShadow` elevation, and tactile hover/press feedback.

**Tech Stack:** Java 21, JavaFX 21, JDBC (H2 `MODE=PostgreSQL` + PostgreSQL), Gradle 9.4.1, JUnit 5.

**Spec:** [2026-12-18-oop-assessment-and-minimal-ui-design.md](file:///C:/Users/manoj/AgreliusLabs/placementEval/docs/superpowers/specs/2026-12-18-oop-assessment-and-minimal-ui-design.md)

## Global Constraints
- Keep canonical `ObsidianCopperTokens` hex constants unchanged (`ObsidianCopperThemeTest` invariants).
- Preserve `CONTEXT.md` domain vocabulary and zero em-dashes (`\u2014`) across all Java, SQL, CSS, and markdown files.
- Keep existing public APIs intact so zero unrelated domain/service tests break.
- Keep changes uncommitted in the working tree (local checkpoint `checkpoint/pre-oop-ui-2026-12-18` and H2 backup already saved; do not push or alter unrelated files).

## Review Focus
- Existing local H2 database (`data/meridian-placement-eval.mv.db`) that already ran `V001` and `V002` must cleanly apply `V003` on startup without duplicate key errors or losing existing attempts.
- `FILL_IN_BLANK` and `MULTIPLE_CHOICE` OOP questions must grade cleanly through `WeightedScoringEngine` and `AssessmentExecutionService`, including negative marking and `StringNormalizer` matching.
- `AmbientObsidianBackdrop`, `GooeyMetaballLayer`, and `RefractiveGlassPane` must still operate cleanly headless (`Platform.isFxApplicationThread() == false` or `reducedMotion == true`) with premultiplied ARGB invariants (`R, G, B <= A`).
- High-contrast text and subtle shadows must remain legible and non-clipping at both `1140x740` (minimum stage size) and `1380x880` (default stage size) across Candidate and Evaluator modes.
- Zero `javac -Xlint:unchecked` warnings and zero em-dashes across `src/` and `db/`.

---

### Task 1: Add `V003` OOP Syllabus Assessment Migration (`26CS3PCOOP`)

**Files:**
- Create: `src/main/resources/db/migrations/V003__oop_syllabus_assessment.sql`
- Modify: `src/main/java/com/agrelius/placementeval/persistence/SchemaMigrationRunner.java`
- Modify: `db/setup_supabase.sql`
- Test: `src/test/java/com/agrelius/placementeval/BootstrapSmokeTest.java`
- Test: `src/test/java/com/agrelius/placementeval/persistence/DatabaseConfigAndMigrationTest.java`
- Test: `src/test/java/com/agrelius/placementeval/service/ServiceOrchestrationIntegrationTest.java`

**Interfaces:**
- Produces: Blueprint UUID `40000000-0000-4000-8000-000000000003` (`Java OOP Mastery Assessment (26CS3PCOOP)`) with 25 ordered questions (`20000000-0000-4000-8000-000000000101` .. `125`) and options (`30000000-0000-4000-8000-000000000201`+).

- [ ] **Step 1: Write failing assertions for V003 counts and OOP blueprint loading**
  Update `BootstrapSmokeTest.sqlMigrationsExecuteCleanlyInH2PostgresMode()` and `DatabaseConfigAndMigrationTest.schemaMigrationRunnerAppliesV001AndV002IdempotentlyAndUsesDatabaseMetaData()` to execute/expect `V003` (`61` questions, `3` blueprints, `3` schema_migrations), and add a test in `ServiceOrchestrationIntegrationTest` loading `40000000-0000-4000-8000-000000000003` (25 ordered questions covering all 5 `Unit 1`..`Unit 5` tags) and submitting an attempt through `AssessmentExecutionService`.

- [ ] **Step 2: Run targeted tests to verify RED**
  Run: `.\gradlew.bat test --tests "*BootstrapSmokeTest" --tests "*DatabaseConfigAndMigrationTest" --tests "*ServiceOrchestrationIntegrationTest"`
  Expected: FAIL because `V003__oop_syllabus_assessment.sql` does not exist yet.

- [ ] **Step 3: Create `V003__oop_syllabus_assessment.sql`, register in `SchemaMigrationRunner`, and mirror in `db/setup_supabase.sql`**
  Write 25 questions (5 per unit of `26CS3PCOOP` + `26CS3PLOPL`) across `MULTIPLE_CHOICE`, `TRUE_FALSE`, `FILL_IN_BLANK`, and `TECH_STACK_CASE`, link them to blueprint `40000000-0000-4000-8000-000000000003` (`1800s`, `70.00%` test, `30.00%` portfolio, `65.00` passing PRI), register `V003` in `SchemaMigrationRunner.MIGRATIONS`, and append idempotently (`ON CONFLICT DO NOTHING`) to `db/setup_supabase.sql`.

- [ ] **Step 4: Run targeted tests to verify GREEN**
  Run: `.\gradlew.bat test --tests "*BootstrapSmokeTest" --tests "*DatabaseConfigAndMigrationTest" --tests "*ServiceOrchestrationIntegrationTest"`
  Expected: PASS.

---

### Task 2: Remove Glowing Circles, Metaball Blobs & Bevel Gradients (`Backdrop`, `Nav`, `Glass`, `CSS`)

**Files:**
- Modify: `src/main/java/com/agrelius/placementeval/ui/shader/AmbientObsidianBackdrop.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/nav/GooeyMetaballLayer.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/nav/GooeyNavRail.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/nav/GooeyTabStrip.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/shader/RefractiveGlassPane.java`
- Modify: `src/main/resources/styles/obsidian-copper.css`
- Test: `src/test/java/com/agrelius/placementeval/ui/shader/RefractiveGlassMathTest.java`
- Test: `src/test/java/com/agrelius/placementeval/ui/nav/GooeyNavigationTest.java`
- Test: `src/test/java/com/agrelius/placementeval/ui/theme/ObsidianCopperThemeTest.java`

**Interfaces:**
- Preserves: `AmbientObsidianBackdrop(sampleNormalizedArgb, renderAtTime, start, stop, setReducedMotion)`, `RefractiveGlassPane(setContent, pixelAt, renderFrame, setReducedMotion, start, stop, dispose)`, `GooeyNavRail`, and `GooeyTabStrip` public contracts.

- [ ] **Step 1: Add/verify unit test assertions for flat clean rendering without radial blobs or gradient CSS**
  In `RefractiveGlassMathTest`, assert `AmbientObsidianBackdrop` renders uniform `#070709` across corners/center (no bright spotlight circle blobs) and `RefractiveGlassPane` renders crisp premultiplied flat surface pixels with transparent corners (`pixelAt(0,0) == 0`). In `ObsidianCopperThemeTest`, assert `obsidian-copper.css` contains zero `linear-gradient` or `radial-gradient` declarations and keeps required classes.

- [ ] **Step 2: Run targeted UI foundation tests to verify RED**
  Run: `.\gradlew.bat test --tests "*RefractiveGlassMathTest" --tests "*ObsidianCopperThemeTest" --tests "*GooeyNavigationTest"`
  Expected: FAIL on uniform backdrop and gradient-free CSS assertions.

- [ ] **Step 3: Implement clean flat surfaces, subtle elevation shadows, and crisp sliding nav/tab indicators**
  - `AmbientObsidianBackdrop`: Render calm uniform `#070709` canvas (`renderAtTime` fills cleanly with zero radial glow circles or diagonal stripes).
  - `GooeyMetaballLayer`: Replace circular metaball potential field rendering with a crisp anti-aliased sliding rounded rectangle (`#1D1C24` fill + `1px` `rgba(240, 176, 123, 0.25)` border + sharp `3px` `#D98A4E` copper left bar for vertical rail or `2px` `#D98A4E` bottom indicator for horizontal tab strip), interpolated cleanly between `leadingPosition` and `trailingPosition` from `GooeyCapsuleModel`.
  - `GooeyNavRail` & `GooeyTabStrip`: Remove stacked active-row background/border box so the single crisp sliding pill handles active state cleanly; tighten rail width (`240px`) and item contrast (`#F4EFE6` active, `#B4ACA0` inactive, `#D98A4E` icon tint).
  - `RefractiveGlassPane`: Replace lens magnification, RGB dispersion, and pointer Fresnel glow loops with a crisp flat `#15151B` rounded panel, top `1px` subtle specular edge (`rgba(244, 239, 230, 0.08)`), `1px` clean border (`rgba(168, 160, 149, 0.20)`), and subtle JavaFX `DropShadow` elevation (`rgba(0, 0, 0, 0.48)`).
  - `obsidian-copper.css`: Remove `linear-gradient(...)` from `.copper-button` / `.copper-button:hover`; use crisp flat `#D98A4E` / `#E59C64` / `#8E5327` fills with subtle `dropshadow(...)`, raise `.ui-muted` contrast slightly (`#B2AAA0`), add clean card elevation shadows on `.obsidian-card` / `.obsidian-card-elevated`, and refine table/input contrast.

- [ ] **Step 4: Run targeted UI foundation tests to verify GREEN**
  Run: `.\gradlew.bat test --tests "*RefractiveGlassMathTest" --tests "*ObsidianCopperThemeTest" --tests "*GooeyNavigationTest"`
  Expected: PASS.

---

### Task 3: All-Screen UX, Contrast, Shadow & Tactile Polish

**Files:**
- Modify: `src/main/java/com/agrelius/placementeval/ui/components/TactileCopperButton.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/components/MetricGaugeCard.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/shell/AppShell.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/auth/LoginRegisterView.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/dashboard/DashboardOverviewView.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/arena/AssessmentArenaView.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/arena/DynamicCountdownHeader.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/scorecard/ScorecardView.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/scorecard/TopicMetricsView.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/review/SolutionReviewView.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/companies/CompanyMatcherView.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/portfolio/PortfolioHubView.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/leaderboard/BatchLeaderboardView.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/history/AttemptHistoryView.java`
- Modify: `src/main/java/com/agrelius/placementeval/ui/admin/AdminStudioView.java`

- [ ] **Step 1: Refine tactile feel, hover elevation, and layout clarity across components and views**
  - `TactileCopperButton`: Add subtle hover `DropShadow` lift when hovered (respecting `reducedMotion`) while keeping RK4 spring `0.97` press / `1.015` hover scale.
  - `MetricGaugeCard`: Add crisp track contrast (`#0E0E12` track with subtle border) and higher-contrast labels.
  - `AppShell` & `LoginRegisterView`: Streamline top bar height/padding and hero highlights (clean icon alignment without heavy boxed badges), ensure `AppShell` top bar feels calm and grounded.
  - `AssessmentArenaView` & `DynamicCountdownHeader`: Highlight `Java OOP Mastery Assessment (26CS3PCOOP)` cleanly in the blueprint picker, add subtle hover feedback on option cards and palette buttons, and keep `DynamicCountdownHeader` clean and legible.
  - `DashboardOverviewView`, `ScorecardView`, `TopicMetricsView`, `SolutionReviewView`, `CompanyMatcherView`, `PortfolioHubView`, `BatchLeaderboardView`, `AttemptHistoryView`, `AdminStudioView`: Standardize padding, subtle contrast borders, and clean visual hierarchy.

- [ ] **Step 2: Run UI view & component tests**
  Run: `.\gradlew.bat test --tests "*UiComponentsTest" --tests "*AppShellAndMainAppTest" --tests "*ArenaAndScorecardViewModelTest" --tests "*CareerAndReportViewsModelTest" --tests "*AdminStudioAndAuthViewsTest"`
  Expected: PASS.

---

### Task 4: Full Verification, Offscreen Visual Render Inspection & Final Review

**Files:**
- Test/Verify: Full Gradle test suite, `javac -Xlint:unchecked`, distribution build, offscreen JavaFX visual screenshot capture across views at `1380x880` and `1140x740`, and zero-em-dash scan.

- [ ] **Step 1: Run full Gradle test suite + installDist**
  Run: `.\gradlew.bat test --rerun-tasks installDist`
  Expected: `BUILD SUCCESSFUL`, 0 failures, 0 errors, 0 skipped, 0 unchecked compiler warnings.

- [ ] **Step 2: Render and visually inspect live JavaFX screens (Auth, Dashboard, Assessment Arena with new OOP Assessment, Scorecard, Admin Studio)**
  Write a temporary scratch render check or run JavaFX snapshot capture into `scratch/renders/` at `1380x880` and `1140x740`, then inspect every rendered PNG via `read_file` to confirm zero weird circles, zero weird gradients, strong contrast/shadows/feel, and zero clipping/overlap.

- [ ] **Step 3: Check zero em-dashes and update Memory Knowledge Graph + `scratch/session_notes.md`**
  Verify zero `\u2014` in `src/` and `db/`, update `placementEval` in `memory` MCP and `scratch/session_notes.md`, and run a fresh whole-worktree code review subagent before reporting final verified results.
