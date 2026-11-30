# CONTEXT.md - Meridian Placement Eval Domain Glossary

This file defines the canonical ubiquitous language for **Meridian Placement Eval**. Use these exact terms in domain types, database columns, UI labels, tests, and documentation.

---

### Candidate
A student enrolled in an academic batch who completes assessments, maintains a portfolio of projects, and is evaluated against company hiring cutoffs.
- _Avoid_: Examinee, TestTaker, Applicant, Member, Player.

### Evaluator
An administrator or placement officer who authors questions, designs assessment blueprints, verifies student portfolio artifacts, configures company cutoffs, and inspects cohort analytics.
- _Avoid_: Moderator, Teacher, ProctoringStaff, Supervisor.

### Assessment Blueprint
A published evaluation configuration specifying a title, countdown duration in seconds, ordered set of assessment questions, test-versus-portfolio weighting split, and passing Placement Readiness Index threshold.
- _Avoid_: ExamTemplate, QuizConfig, TestPaper, SyllabusSheet.

### Assessment Question
A single gradable prompt belonging to a topic domain and difficulty tier, instantiated as one of seven formats: Fill-in-the-Blank, Multiple Choice, True/False, Agree/Disagree Likert, Personality Trait, Behavioral Scenario, or Tech Stack Case.
- _Avoid_: Problem, Item, Card, Challenge, QuizNode.

### Weighted Rubric
The scoring policy attached to an assessment question and blueprint, combining base weight, difficulty multiplier, optional partial option credits, and negative penalty for incorrect objective answers.
- _Avoid_: GradeFormula, PointRule, MarkingConfig.

### Attempt
A single timed session taken by a candidate against an assessment blueprint, recording start/submission timestamps, elapsed seconds, auto-submission status, individual responses, and computed scores.
- _Avoid_: Session, Run, Submission, Sitting, Game.

### Topic Metric
An aggregated per-attempt performance summary for one topic domain (such as DSA, Core Java, DBMS, Operating Systems, System Design, or Behavioral), reporting earned points, maximum points, accuracy percentage, and mastery status (`Strength`, `Developing`, or `Weakness`).
- _Avoid_: CategoryStat, SubjectTag, SkillBar.

### Portfolio Artifact
A candidate-submitted proof-of-work project entry containing project type, tech stack, summary, repository URL, live demo URL, proof evidence notes, complexity score, and evaluator verification flag.
- _Avoid_: ResumeEntry, WorkSample, ShowcaseItem, Attachment.

### Placement Readiness Index
The composite 0-to-100 readiness score (abbreviated PRI) combining a candidate's weighted test score percentage and verified portfolio score percentage according to the assessment blueprint's pillar weights.
- _Avoid_: OverallGrade, CompositeScore, EmployabilityIndex, FinalMark.

### Readiness Band
The discrete classification derived from a candidate's Placement Readiness Index: `Elite Ready` (>= 85), `Placement Ready` (70 to 84.99), `Developing` (50 to 69.99), or `Needs Intervention` (< 50).
- _Avoid_: RankTier, Medal, LetterGrade.

### Company Cutoff
A target hiring profile for a specific company role specifying minimum Placement Readiness Index, minimum CGPA, preferred project type, required tech stack, and per-topic minimum accuracy cutoffs.
- _Avoid_: JobRequirement, EligibilityRule, Bar, ThresholdSpec.

### Solution Review
The post-submission interactive diagnostic mode allowing a candidate to inspect every question prompt, their recorded response, the optimal answer, earned-versus-maximum weight, and detailed rationale, filterable by correctness or flagged status.
- _Avoid_: AnswerKey, PostMortem, ReplayMode.
