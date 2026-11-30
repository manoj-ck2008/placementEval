# Ticket 08: Instant Scorecard, Topic Metrics & Solution Review Mode

- **Status**: `blocked`
- **Triage Label**: `ui-craft`
- **Blocked by**: `02, 07`

## Allowed Files
- `src/main/java/com/agrelius/placementeval/ui/analytics/**`
- `src/test/java/com/agrelius/placementeval/ui/analytics/**`

## Java Rubric Coverage
- **Unit 5**: Displaying `HashMap<TopicDomain, TopicMetric>`, `PriorityQueue` remediation items, and `SolutionReviewFilter` explicit `Iterator` traversal.
- **JavaFX GUI (6/6)**: Fraunces hero PRI dial, tabular telemetry, separated Strengths / Developing / Weaknesses views, and interactive solution review filters.

## Acceptance Criteria
1. Implement `ScorecardView` displaying the Candidate's `PlacementReadinessReport`: Hero `Fraunces` Composite PRI dial inside `RefractiveGlassPane`, Readiness Band badge, Test Score vs Portfolio Score pillar breakdown, and 5-axis Personality/Behavioral trait profile bars.
2. Implement `TopicMetricsView` cleanly separating Topic Metrics into three distinct Obsidian Copper panels: **Strengths** (`>= 75%`, Emerald), **Developing** (`50% to 74.99%`, Amber), and **Weaknesses** (`< 50%`, Crimson), plus the prioritized study remediation queue.
3. Implement `SolutionReviewView` powered by `SolutionReviewFilter` (`GooeyTabStrip` filter pills: All, Incorrect, Flagged, Weak Topics) showing prompt, candidate response, optimal answer, earned/max weight, and full rationale.
4. Wire automatic transition from `AssessmentArenaView` submission directly into `ScorecardView`.

## Verification Command
```powershell
.\gradlew.bat test --tests "com.agrelius.placementeval.ui.analytics.*"
```
