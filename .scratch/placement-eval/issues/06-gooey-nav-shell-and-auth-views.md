# Ticket 06: Gooey Liquid Navigation Rail, App Shell & Auth Views

- **Status**: `blocked`
- **Triage Label**: `ui-craft`
- **Blocked by**: `04, 05`

## Allowed Files
- `src/main/java/com/agrelius/placementeval/ui/shell/**`
- `src/main/java/com/agrelius/placementeval/ui/auth/**`
- `src/main/java/com/agrelius/placementeval/MainApp.java`
- `src/test/java/com/agrelius/placementeval/ui/shell/**`

## Java Rubric Coverage
- **JavaFX GUI (6/6)**: Intuitive desktop navigation, responsive forms, field validation, visual feedback, spring-driven modal & nav transitions.

## Acceptance Criteria
1. Implement `GooeyCapsuleModel` (pure testable dual-spring + analytic 2D metaball iso-surface field `F(x, y) >= T`) and JavaFX `GooeyNavRail` / `GooeyTabStrip` rendering the viscous copper-glass liquid bridge on hover and click.
2. Implement `AppShell` hosting the `AmbientObsidianBackdrop`, `GooeyNavRail` inside `RefractiveGlassPane`, 5-state content container (Loading, Empty, Error-Retry, Populated, Offline), and live DB mode indicator badge (`Supabase PostgreSQL` vs `H2 Offline`).
3. Implement `LoginRegisterView` styled in Obsidian Copper with form validation, inline error feedback, Candidate registration flow, and 1-click **Demo Student** / **Demo Evaluator** buttons.
4. Wire `MainApp` (launching the JavaFX desktop application cleanly with `CliArguments` support for `--offline`, `--mode=admin`, `--seed-demo`).
5. Add unit tests for `GooeyCapsuleModel` metaball field symmetry and spring target tracking.

## Verification Command
```powershell
.\gradlew.bat test --tests "com.agrelius.placementeval.ui.shell.*"
```
