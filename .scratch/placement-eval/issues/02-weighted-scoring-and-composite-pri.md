# Ticket 02: Weighted Scoring Engine, Topic Weakness Analyzer & Composite PRI

- **Status**: `blocked`
- **Triage Label**: `domain-core`
- **Blocked by**: `01`

## Allowed Files
- `src/main/java/com/agrelius/placementeval/scoring/**`
- `src/test/java/com/agrelius/placementeval/scoring/**`

## Java Rubric Coverage
- **Unit 1**: `final class PlacementReadinessReport`, method overloading, immutable value returns.
- **Unit 2**: Dynamic method dispatch calling `question.evaluate(response)` uniformly across all 7 question subclasses.
- **Unit 3**: Validation throwing `InvalidRubricWeightException` and `PortfolioValidationException`.
- **Unit 5**: `HashMap<TopicDomain, TopicMetric>`, `HashSet<String>` (unique mastered tech stacks), `PriorityQueue<RemediationAction>` (sorted by largest deficit), `LinkedList<ReviewEntry>`, and explicit `Iterator` in `SolutionReviewFilter`.

## Acceptance Criteria
1. Implement `WeightedScoringEngine` evaluating any list of `AssessmentQuestion` + `AttemptResponse` using difficulty multipliers (`EASY=1.0`, `MEDIUM=1.25`, `HARD=1.5`), per-option partial weights, and objective negative penalties, clamped cleanly to `[0, 100]` test percentage.
2. Implement 5-axis personality/behavioral trait aggregation across `PersonalityTraitQuestion`, `LikertAgreementQuestion`, and `BehavioralScenarioQuestion`.
3. Implement `TopicWeaknessAnalyzer` classifying each `TopicDomain` into `Strength` (>= 75%), `Developing` (50% to 74.99%), and `Weakness` (< 50%), and generating a `PriorityQueue`-ordered remediation plan.
4. Implement `PortfolioEvaluator` computing `portfolioScorePct` (`0..100`) from project complexity, repo/live-demo proof completeness, tech-stack breadth, and evaluator verification bonus.
5. Implement `CompositePriCalculator` combining `testScorePct` and `portfolioScorePct` via blueprint pillar weights into `final class PlacementReadinessReport` with `ReadinessBand` (`ELITE_READY`, `PLACEMENT_READY`, `DEVELOPING`, `NEEDS_INTERVENTION`).
6. Implement `SolutionReviewFilter` using an explicit `Iterator` to filter review entries by `ALL`, `INCORRECT`, `FLAGGED`, or `WEAK_TOPICS`.

## Verification Command
```powershell
.\gradlew.bat test --tests "com.agrelius.placementeval.scoring.*"
```
