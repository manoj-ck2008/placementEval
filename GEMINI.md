# GEMINI.md - Antigravity Agent Entry Directive

All agents working in `placementEval` must treat this file and `AGENTS.md` as mandatory workspace instructions.

## Required Reading Before Any Implementation

1. `AGENTS.md` - Architecture invariants, Obsidian Copper anti-slop law, and Hydrogen small-model execution protocol.
2. `CONTEXT.md` - Pure domain glossary (`Candidate`, `Evaluator`, `Assessment Blueprint`, `Attempt`, `Placement Readiness Index`, etc.) and `_Avoid_` synonym list.
3. `docs/agents/issue-tracker.md`, `docs/agents/domain.md`, `docs/agents/triage-labels.md` - Ticket rules and triage taxonomy.
4. `docs/adr/` - Architectural Decision Records (`0001` through `0003`).
5. `.scratch/placement-eval/spec.md` and the assigned ticket in `.scratch/placement-eval/issues/`.

## Execution Rules

- Work strictly one ticket at a time unless explicitly assigned a parallel shard.
- Respect `Allowed Files` and `Blocked by` dependencies in every ticket.
- Never write em-dashes anywhere in docs, SQL, or Java string literals.
- Always run the ticket's `Verification Command` (and `.\gradlew.bat test`) after your final edit and report exact observed counts and output.
