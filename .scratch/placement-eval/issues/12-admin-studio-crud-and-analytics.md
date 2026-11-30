# Ticket 12: Admin Studio: Question Bank, Blueprints, Cutoffs & Cohort Analytics

- **Status**: `blocked`
- **Triage Label**: `ui-craft`
- **Blocked by**: `06, 09, 10`

## Allowed Files
- `src/main/java/com/agrelius/placementeval/ui/admin/**`
- `src/test/java/com/agrelius/placementeval/ui/admin/**`

## Java Rubric Coverage
- **JavaFX GUI (6/6)**: Multi-tab Admin Studio with CRUD tables, dynamic option editors for all 7 question types, live validation, and cohort analytics chart/heatmap.
- **JDBC & Database (6/6)**: Full Admin CRUD persisted to JDBC + Cohort Weakness Heatmap SQL aggregation.

## Acceptance Criteria
1. Enforce Evaluator role guard (`SessionContext.requireEvaluator()`) before opening `AdminStudioView`.
2. Implement 5 sub-tabs in `AdminStudioView` using `GooeyTabStrip`:
   - **Question Bank**: Create, edit, toggle active, and delete questions across all 7 types, with weights, negative penalties, options, trait axes, and explanations.
   - **Assessment Blueprints**: Configure title, duration, test vs portfolio weight split (must sum to 100%), passing PRI, and ordered question assignment.
   - **Company Cutoffs**: Manage companies, roles, min PRI, min CGPA, required tech stack, and per-topic cutoffs.
   - **Portfolio Verifier**: Inspect Candidate portfolio artifacts with repo/demo proof links and toggle `verified_by_admin`.
   - **Cohort Analytics**: Display batch-wide average PRI, Readiness Band distribution, and Topic Weakness Heatmap table/bars from SQL aggregation.
3. Write tests verifying Admin role guard and CRUD persistence roundtrips through `PlacementRepository`.

## Verification Command
```powershell
.\gradlew.bat test --tests "com.agrelius.placementeval.ui.admin.*"
```
