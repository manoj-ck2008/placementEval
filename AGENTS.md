# AGENTS.md - Meridian Placement Eval Constitution

This repository houses **Meridian Placement Eval** (`com.agrelius.placementeval`), a standalone Java 21 + JavaFX desktop application backed by Supabase PostgreSQL via raw JDBC (with an embedded H2 `MODE=PostgreSQL` offline/test adapter).

## Architecture Invariants

1. **Deep-Module Seams**: Keep public interfaces narrow and hide implementation complexity behind clean package seams:
   - `com.agrelius.placementeval.domain`: Polymorphic `AssessmentQuestion` hierarchy (7 concrete types), `WeightedGradable` (`default`, `static`, `private` interface methods), `QuestionNavigationStack`, `StringNormalizer`, generic `Result<T, E>` & `Pair<K, V>`, and custom checked/unchecked exceptions.
   - `com.agrelius.placementeval.scoring`: Weighted evaluation, topic Strengths/Developing/Weaknesses bucketing, `PriorityQueue` study remediation roadmap, `PortfolioEvaluator`, and `final class PlacementReadinessReport`.
   - `com.agrelius.placementeval.persistence`: `PlacementRepository` interface seam with `JdbcPlacementRepository` supporting both Supabase PostgreSQL (`sslmode=require`) and H2 `MODE=PostgreSQL` via explicit `PreparedStatement` SQL and JDBC transactions (`setAutoCommit(false)` / `commit()` / `rollback()`).
   - `com.agrelius.placementeval.concurrency`: `CountdownTimerThread` and `AutosaveSyncThread` using `synchronized` state guards, thread priorities, `isAlive()`, and `join()` clean shutdown.
   - `com.agrelius.placementeval.io`: `ReportExporter` seam with `BufferedOutputStream`/`FileOutputStream` & `BufferedInputStream`/`FileInputStream` binary pipelines for OpenPDF reports, HTML/CSV exports, and offline attempt snapshots.
   - `com.agrelius.placementeval.ui.physics`: RK4 damped harmonic oscillator (`SpringPhysicsEngine`) and dual-spring `GooeyCapsuleModel` analytic metaball iso-surface physics.
   - `com.agrelius.placementeval.ui.shader`: Pure Java 21 + JavaFX `PixelBuffer<IntBuffer>` Snell 3-tap RGB chromatic dispersion glass (`RefractiveGlassPane`) and `AmbientObsidianBackdrop`.
2. **Database Discipline**: Never bypass `PlacementRepository` from UI controllers. Use parameterized `PreparedStatement` queries only. Keep `V001__initial_schema.sql` and `V002__seed_catalog.sql` compatible with both PostgreSQL 15+ and H2 `MODE=PostgreSQL`.
3. **Typography & Em-Dash Ban**: Never use em-dashes in documentation, UI labels, SQL seed text, or code strings. Use hyphens (`-`), colons (`:`), or commas instead.

## Obsidian Copper Atelier Anti-Slop Rules

- **Strict Palette**: Pitch charcoal-obsidian (`#070709`, `#0E0E12`, `#15151B`, `#1D1C24`), burnished copper (`#D98A4E`), copper highlight (`#F0B07B`), patina bronze (`#8E5327`), warm ivory (`#F4EFE6`), warm stone (`#A8A095`), emerald safe (`#3DD68C`), amber warn (`#F2B84B`), crimson alert (`#FF5D73`).
- **Forbidden Visuals**: Zero violet-magenta-cyan AI gradients, zero Unicode emojis as UI icons (use custom `SVGPath` glyphs in `VectorIcons`), zero redundant decorative badges, zero stacked blur stalls inside scrolling tables.
- **Physics & Concentricity**: Interactive transitions must use `SpringPhysicsEngine` (never linear/logarithmic interpolators for interactive movement). Nested radii must satisfy `innerRadius = Math.max(0.0, outerRadius - padding)` via `ConcentricRadius`.
- **Fonts**: Use bundled `Fraunces` (display), `Manrope` (interface), and `JetBrains Mono` (tabular timers, scores, roll numbers, code).

## Hydrogen Small-Model Execution Protocol

1. **Read-Before-Write**: Before editing any file, read `CONTEXT.md`, `SCRATCHPAD.md`, the active ticket under `.scratch/placement-eval/issues/`, and all target files in `Allowed Files`.
2. **Allowed Files Scope**: Only create or modify files listed in the active ticket's `Allowed Files` section (plus updating the ticket's own status and `SCRATCHPAD.md` when completing).
3. **Zero-Stub Gate**: Never leave `TODO`, `FIXME`, `UnsupportedOperationException("Not implemented")`, or placeholder UI screens. Every method in a ticket slice must be wired and tested.
4. **Red-Green-Refactor TDD**: Write JUnit 5 tests covering the ticket's acceptance criteria first, verify failure, implement production code cleanly, and verify `./gradlew.bat test` passes 100%.
5. **3-Strike Escalation**: If a build or test failure persists across 3 focused fix attempts, stop, document the exact error and hypothesis in `SCRATCHPAD.md`, and escalate to the coordinator.

## Agent skills

- Read `docs/agents/issue-tracker.md` for local markdown ticket conventions under `.scratch/placement-eval/issues/`.
- Read `docs/agents/domain.md` for canonical terminology and `CONTEXT.md` usage rules.
- Read `docs/agents/triage-labels.md` for ticket role labels and workflow state transitions.
- Read `docs/adr/` for architectural decisions that govern UI, JDBC persistence, and scoring design.
