# Issue Tracker Guide

All vertical-slice tickets live locally as Markdown files in `.scratch/placement-eval/issues/` named `NN-short-slug.md` (`01` through `14`).

## Ticket File Structure

Every ticket contains:
- **Status**: One of `ready-for-agent`, `in-progress`, `blocked`, `in-review`, or `done`.
- **Triage Label**: One of the canonical labels in `docs/agents/triage-labels.md`.
- **Blocked by**: Explicit ticket numbers (or `Phase 0`). Never start a ticket until all blockers are `done`.
- **Allowed Files**: Exact files and packages the executing agent may create or edit.
- **Java Rubric Coverage**: Syllabus units and grading rubric criteria exercised by the slice.
- **Acceptance Criteria**: Concrete, testable behaviors required for completion.
- **Verification Command**: Exact Gradle command (`.\gradlew.bat test --tests ...` and `.\gradlew.bat test`) that must pass 100% before marking `done`.

## Workflow Transitions

1. Before starting a ticket, confirm all `Blocked by` tickets are `done`.
2. Change `Status` to `in-progress` and update `SCRATCHPAD.md`.
3. Write failing JUnit 5 tests first (red), implement production code (green), refactor cleanly.
4. Run the verification command and full `.\gradlew.bat test`.
5. Update the ticket `Status` to `done`, update `SCRATCHPAD.md`, and unblock downstream tickets whose dependencies are all `done`.
