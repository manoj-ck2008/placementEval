# ADR 0003: Polymorphic Weighted Assessment Model and Composite PRI Scoring

## Status
Accepted

## Context
Technical and behavioral placement preparation requires evaluating diverse question formats (objective coding/CS facts, Likert agreements, personality traits, situational judgment, and tech-stack architecture cases) alongside real student proof-of-work portfolios. Academic evaluation also requires clean demonstration of OOP inheritance, dynamic method dispatch, interface default/static/private methods, custom exceptions, collections, and generics.

## Decision
1. **Polymorphic Question Hierarchy**: Model `abstract class AssessmentQuestion` implementing `WeightedGradable` with two intermediate branches:
   - `ObjectiveQuestion` -> `MultipleChoiceQuestion`, `TrueFalseQuestion`, `FillInBlankQuestion` (supports fuzzy `StringNormalizer` matching and negative penalty on wrong answers).
   - `RubricQuestion` -> `LikertAgreementQuestion`, `PersonalityTraitQuestion`, `BehavioralScenarioQuestion`, `TechStackCaseQuestion` (supports per-option partial weights and 5-axis behavioral trait vectors).
   Grading happens through dynamic method dispatch (`question.evaluate(response)`), with `final` invariants preventing rubric tampering.
2. **Composite Placement Readiness Index (PRI)**:
   - Compute `testScorePct` from weighted earned points divided by maximum possible weighted points across all questions in the `AssessmentBlueprint` (clamped to `[0, 100]`).
   - Compute `portfolioScorePct` via `PortfolioEvaluator` from project complexity, proof artifact completeness (repository URL, live demo URL, proof notes), tech-stack alignment, and evaluator verification bonus.
   - Combine via blueprint weights: `compositePri = (testScorePct * testWeightPct / 100.0) + (portfolioScorePct * portfolioWeightPct / 100.0)`, defaulting to `70%` test + `30%` portfolio.
   - Classify into `ReadinessBand`: `ELITE_READY` (>= 85), `PLACEMENT_READY` (70 to 84.99), `DEVELOPING` (50 to 69.99), `NEEDS_INTERVENTION` (< 50).
3. **Topic Diagnostics & Remediation**: Bucket each `TopicDomain` into `Strength` (>= 75%), `Developing` (50% to 74.99%), or `Weakness` (< 50%), and order study actions using a `PriorityQueue` sorted by largest deficit against target company cutoffs.

## Consequences
- Adding new question formats or scoring tweaks stays isolated to `domain` and `scoring` with zero UI or SQL schema redesign.
- Every OOP, generics, collection, and exception-handling rubric requirement is cleanly realized in production code.
