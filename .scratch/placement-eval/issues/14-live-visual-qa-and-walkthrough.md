# Ticket 14: Live Visual Verification, Anti-Slop Polish & Final Walkthrough

- **Status**: `blocked`
- **Triage Label**: `verification-qa`
- **Blocked by**: `13`

## Allowed Files
- `src/main/java/com/agrelius/placementeval/ui/**`
- `src/main/resources/styles/**`
- `SCRATCHPAD.md`

## Java Rubric Coverage
- Final visual quality gate and end-to-end desktop usability verification.

## Acceptance Criteria
1. Launch the standalone desktop application (`.\gradlew.bat run --args="--offline --seed-demo"`) on Windows and capture live window screenshots across: Login/Register, Dashboard, Assessment Arena (Emerald, Amber, and Crimson timer states), Instant Scorecard & Topic Diagnostics, Solution Review, Company Cutoff Matcher, Portfolio Hub, Batch Leaderboard, Attempt History, and Admin Studio.
2. Visually inspect every captured screenshot to verify Obsidian Copper palette discipline, legible `Fraunces`/`Manrope`/`JetBrains Mono` typography, crisp `RefractiveGlassPane` bevels, smooth `GooeyNavRail` capsule transitions, zero text clipping, and zero AI-slop artifacts.
3. Fix any visual rough edges discovered during inspection and re-run `.\gradlew.bat clean check`.
4. Update `SCRATCHPAD.md` to 100% completion and prepare the final `walkthrough.md` summary with exact observed test results and artifact paths.

## Verification Command
```powershell
.\gradlew.bat clean check
```
