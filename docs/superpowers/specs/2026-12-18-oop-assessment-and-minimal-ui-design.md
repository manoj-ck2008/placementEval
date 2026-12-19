# OOP Syllabus Assessment & Minimalistic UI Refinement Design

## Intent & Why
Meridian Placement Eval currently includes two generic placement assessments and a heavy shader-style UI (`AmbientObsidianBackdrop`, `GooeyMetaballLayer`, `RefractiveGlassPane`) that paints drifting radial glow circles, metaball blobs behind navigation items, bevel gradients, and button gradients. The user wants two targeted improvements without unnecessary complexity:
1. A new **Object-Oriented Programming (OOP) in Java** assessment aligned with their Semester 3 course (`26CS3PCOOP` / `26CS3PLOPL`) in `C:\Users\manoj\OneDrive\Desktop\all resources from classes\3rd sem\oop - java`.
2. A **simple, minimalistic, appropriate UI and UX** across all screens with the distracting circles and gradients removed.

## Goals, Non-Goals, Anti-Goals
- **Goals:**
  - Seed a complete, idempotent 25-question **OOP Java (`26CS3PCOOP`)** assessment blueprint covering Units 1 to 5 (theory + lab concepts) across `V003__oop_syllabus_assessment.sql` and `db/setup_supabase.sql`.
  - Remove all glowing radial circles, metaball droplet blobs, heavy bevel dispersion halos, and button linear gradients across the desktop UI.
  - Refine layout spacing, surface contrast, border restraint, and interactive clarity across all views (`LoginRegisterView`, `AppShell`, `DashboardOverviewView`, `AssessmentArenaView`, `DynamicCountdownHeader`, `ScorecardView`, `SolutionReviewView`, `CompanyMatcherView`, `PortfolioHubView`, `BatchLeaderboardView`, `AttemptHistoryView`, `AdminStudioView`).
  - Keep all JUnit 5 tests green with zero compiler warnings.
- **Non-Goals:**
  - Changing the dark Obsidian Copper color palette into a light theme.
  - Rewriting domain models, JDBC repository interfaces, scoring math, or adding new third-party UI libraries.
  - Altering `V001` table schemas or breaking existing `CORE_JAVA` company cutoff matching.
- **Anti-Goals:**
  - Over-engineering new shader effects, complex custom animations, or breaking public Java class names/methods relied upon by existing tests.

## Constraints
- Java 21 + JavaFX 21 desktop architecture with both H2 (`MODE=PostgreSQL`) and Supabase PostgreSQL support.
- Preserve canonical domain vocabulary from `CONTEXT.md` and zero em-dashes in UI text, code, and docs.
- Existing `data/meridian-placement-eval.mv.db` or Supabase instances that already ran `V001` and `V002` must seamlessly pick up the new OOP assessment via `V003`.

## Approaches Considered
1. **Option A + Option 1 (Chosen):** Add `V003__oop_syllabus_assessment.sql` using `CORE_JAVA` topic domain + unit-tagged `tech_stack` labels, and flatten `AmbientObsidianBackdrop`, `GooeyMetaballLayer`, `RefractiveGlassPane`, and `obsidian-copper.css` into a calm, crisp flat Obsidian Copper UI across all views.
2. **Option B (New `OOP_JAVA` TopicDomain):** Rejected because altering `V001` `CHECK` constraints across H2/Postgres adds migration risk and disconnects OOP scores from existing `CORE_JAVA` company cutoffs.
3. **Option 2 (Light Parchment Redesign) & Option 3 (CSS-Only Tweaks):** Rejected because a full palette flip adds unnecessary churn, while CSS-only tweaks cannot remove Java `PixelBuffer`-drawn blobs and circles.

## Detailed Design

### Part 1: `26CS3PCOOP` Object-Oriented Programming Assessment (`V003`)
- **Migration:** Add `src/main/resources/db/migrations/V003__oop_syllabus_assessment.sql` and register `V003` in `SchemaMigrationRunner`. Also append the same idempotent `INSERT ... ON CONFLICT DO NOTHING` block to `db/setup_supabase.sql`.
- **Blueprint:**
  - ID: `40000000-0000-4000-8000-000000000003`
  - Title: `Java OOP Mastery Assessment (26CS3PCOOP)`
  - Description: `25-item syllabus-aligned evaluation covering Java fundamentals, classes, inheritance, interfaces, packages, exceptions, strings, multithreading, I/O streams, enums, generics, and collections.`
  - Duration: `1800` seconds (30 min)
  - Weight Split: `70.00%` Test / `30.00%` Portfolio (`passing_pri`: `65.00`, `published`: `TRUE`)
- **25 Questions (5 per Syllabus Unit, under `CORE_JAVA`, mixing `MULTIPLE_CHOICE`, `TRUE_FALSE`, `FILL_IN_BLANK`, and `TECH_STACK_CASE`):**
  - **Unit 1 (`Unit 1: Classes & Java Basics`):** Bytecode/JVM & type casting, `this` & constructors, `static` shared counters (Book lab), method overloading & object parameters, `final` & access control.
  - **Unit 2 (`Unit 2: Inheritance & Interfaces`):** Dynamic method dispatch (`EnergySource` / `ParkingCharge` lab), `super` & constructor chaining, `abstract` classes vs interfaces, `default`/`static`/`private` interface methods, packages & cross-package access (`transaction`/`reports` lab).
  - **Unit 3 (`Unit 3: Exceptions & Strings`):** Checked vs unchecked hierarchy & `finally`, multi-catch & nested `try`, custom exception (`SeatAlreadyBookedException` lab) with `throw`/`throws`, `String` immutability & pool vs `new`, email/string extraction & comparison (`substring`, `trim`, `equalsIgnoreCase`, `replace`).
  - **Unit 4 (`Unit 4: Threads, I/O & Enums`):** `Thread` vs `Runnable` & `isAlive()`/`join()`, `synchronized` race condition prevention (`BusReservation` lab) & priorities, `BufferedInputStream`/`BufferedOutputStream` vs byte streams, `enum` (`PASS`/`FAIL`/`ABSENT` lab) behavior, wrapper classes & autoboxing/unboxing caveats.
  - **Unit 5 (`Unit 5: Generics & Collections`):** Generic classes (`PatientRecord<T1, T2>`) & type erasure/two type parameters, `ArrayList` vs `LinkedList` (Bus Route lab), `HashSet` vs `TreeSet` ordering/uniqueness, `HashMap` vs `TreeMap` (College Placement USN lookup lab), `Iterator` safe traversal & removal.
- **Test Updates:** Update exact baseline migration/question/blueprint counts in `BootstrapSmokeTest` and `DatabaseConfigAndMigrationTest` from 36 questions / 2 blueprints / 2 migrations to 61 questions / 3 blueprints / 3 migrations, and verify `V003` questions load and grade end-to-end.

### Part 2: Minimalistic Flat UI & UX Refinement
- **Token & Surface Discipline (`ObsidianCopperTokens`, `obsidian-copper.css`):**
  - Keep canonical tokens (`#070709`, `#0E0E12`, `#15151B`, `#1D1C24`, `#D98A4E`, `#F0B07B`, `#8E5327`, `#F4EFE6`, `#A8A095`, `#3DD68C`, `#F2B84B`, `#FF5D73`).
  - Remove `linear-gradient(...)` from `.copper-button` and `.copper-button:hover`, replacing them with clean flat solid fills (`#D98A4E` resting, `#E39960` hover, `#8E5327` pressed), crisp border definition, and subtle tactile elevation shadow (`dropshadow(gaussian, rgba(0,0,0,0.45), 14, 0.12, 0, 4)`).
  - Increase surface contrast and depth subtly: crisp `1px` borders (`rgba(244, 239, 230, 0.10)` / `rgba(217, 138, 78, 0.24)` on elevated panels), soft obsidian card `DropShadow` elevation (`rgba(0, 0, 0, 0.48)`), higher-contrast readable muted text (`#B4ACA0` / `#A8A095`), and crisp `#D98A4E` focus borders.
- **Eliminate Background Circles & Stripes (`AmbientObsidianBackdrop`):**
  - Replace the 3 drifting Gaussian radial spotlight blobs and diagonal sine-wave contours in `renderAtTime()` with a uniform, calm deep `#070709` obsidian background (preserving `sampleNormalizedArgb()` and `reducedMotion` API cleanly for tests).
- **Eliminate Metaball Circles (`GooeyMetaballLayer`, `GooeyNavRail`, `GooeyTabStrip`):**
  - Replace `GooeyMetaballLayer`'s fuzzy circular droplet rendering with a crisp, minimalistic sliding rounded pill (`#1D1C24` fill with a sharp `3px` `#D98A4E` copper accent bar on the left edge for `GooeyNavRail` or `2px` bottom underline for `GooeyTabStrip`), driven smoothly by the existing `GooeyCapsuleModel` spring positions so motion remains responsive and tactile with zero weird circles.
  - Soften active row/tab CSS so there is no stacked double-pill border glow on top of the sliding indicator, while giving hover/active rows crisp contrast.
- **Refine Card & Shell Surfaces (`RefractiveGlassPane`):**
  - Remove convex lens magnification warping, RGB dispersion edge fringes, and pointer-reactive Fresnel glow rings inside `RefractiveGlassPane`. Render a clean, higher-contrast dark elevated surface (`#15151B`) with a subtle top specular hairline (`rgba(244, 239, 230, 0.08)`), crisp `1px` border (`rgba(168, 160, 149, 0.18)`), and soft JavaFX `DropShadow` elevation, retaining `PixelBuffer` buffer parity and `SdfRefractionKernel` math methods so unit tests and layout bounds continue working cleanly.
- **Tactile Feel, Micro-Feedback & All-Screen UX Polish:**
  - `TactileCopperButton`, `MetricGaugeCard`, `FiveStatePane`, and interactive option/blueprint cards: Keep responsive RK4 spring press/hover scale (`0.97` press, `1.015` hover), smooth progress bar fills, and subtle hover border/shadow lift.
- **All-Screen UX Polish:**
  - `LoginRegisterView`: Cleaner spacing, restrained hero highlights (single-line calm icons without heavy bordered boxes), clear tab switching and form focus flow.
  - `AppShell`: Slimmer top bar (`56px` height feel, crisp `1px` bottom separator instead of floating glass box), clean `240px` left rail with calm brand lockup, less visual noise in top-right controls.
  - `DashboardOverviewView`, `ScorecardView`, `AssessmentArenaView`, `DynamicCountdownHeader`, `SolutionReviewView`, `CompanyMatcherView`, `PortfolioHubView`, `BatchLeaderboardView`, `AttemptHistoryView`, `AdminStudioView`: Standardize card padding (`16-20px`), remove redundant nested borders/heavy copper borders on secondary cards, keep status badges concise and semantic, and ensure scannable hierarchy and comfortable scroll/table density across `1140x740` and `1380x880`.

## Left to the Builder
- Exact wording of the 25 OOP questions and distractors (must strictly match the 5-unit syllabus and include clear explanations).
- Exact pixel padding/spacing adjustments per view so all 11 views render cleanly at both `1140x740` and `1380x880`.
