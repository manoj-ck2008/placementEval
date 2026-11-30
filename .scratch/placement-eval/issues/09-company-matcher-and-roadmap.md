# Ticket 09: Placement Cutoffs, Data-Driven Company Matcher & Improvement Roadmap

- **Status**: `blocked`
- **Triage Label**: `persistence-jdbc`
- **Blocked by**: `02, 03, 06`

## Allowed Files
- `src/main/java/com/agrelius/placementeval/matching/**`
- `src/main/java/com/agrelius/placementeval/ui/matcher/**`
- `src/test/java/com/agrelius/placementeval/matching/**`

## Java Rubric Coverage
- **JDBC & Database (6/6)**: Complex SQL joins across `companies`, `company_roles`, `role_topic_cutoffs`, `attempts`, `attempt_topic_metrics`, and `portfolio_projects`.
- **Unit 5**: `TreeSet<CompanyMatch>` sorted by eligibility tier and lowest deficit, `HashSet<String>` tech-stack overlap matching.

## Acceptance Criteria
1. Implement `CompanyCutoffMatcher` combining `PlacementRepository` SQL cutoff data with the Candidate's latest `PlacementReadinessReport`, CGPA, and `PortfolioArtifact` tech stacks.
2. Classify every `CompanyRole` deterministically into **Eligible Now** (all PRI, CGPA, and topic cutoffs met), **Within Reach** (max deficit `<= 15%`), or **Target Roadmap** (deficit `> 15%`), computing exact per-topic gap deltas (`GREATEST(0, cutoff - studentPct)`).
3. Implement `CompanyMatcherView` with `GooeyTabStrip` bucket filter, company tier badges, exact deficit pills, required tech-stack alignment indicators, and recommended course/project roadmap actions.
4. Write JUnit 5 tests verifying Eligible / Within Reach / Target classification and exact topic deficit math against seeded H2 data.

## Verification Command
```powershell
.\gradlew.bat test --tests "com.agrelius.placementeval.matching.*"
```
