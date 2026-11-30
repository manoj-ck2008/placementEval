# SCRATCHPAD.md - Live Wave Execution Tracker

## Current State
- **Phase 0**: Environment & Matt Pocock Bootstrap (`done`)
- **Active Branch**: `main`

## Ticket Status Matrix

| # | Ticket | Status | Blocked By | Notes |
|---|---|---|---|---|
| 01 | Core Domain Model, Polymorphic Question Hierarchy & Custom Exceptions | `ready-for-agent` | Phase 0 | Polymorphic 7-type question model, stack, normalizer, exceptions |
| 02 | Weighted Scoring Engine, Topic Weakness Analyzer & Composite PRI | `blocked` | 01 | Weighted grading, topic bucketing, PriorityQueue roadmap, PRI |
| 03 | JDBC Persistence Seam, SQL Migrations & Dual Adapters | `blocked` | 01 | V001/V002 SQL, PlacementRepository seam, Postgres + H2 adapters |
| 04 | Authentication, Role Access Control & CLI Bootstrapper | `blocked` | 03 | PBKDF2 hashing, Student/Admin auth, demo presets, CLI args |
| 05 | Obsidian Copper Theme, RK4 Spring Physics & Snell Refractive Glass | `ready-for-agent` | Phase 0 | Tokens, CSS, SVG icons, RK4 springs, PixelBuffer Snell glass |
| 06 | Gooey Liquid Navigation Rail, App Shell & Auth Views | `blocked` | 04, 05 | GooeyNavRail, GooeyTabStrip, AppShell, Login/Register screen |
| 07 | Multithreaded Countdown Engine & Live Assessment Arena | `blocked` | 01, 02, 03, 06 | CountdownTimerThread, DynamicCountdownHeader, 7 renderers, autosave |
| 08 | Instant Scorecard, Topic Metrics & Solution Review Mode | `blocked` | 02, 07 | ScorecardView, Strengths/Developing/Weaknesses, SolutionReviewView |
| 09 | Placement Cutoffs, Data-Driven Company Matcher & Improvement Roadmap | `blocked` | 02, 03, 06 | SQL cutoff matcher, Eligible/Within Reach/Target, gap roadmap |
| 10 | Portfolio Proof-of-Work Hub & Batch Leaderboard | `blocked` | 02, 03, 06 | Portfolio CRUD + proof check, TreeSet/SQL batch leaderboard |
| 11 | Downloadable PDF & HTML/CSV Reports, Stream I/O & Attempt History | `blocked` | 08, 09, 10 | OpenPDF + HTML/CSV via BufferedOutputStream, offline snapshots |
| 12 | Admin Studio: Question Bank, Blueprints, Cutoffs & Cohort Analytics | `blocked` | 06, 09, 10 | Admin CRUD across questions, blueprints, cutoffs, cohort heatmap |
| 13 | End-to-End Integration, Academic Rubric Proof & Packaging | `blocked` | 07, 11, 12 | E2E tests, viva/rubric map, architecture diagrams, packageDist |
| 14 | Live Visual Verification, Anti-Slop Polish & Final Walkthrough | `blocked` | 13 | Desktop visual QA across all views & timer states, walkthrough.md |

## Escalation Log
- None yet.
