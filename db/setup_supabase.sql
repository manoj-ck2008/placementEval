-- ============================================================================
-- Meridian Placement Eval - Standalone Supabase PostgreSQL Setup Script
-- Paste and execute this entire script once in the Supabase SQL Editor.
-- ============================================================================
-- Meridian Placement Eval - Initial Normalized Relational Schema (V001)
-- Compatible with Supabase PostgreSQL 15+ and H2 MODE=PostgreSQL

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY,
    email VARCHAR(160) NOT NULL UNIQUE,
    roll_number VARCHAR(40) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    role VARCHAR(24) NOT NULL CHECK (role IN ('CANDIDATE', 'EVALUATOR')),
    batch_code VARCHAR(32) NOT NULL,
    department VARCHAR(80) NOT NULL,
    cgpa NUMERIC(4, 2) NOT NULL CHECK (cgpa >= 0.00 AND cgpa <= 10.00),
    password_hash VARCHAR(256) NOT NULL,
    password_salt VARCHAR(128) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS questions (
    id UUID PRIMARY KEY,
    question_type VARCHAR(32) NOT NULL CHECK (
        question_type IN (
            'FILL_IN_BLANK',
            'MULTIPLE_CHOICE',
            'TRUE_FALSE',
            'LIKERT_AGREEMENT',
            'PERSONALITY_TRAIT',
            'BEHAVIORAL_SCENARIO',
            'TECH_STACK_CASE'
        )
    ),
    topic_domain VARCHAR(32) NOT NULL CHECK (
        topic_domain IN (
            'DSA',
            'CORE_JAVA',
            'DBMS',
            'OPERATING_SYSTEMS',
            'SYSTEM_DESIGN',
            'WEB_BACKEND',
            'BEHAVIORAL'
        )
    ),
    tech_stack VARCHAR(120) NOT NULL,
    difficulty_tier VARCHAR(16) NOT NULL CHECK (difficulty_tier IN ('EASY', 'MEDIUM', 'HARD')),
    base_weight NUMERIC(6, 2) NOT NULL CHECK (base_weight > 0),
    negative_penalty NUMERIC(6, 2) NOT NULL DEFAULT 0.00 CHECK (negative_penalty >= 0),
    prompt TEXT NOT NULL,
    accepted_answer TEXT,
    explanation TEXT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS question_options (
    id UUID PRIMARY KEY,
    question_id UUID NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    option_label VARCHAR(16) NOT NULL,
    option_text TEXT NOT NULL,
    option_weight NUMERIC(5, 4) NOT NULL CHECK (option_weight >= 0.0000 AND option_weight <= 1.0000),
    trait_axis VARCHAR(40),
    is_optimal BOOLEAN NOT NULL DEFAULT FALSE,
    display_order INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS assessment_blueprints (
    id UUID PRIMARY KEY,
    title VARCHAR(160) NOT NULL,
    description TEXT NOT NULL,
    duration_seconds INTEGER NOT NULL CHECK (duration_seconds >= 60),
    test_weight_pct NUMERIC(5, 2) NOT NULL CHECK (test_weight_pct >= 0 AND test_weight_pct <= 100),
    portfolio_weight_pct NUMERIC(5, 2) NOT NULL CHECK (portfolio_weight_pct >= 0 AND portfolio_weight_pct <= 100),
    passing_pri NUMERIC(5, 2) NOT NULL CHECK (passing_pri >= 0 AND passing_pri <= 100),
    published BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_blueprint_weights_sum CHECK (test_weight_pct + portfolio_weight_pct = 100.00)
);

CREATE TABLE IF NOT EXISTS blueprint_questions (
    blueprint_id UUID NOT NULL REFERENCES assessment_blueprints(id) ON DELETE CASCADE,
    question_id UUID NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    display_order INTEGER NOT NULL,
    PRIMARY KEY (blueprint_id, question_id)
);

CREATE TABLE IF NOT EXISTS attempts (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    blueprint_id UUID NOT NULL REFERENCES assessment_blueprints(id) ON DELETE RESTRICT,
    started_at TIMESTAMP NOT NULL,
    submitted_at TIMESTAMP,
    elapsed_seconds INTEGER NOT NULL DEFAULT 0 CHECK (elapsed_seconds >= 0),
    auto_submitted BOOLEAN NOT NULL DEFAULT FALSE,
    test_score_pct NUMERIC(5, 2) NOT NULL DEFAULT 0.00,
    portfolio_score_pct NUMERIC(5, 2) NOT NULL DEFAULT 0.00,
    composite_pri NUMERIC(5, 2) NOT NULL DEFAULT 0.00,
    readiness_band VARCHAR(32) NOT NULL
);

CREATE TABLE IF NOT EXISTS attempt_responses (
    id UUID PRIMARY KEY,
    attempt_id UUID NOT NULL REFERENCES attempts(id) ON DELETE CASCADE,
    question_id UUID NOT NULL REFERENCES questions(id) ON DELETE RESTRICT,
    selected_option_id UUID REFERENCES question_options(id) ON DELETE SET NULL,
    raw_text_answer TEXT,
    earned_weight NUMERIC(7, 3) NOT NULL DEFAULT 0.000,
    max_weight NUMERIC(7, 3) NOT NULL DEFAULT 0.000,
    time_spent_seconds INTEGER NOT NULL DEFAULT 0 CHECK (time_spent_seconds >= 0),
    flagged BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_attempt_question UNIQUE (attempt_id, question_id)
);

CREATE TABLE IF NOT EXISTS attempt_topic_metrics (
    id UUID PRIMARY KEY,
    attempt_id UUID NOT NULL REFERENCES attempts(id) ON DELETE CASCADE,
    topic_domain VARCHAR(32) NOT NULL,
    earned_points NUMERIC(8, 3) NOT NULL DEFAULT 0.000,
    max_points NUMERIC(8, 3) NOT NULL DEFAULT 0.000,
    accuracy_pct NUMERIC(5, 2) NOT NULL DEFAULT 0.00,
    mastery_status VARCHAR(24) NOT NULL CHECK (mastery_status IN ('STRENGTH', 'DEVELOPING', 'WEAKNESS')),
    CONSTRAINT uq_attempt_topic UNIQUE (attempt_id, topic_domain)
);

CREATE TABLE IF NOT EXISTS portfolio_projects (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(160) NOT NULL,
    project_type VARCHAR(40) NOT NULL CHECK (
        project_type IN (
            'FULL_STACK_SYSTEM',
            'BACKEND_API',
            'DATA_ML_PIPELINE',
            'SYSTEMS_INFRA',
            'DESKTOP_NATIVE',
            'OPEN_SOURCE_CONTRIBUTION'
        )
    ),
    tech_stack VARCHAR(200) NOT NULL,
    summary TEXT NOT NULL,
    repo_url VARCHAR(255) NOT NULL,
    live_demo_url VARCHAR(255),
    proof_evidence TEXT NOT NULL,
    complexity_score INTEGER NOT NULL CHECK (complexity_score >= 1 AND complexity_score <= 10),
    verified_by_admin BOOLEAN NOT NULL DEFAULT FALSE,
    computed_score NUMERIC(5, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS companies (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    tier VARCHAR(32) NOT NULL,
    industry VARCHAR(80) NOT NULL,
    hiring_cycle VARCHAR(40) NOT NULL,
    overview TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS company_roles (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    role_title VARCHAR(120) NOT NULL,
    min_pri NUMERIC(5, 2) NOT NULL CHECK (min_pri >= 0 AND min_pri <= 100),
    min_cgpa NUMERIC(4, 2) NOT NULL CHECK (min_cgpa >= 0 AND min_cgpa <= 10),
    preferred_project_type VARCHAR(40) NOT NULL,
    required_stack VARCHAR(200) NOT NULL,
    ctc_band VARCHAR(64) NOT NULL,
    recommended_courses TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS role_topic_cutoffs (
    id UUID PRIMARY KEY,
    role_id UUID NOT NULL REFERENCES company_roles(id) ON DELETE CASCADE,
    topic_domain VARCHAR(32) NOT NULL,
    min_topic_pct NUMERIC(5, 2) NOT NULL CHECK (min_topic_pct >= 0 AND min_topic_pct <= 100),
    CONSTRAINT uq_role_topic UNIQUE (role_id, topic_domain)
);

-- Indexes
CREATE INDEX IF NOT EXISTS idx_users_batch_role ON users(batch_code, role);
CREATE INDEX IF NOT EXISTS idx_questions_topic_type ON questions(topic_domain, question_type, active);
CREATE INDEX IF NOT EXISTS idx_question_options_qid ON question_options(question_id, display_order);
CREATE INDEX IF NOT EXISTS idx_blueprint_questions_order ON blueprint_questions(blueprint_id, display_order);
CREATE INDEX IF NOT EXISTS idx_attempts_user_submitted ON attempts(user_id, submitted_at);
CREATE INDEX IF NOT EXISTS idx_attempt_responses_attempt ON attempt_responses(attempt_id);
CREATE INDEX IF NOT EXISTS idx_attempt_topic_metrics_attempt ON attempt_topic_metrics(attempt_id, topic_domain);
CREATE INDEX IF NOT EXISTS idx_portfolio_projects_user ON portfolio_projects(user_id);
CREATE INDEX IF NOT EXISTS idx_company_roles_company ON company_roles(company_id);
CREATE INDEX IF NOT EXISTS idx_role_topic_cutoffs_role ON role_topic_cutoffs(role_id);

-- Analytical Views (ANSI SQL + Window Functions for PostgreSQL & H2 MODE=PostgreSQL)
CREATE OR REPLACE VIEW v_batch_leaderboard AS
SELECT
    u.id AS user_id,
    u.roll_number,
    u.full_name,
    u.batch_code,
    u.department,
    u.cgpa,
    ranked_attempts.id AS attempt_id,
    ranked_attempts.test_score_pct,
    ranked_attempts.portfolio_score_pct,
    ranked_attempts.composite_pri,
    ranked_attempts.readiness_band,
    COALESCE(pf.project_count, 0) AS project_count,
    COALESCE(pf.verified_count, 0) AS verified_project_count,
    DENSE_RANK() OVER (
        PARTITION BY u.batch_code
        ORDER BY ranked_attempts.composite_pri DESC, ranked_attempts.test_score_pct DESC, u.cgpa DESC
    ) AS batch_rank
FROM users u
INNER JOIN (
    SELECT
        a.id,
        a.user_id,
        a.test_score_pct,
        a.portfolio_score_pct,
        a.composite_pri,
        a.readiness_band,
        ROW_NUMBER() OVER (
            PARTITION BY a.user_id
            ORDER BY a.composite_pri DESC, a.submitted_at DESC
        ) AS rn
    FROM attempts a
    WHERE a.submitted_at IS NOT NULL
) ranked_attempts ON ranked_attempts.user_id = u.id AND ranked_attempts.rn = 1
LEFT JOIN (
    SELECT
        p.user_id,
        COUNT(*) AS project_count,
        SUM(CASE WHEN p.verified_by_admin THEN 1 ELSE 0 END) AS verified_count
    FROM portfolio_projects p
    GROUP BY p.user_id
) pf ON pf.user_id = u.id
WHERE u.role = 'CANDIDATE';

CREATE OR REPLACE VIEW v_cohort_topic_weakness AS
SELECT
    u.batch_code,
    m.topic_domain,
    COUNT(*) AS sample_count,
    ROUND(AVG(m.accuracy_pct), 2) AS avg_accuracy_pct,
    ROUND(MIN(m.accuracy_pct), 2) AS min_accuracy_pct,
    ROUND(MAX(m.accuracy_pct), 2) AS max_accuracy_pct,
    SUM(CASE WHEN m.mastery_status = 'WEAKNESS' THEN 1 ELSE 0 END) AS weakness_count
FROM attempt_topic_metrics m
INNER JOIN attempts a ON a.id = m.attempt_id
INNER JOIN users u ON u.id = a.user_id
WHERE a.submitted_at IS NOT NULL
GROUP BY u.batch_code, m.topic_domain;

CREATE OR REPLACE VIEW v_company_role_catalog AS
SELECT
    c.id AS company_id,
    c.name AS company_name,
    c.tier,
    c.industry,
    c.hiring_cycle,
    r.id AS role_id,
    r.role_title,
    r.min_pri,
    r.min_cgpa,
    r.preferred_project_type,
    r.required_stack,
    r.ctc_band,
    COUNT(rtc.id) AS cutoff_topic_count
FROM companies c
INNER JOIN company_roles r ON r.company_id = c.id
LEFT JOIN role_topic_cutoffs rtc ON rtc.role_id = r.id
GROUP BY
    c.id, c.name, c.tier, c.industry, c.hiring_cycle,
    r.id, r.role_title, r.min_pri, r.min_cgpa,
    r.preferred_project_type, r.required_stack, r.ctc_band;

CREATE TABLE IF NOT EXISTS schema_migrations (
    version VARCHAR(32) PRIMARY KEY,
    description VARCHAR(160) NOT NULL,
    checksum VARCHAR(64) NOT NULL,
    applied_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================================
-- Meridian Placement Eval - Rich Realistic Seed Catalog (V002)
-- Compatible with Supabase PostgreSQL 15+ and H2 MODE=PostgreSQL
-- Demo Candidate: aarav.sharma@meridian.edu / Student@2026
-- Demo Evaluator: evaluator@meridian.edu / Evaluator@2026

-- 1. USERS (1 Demo Evaluator + 1 Demo Candidate + 10 Batch Peers)
INSERT INTO users (id, email, roll_number, full_name, role, batch_code, department, cgpa, password_hash, password_salt) VALUES
('10000000-0000-4000-8000-000000000001', 'evaluator@meridian.edu', 'ADMIN-001', 'Dr. Kavita Menon', 'EVALUATOR', 'FACULTY', 'Computer Science', 9.50, 'drpsawHeEg1KE8QJ1WxMhcs4NOQ+YsiaspJ/HSbRnxs=', 'bWVyaWRpYW5BZG1pblNhbHQ='),
('10000000-0000-4000-8000-000000000002', 'aarav.sharma@meridian.edu', 'CS2026-001', 'Aarav Sharma', 'CANDIDATE', 'CS-2026', 'Computer Science', 8.75, 'AuknErkp7X4NKS5vnvq9v5X6L/KXsX/25iSEH7vOUsU=', 'bWVyaWRpYW5TdHVkZW50U2E='),
('10000000-0000-4000-8000-000000000003', 'diya.nair@meridian.edu', 'CS2026-002', 'Diya Nair', 'CANDIDATE', 'CS-2026', 'Computer Science', 9.24, 'AuknErkp7X4NKS5vnvq9v5X6L/KXsX/25iSEH7vOUsU=', 'bWVyaWRpYW5TdHVkZW50U2E='),
('10000000-0000-4000-8000-000000000004', 'rohan.kulkarni@meridian.edu', 'CS2026-003', 'Rohan Kulkarni', 'CANDIDATE', 'CS-2026', 'Computer Science', 8.92, 'AuknErkp7X4NKS5vnvq9v5X6L/KXsX/25iSEH7vOUsU=', 'bWVyaWRpYW5TdHVkZW50U2E='),
('10000000-0000-4000-8000-000000000005', 'ananya.iyer@meridian.edu', 'CS2026-004', 'Ananya Iyer', 'CANDIDATE', 'CS-2026', 'Information Science', 9.10, 'AuknErkp7X4NKS5vnvq9v5X6L/KXsX/25iSEH7vOUsU=', 'bWVyaWRpYW5TdHVkZW50U2E='),
('10000000-0000-4000-8000-000000000006', 'vikram.desai@meridian.edu', 'CS2026-005', 'Vikram Desai', 'CANDIDATE', 'CS-2026', 'Computer Science', 8.35, 'AuknErkp7X4NKS5vnvq9v5X6L/KXsX/25iSEH7vOUsU=', 'bWVyaWRpYW5TdHVkZW50U2E='),
('10000000-0000-4000-8000-000000000007', 'meera.joshi@meridian.edu', 'CS2026-006', 'Meera Joshi', 'CANDIDATE', 'CS-2026', 'Computer Science', 8.60, 'AuknErkp7X4NKS5vnvq9v5X6L/KXsX/25iSEH7vOUsU=', 'bWVyaWRpYW5TdHVkZW50U2E='),
('10000000-0000-4000-8000-000000000008', 'kabir.verma@meridian.edu', 'CS2026-007', 'Kabir Verma', 'CANDIDATE', 'CS-2026', 'Information Science', 7.85, 'AuknErkp7X4NKS5vnvq9v5X6L/KXsX/25iSEH7vOUsU=', 'bWVyaWRpYW5TdHVkZW50U2E='),
('10000000-0000-4000-8000-000000000009', 'sanya.rao@meridian.edu', 'CS2026-008', 'Sanya Rao', 'CANDIDATE', 'CS-2026', 'Computer Science', 8.15, 'AuknErkp7X4NKS5vnvq9v5X6L/KXsX/25iSEH7vOUsU=', 'bWVyaWRpYW5TdHVkZW50U2E='),
('10000000-0000-4000-8000-000000000010', 'aditya.bose@meridian.edu', 'CS2026-009', 'Aditya Bose', 'CANDIDATE', 'CS-2026', 'Computer Science', 7.40, 'AuknErkp7X4NKS5vnvq9v5X6L/KXsX/25iSEH7vOUsU=', 'bWVyaWRpYW5TdHVkZW50U2E='),
('10000000-0000-4000-8000-000000000011', 'neha.patel@meridian.edu', 'CS2026-010', 'Neha Patel', 'CANDIDATE', 'CS-2026', 'Information Science', 8.48, 'AuknErkp7X4NKS5vnvq9v5X6L/KXsX/25iSEH7vOUsU=', 'bWVyaWRpYW5TdHVkZW50U2E='),
('10000000-0000-4000-8000-000000000012', 'arjun.reddy@meridian.edu', 'CS2026-011', 'Arjun Reddy', 'CANDIDATE', 'CS-2026', 'Computer Science', 6.95, 'AuknErkp7X4NKS5vnvq9v5X6L/KXsX/25iSEH7vOUsU=', 'bWVyaWRpYW5TdHVkZW50U2E=')
ON CONFLICT DO NOTHING;

-- 2. QUESTIONS (36 questions across all 7 QuestionTypes and 7 TopicDomains)
-- MULTIPLE_CHOICE (Q01 - Q08)
INSERT INTO questions (id, question_type, topic_domain, tech_stack, difficulty_tier, base_weight, negative_penalty, prompt, accepted_answer, explanation, active) VALUES
('20000000-0000-4000-8000-000000000001', 'MULTIPLE_CHOICE', 'DSA', 'Java, Algorithms', 'MEDIUM', 4.00, 1.00, 'What is the worst-case time complexity of finding the lowest common ancestor (LCA) using binary lifting on a tree with N nodes after O(N log N) preprocessing?', NULL, 'Binary lifting jumps in powers of two up the ancestor table, taking O(log N) per query after O(N log N) preprocessing.', TRUE),
('20000000-0000-4000-8000-000000000002', 'MULTIPLE_CHOICE', 'DSA', 'Algorithms', 'HARD', 5.00, 1.25, 'Which algorithm detects negative-weight cycles reachable from a source vertex in a directed graph with V vertices and E edges?', NULL, 'Bellman-Ford relaxes all E edges V-1 times and checks on the V-th pass whether any edge can still be relaxed, detecting negative cycles in O(V * E).', TRUE),
('20000000-0000-4000-8000-000000000003', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Java 21', 'MEDIUM', 4.00, 1.00, 'Which Java 21 concurrency construct provides lightweight user-mode threads scheduled by the JVM onto carrier platform threads?', NULL, 'Virtual threads (Project Loom, finalized in Java 21) mount onto ForkJoinPool carrier threads and unmount automatically during blocking I/O.', TRUE),
('20000000-0000-4000-8000-000000000004', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Java Collections', 'EASY', 3.00, 0.75, 'What guarantees O(1) amortized lookup in a Java HashMap when hash codes are well distributed?', NULL, 'Bucket array indexing combined with balanced tree bins (treeified at threshold 8) provides O(1) expected get/put latency.', TRUE),
('20000000-0000-4000-8000-000000000005', 'MULTIPLE_CHOICE', 'DBMS', 'PostgreSQL', 'MEDIUM', 4.00, 1.00, 'In PostgreSQL MVCC, which isolation level prevents non-repeatable reads and phantom reads without requiring explicit table locks, using SIREAD predicate locks?', NULL, 'SERIALIZABLE in PostgreSQL implements Serializable Snapshot Isolation (SSI) using SIREAD predicate locks and aborts conflicting cycles.', TRUE),
('20000000-0000-4000-8000-000000000006', 'MULTIPLE_CHOICE', 'DBMS', 'SQL, Indexing', 'HARD', 5.00, 1.25, 'Given a composite B-Tree index on (batch_code, composite_pri, created_at), which query predicate CANNOT effectively use the index prefix?', NULL, 'A B-Tree index follows the leftmost prefix rule; filtering only on created_at skips batch_code and forces a scan unless an index-only skip scan applies.', TRUE),
('20000000-0000-4000-8000-000000000007', 'MULTIPLE_CHOICE', 'OPERATING_SYSTEMS', 'Linux, OS', 'MEDIUM', 4.00, 1.00, 'Which condition is NOT one of the four Coffman necessary conditions for a resource deadlock?', NULL, 'The four Coffman conditions are Mutual Exclusion, Hold and Wait, No Preemption, and Circular Wait. Starvation-free scheduling is not one of them.', TRUE),
('20000000-0000-4000-8000-000000000008', 'MULTIPLE_CHOICE', 'WEB_BACKEND', 'HTTP, REST', 'EASY', 3.00, 0.75, 'Which HTTP method and status code pair accurately represents an idempotent full resource replacement that succeeds without returning a body?', NULL, 'PUT is idempotent by RFC 9110 specification and commonly returns 204 No Content when no response payload is needed.', TRUE),

-- TRUE_FALSE (Q09 - Q13)
('20000000-0000-4000-8000-000000000009', 'TRUE_FALSE', 'CORE_JAVA', 'Java JVM', 'EASY', 2.00, 0.50, 'In Java, an interface can declare private helper methods to share reusable logic across multiple default methods.', NULL, 'Since Java 9, interfaces support private and private static methods to encapsulate shared logic between default/static methods.', TRUE),
('20000000-0000-4000-8000-000000000010', 'TRUE_FALSE', 'DSA', 'Graphs, Trees', 'EASY', 2.00, 0.50, 'Every connected undirected graph with V vertices and V-1 edges is guaranteed to be acyclic (a tree).', NULL, 'A connected graph with V vertices and exactly V-1 edges cannot contain any cycle and is by definition a tree.', TRUE),
('20000000-0000-4000-8000-000000000011', 'TRUE_FALSE', 'OPERATING_SYSTEMS', 'Virtual Memory', 'MEDIUM', 3.00, 0.75, 'Increasing the number of physical page frames allocated to a process can never increase page faults under the FIFO replacement policy.', NULL, 'False. Belady anomaly proves that FIFO page replacement can suffer MORE page faults when given additional frames.', TRUE),
('20000000-0000-4000-8000-000000000012', 'TRUE_FALSE', 'DBMS', 'Transactions', 'MEDIUM', 3.00, 0.75, 'In JDBC, setting connection.setAutoCommit(false) ensures multiple PreparedStatement updates commit atomically only when connection.commit() is invoked.', NULL, 'True. Disabling auto-commit opens an explicit transaction block that can be committed or rolled back as one atomic unit.', TRUE),
('20000000-0000-4000-8000-000000000013', 'TRUE_FALSE', 'SYSTEM_DESIGN', 'Distributed Systems', 'HARD', 3.50, 0.85, 'Consistent hashing eliminates all key movement when a cache cluster adds or removes a node.', NULL, 'False. Consistent hashing minimizes key movement to roughly K/N keys rather than eliminating movement completely.', TRUE),

-- FILL_IN_BLANK (Q14 - Q18)
('20000000-0000-4000-8000-000000000014', 'FILL_IN_BLANK', 'DSA', 'Data Structures', 'EASY', 3.00, 0.00, 'Name the LIFO data structure used internally by JVM method call frames and iterative depth-first traversal.', 'Stack', 'A Stack operates in Last-In First-Out (LIFO) order and tracks call frames as well as backtracking state.', TRUE),
('20000000-0000-4000-8000-000000000015', 'FILL_IN_BLANK', 'CORE_JAVA', 'JDBC', 'MEDIUM', 4.00, 0.00, 'Which JDBC interface prevents SQL injection by precompiling parameterized SQL statements with ? placeholders?', 'PreparedStatement', 'PreparedStatement separates SQL structure from bound parameter values, preventing SQL injection and enabling plan reuse.', TRUE),
('20000000-0000-4000-8000-000000000016', 'FILL_IN_BLANK', 'DBMS', 'PostgreSQL', 'MEDIUM', 4.00, 0.00, 'What acronym denotes the four transactional guarantees: Atomicity, Consistency, Isolation, and Durability?', 'ACID', 'ACID guarantees reliable database transactions even across concurrent writes and crash recovery.', TRUE),
('20000000-0000-4000-8000-000000000017', 'FILL_IN_BLANK', 'OPERATING_SYSTEMS', 'Concurrency', 'HARD', 4.50, 0.00, 'Which Java Thread method blocks the calling thread until the target thread finishes execution cleanly?', 'join', 'Thread.join() waits for the target thread to terminate, ensuring deterministic resource teardown before shutdown.', TRUE),
('20000000-0000-4000-8000-000000000018', 'FILL_IN_BLANK', 'WEB_BACKEND', 'API Security', 'MEDIUM', 4.00, 0.00, 'Which standard key derivation function in Java javax.crypto uses iterated HMAC-SHA256 with a random salt for password hashing?', 'PBKDF2WithHmacSHA256', 'PBKDF2WithHmacSHA256 applies configurable work factor iterations and a per-user salt to resist brute-force and rainbow attacks.', TRUE),

-- LIKERT_AGREEMENT (Q19 - Q22)
('20000000-0000-4000-8000-000000000019', 'LIKERT_AGREEMENT', 'BEHAVIORAL', 'Engineering Discipline', 'EASY', 2.50, 0.00, 'Statement: I write automated unit tests to reproduce a production defect before changing implementation code.', NULL, 'Test-first defect reproduction prevents regressions and verifies the root cause rather than masking symptoms.', TRUE),
('20000000-0000-4000-8000-000000000020', 'LIKERT_AGREEMENT', 'BEHAVIORAL', 'Code Review', 'EASY', 2.50, 0.00, 'Statement: When a peer requests architectural changes on my pull request, I treat it as shared code ownership rather than personal criticism.', NULL, 'Constructive detachment during code reviews speeds up delivery and elevates team design quality.', TRUE),
('20000000-0000-4000-8000-000000000021', 'LIKERT_AGREEMENT', 'SYSTEM_DESIGN', 'Observability', 'MEDIUM', 3.00, 0.00, 'Statement: Defining latency SLOs and structured failure metrics before scaling microservices reduces incident triage time.', NULL, 'Observability and clear Service Level Objectives guide capacity planning and accelerate root-cause analysis.', TRUE),
('20000000-0000-4000-8000-000000000022', 'LIKERT_AGREEMENT', 'BEHAVIORAL', 'Documentation', 'EASY', 2.50, 0.00, 'Statement: Recording concise Architecture Decision Records (ADRs) saves onboarding time when trade-offs are revisited months later.', NULL, 'ADRs preserve the reasoning behind non-obvious constraints so future engineers avoid repeating dead-end experiments.', TRUE),

-- PERSONALITY_TRAIT (Q23 - Q26)
('20000000-0000-4000-8000-000000000023', 'PERSONALITY_TRAIT', 'BEHAVIORAL', 'Ownership', 'MEDIUM', 3.00, 0.00, 'During a critical release week, an upstream API your team depends on introduces an undocumented breaking payload change. What is your first instinct?', NULL, 'Strong engineers take proactive ownership: isolate the boundary with an adapter, document the impact, and communicate clearly.', TRUE),
('20000000-0000-4000-8000-000000000024', 'PERSONALITY_TRAIT', 'BEHAVIORAL', 'Analytical Depth', 'MEDIUM', 3.00, 0.00, 'When encountering an unfamiliar intermittent concurrency bug under load, how do you approach investigation?', NULL, 'Systematic hypothesis isolation, log correlation, and reproducible stress tests outperform blind retries.', TRUE),
('20000000-0000-4000-8000-000000000025', 'PERSONALITY_TRAIT', 'BEHAVIORAL', 'Collaboration', 'EASY', 2.50, 0.00, 'How do you handle a design disagreement with a senior engineer regarding database normalization vs denormalization?', NULL, 'Benchmarking query patterns and quantifying read/write trade-offs anchors technical debate in evidence.', TRUE),
('20000000-0000-4000-8000-000000000026', 'PERSONALITY_TRAIT', 'BEHAVIORAL', 'Adaptability', 'MEDIUM', 3.00, 0.00, 'Midway through sprint execution, product requirements drop a legacy module and introduce a strict compliance export format. How do you respond?', NULL, 'Composed adaptability involves re-scoping cleanly, preserving existing invariants, and communicating delivery impact early.', TRUE),

-- BEHAVIORAL_SCENARIO (Q27 - Q31)
('20000000-0000-4000-8000-000000000027', 'BEHAVIORAL_SCENARIO', 'BEHAVIORAL', 'Incident Response', 'HARD', 4.00, 0.00, 'Scenario: Ten minutes before campus demo evaluation, your connection pool exhausts under concurrent requests due to an unclosed ResultSet in one report query. What action maximizes stability and transparency?', NULL, 'Fix the resource leak with try-with-resources, verify under load, and log the exact root cause in post-mortem notes.', TRUE),
('20000000-0000-4000-8000-000000000028', 'BEHAVIORAL_SCENARIO', 'BEHAVIORAL', 'Team Delivery', 'MEDIUM', 3.50, 0.00, 'Scenario: A teammate is blocked for two days on a complex SQL join while your own assigned module is complete ahead of schedule. What do you do?', NULL, 'Pairing to unblock critical path dependencies elevates overall sprint success over isolated individual completion.', TRUE),
('20000000-0000-4000-8000-000000000029', 'BEHAVIORAL_SCENARIO', 'BEHAVIORAL', 'Technical Ethics', 'MEDIUM', 3.50, 0.00, 'Scenario: You discover a third-party snippet in a prototype lacks license attribution and fails edge-case null checks. How do you proceed before submission?', NULL, 'Replace or cleanly re-implement with verified tests and log full provenance so production code remains auditable and safe.', TRUE),
('20000000-0000-4000-8000-000000000030', 'BEHAVIORAL_SCENARIO', 'BEHAVIORAL', 'Scope Trade-off', 'HARD', 4.00, 0.00, 'Scenario: Two days before launch, you can either polish three redundant UI animations or finish automated integration tests for transactional rollbacks. Which do you prioritize?', NULL, 'Transactional data integrity and automated verification protect core correctness; visual polish comes only after core seams are verified.', TRUE),
('20000000-0000-4000-8000-000000000031', 'BEHAVIORAL_SCENARIO', 'BEHAVIORAL', 'Mentorship', 'EASY', 3.00, 0.00, 'Scenario: A junior developer asks why their recursive DFS throws StackOverflowError on a 100,000-node skewed graph. How do you coach them?', NULL, 'Explain call-stack depth limits clearly and guide them to convert recursion into an explicit heap-allocated Stack.', TRUE),

-- TECH_STACK_CASE (Q32 - Q36)
('20000000-0000-4000-8000-000000000032', 'TECH_STACK_CASE', 'SYSTEM_DESIGN', 'PostgreSQL, Redis, Kafka', 'HARD', 5.00, 0.00, 'Architecture Case: A campus placement portal sees 15,000 concurrent students submitting assessments in the final 30 seconds. Which architecture prevents DB lock contention and guarantees zero lost submissions?', NULL, 'Decoupling submission intake via an idempotent queue/write-ahead buffer backed by partitioned PostgreSQL transactions absorbs burst spikes safely.', TRUE),
('20000000-0000-4000-8000-000000000033', 'TECH_STACK_CASE', 'WEB_BACKEND', 'Spring Boot, JDBC, HikariCP', 'MEDIUM', 4.50, 0.00, 'Tech Case: Your Java backend latency spikes from 18ms to 2,400ms during peak traffic while CPU stays below 25%. Connection pool metrics show 100% active connections. What is the highest-leverage diagnosis?', NULL, 'Pool exhaustion under low CPU signals long-held database connections due to slow unindexed queries, N+1 loops, or external HTTP calls inside DB transactions.', TRUE),
('20000000-0000-4000-8000-000000000034', 'TECH_STACK_CASE', 'SYSTEM_DESIGN', 'Docker, Kubernetes, Postgres', 'HARD', 5.00, 0.00, 'Architecture Case: You are migrating a desktop Java assessment engine to support both offline campus labs and cloud Supabase PostgreSQL without duplicating business logic. Which seam is optimal?', NULL, 'Defining a narrow PlacementRepository JDBC interface seam with shared ANSI/PostgreSQL SQL and dual adapters isolates storage completely from domain & UI.', TRUE),
('20000000-0000-4000-8000-000000000035', 'TECH_STACK_CASE', 'CORE_JAVA', 'JavaFX, Multithreading', 'MEDIUM', 4.50, 0.00, 'Tech Case: Updating a JavaFX countdown Label directly from a background Timer thread throws IllegalStateException. What is the canonical fix?', NULL, 'Keep timer arithmetic synchronized on the background thread, and marshal UI property updates onto the JavaFX Application Thread using Platform.runLater().', TRUE),
('20000000-0000-4000-8000-000000000036', 'TECH_STACK_CASE', 'DBMS', 'PostgreSQL, Indexing', 'MEDIUM', 4.50, 0.00, 'Tech Case: Generating a live batch leaderboard across 50,000 attempts takes 4.2 seconds using correlated subqueries. How should you refactor the query?', NULL, 'Replace correlated subqueries with a single window-function CTE (ROW_NUMBER / DENSE_RANK) supported by a composite index on (user_id, composite_pri DESC).', TRUE)
ON CONFLICT DO NOTHING;

-- 3. QUESTION OPTIONS
-- Q01 Options
INSERT INTO question_options (id, question_id, option_label, option_text, option_weight, trait_axis, is_optimal, display_order) VALUES
('30000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000001', 'A', 'O(1)', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000001', 'B', 'O(log N)', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000001', 'C', 'O(sqrt(N))', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000004', '20000000-0000-4000-8000-000000000001', 'D', 'O(N)', 0.0000, NULL, FALSE, 4),
-- Q02 Options
('30000000-0000-4000-8000-000000000005', '20000000-0000-4000-8000-000000000002', 'A', 'Dijkstra with binary heap', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000006', '20000000-0000-4000-8000-000000000002', 'B', 'Prim minimum spanning tree', 0.0000, NULL, FALSE, 2),
('30000000-0000-4000-8000-000000000007', '20000000-0000-4000-8000-000000000002', 'C', 'Bellman-Ford algorithm', 1.0000, NULL, TRUE, 3),
('30000000-0000-4000-8000-000000000008', '20000000-0000-4000-8000-000000000002', 'D', 'Kahn topological sort', 0.0000, NULL, FALSE, 4),
-- Q03 Options
('30000000-0000-4000-8000-000000000009', '20000000-0000-4000-8000-000000000003', 'A', 'Virtual Threads (Thread.ofVirtual())', 1.0000, NULL, TRUE, 1),
('30000000-0000-4000-8000-000000000010', '20000000-0000-4000-8000-000000000003', 'B', 'Daemon OS ThreadGroups', 0.0000, NULL, FALSE, 2),
('30000000-0000-4000-8000-000000000011', '20000000-0000-4000-8000-000000000003', 'C', 'TimerTask singletons', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000003', 'D', 'ThreadLocal pools', 0.0000, NULL, FALSE, 4),
-- Q04 Options
('30000000-0000-4000-8000-000000000013', '20000000-0000-4000-8000-000000000004', 'A', 'Sequential linked traversal', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000014', '20000000-0000-4000-8000-000000000004', 'B', 'Direct array bucket indexing via hash spread + red-black tree bins', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000015', '20000000-0000-4000-8000-000000000004', 'C', 'Binary search over sorted keys', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000016', '20000000-0000-4000-8000-000000000004', 'D', 'LRU cache eviction on every read', 0.0000, NULL, FALSE, 4),
-- Q05 Options
('30000000-0000-4000-8000-000000000017', '20000000-0000-4000-8000-000000000005', 'A', 'READ UNCOMMITTED', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000018', '20000000-0000-4000-8000-000000000005', 'B', 'READ COMMITTED', 0.0000, NULL, FALSE, 2),
('30000000-0000-4000-8000-000000000019', '20000000-0000-4000-8000-000000000005', 'C', 'SERIALIZABLE (SSI)', 1.0000, NULL, TRUE, 3),
('30000000-0000-4000-8000-000000000020', '20000000-0000-4000-8000-000000000005', 'D', 'AUTOCOMMIT', 0.0000, NULL, FALSE, 4),
-- Q06 Options
('30000000-0000-4000-8000-000000000021', '20000000-0000-4000-8000-000000000006', 'A', 'WHERE batch_code = ''CS-2026''', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000022', '20000000-0000-4000-8000-000000000006', 'B', 'WHERE batch_code = ''CS-2026'' AND composite_pri > 80', 0.0000, NULL, FALSE, 2),
('30000000-0000-4000-8000-000000000023', '20000000-0000-4000-8000-000000000006', 'C', 'WHERE created_at >= CURRENT_DATE', 1.0000, NULL, TRUE, 3),
('30000000-0000-4000-8000-000000000024', '20000000-0000-4000-8000-000000000006', 'D', 'WHERE batch_code = ''CS-2026'' AND composite_pri = 85 AND created_at < CURRENT_DATE', 0.0000, NULL, FALSE, 4),
-- Q07 Options
('30000000-0000-4000-8000-000000000025', '20000000-0000-4000-8000-000000000007', 'A', 'Mutual Exclusion', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000026', '20000000-0000-4000-8000-000000000007', 'B', 'Hold and Wait', 0.0000, NULL, FALSE, 2),
('30000000-0000-4000-8000-000000000027', '20000000-0000-4000-8000-000000000007', 'C', 'Starvation-Free Scheduling', 1.0000, NULL, TRUE, 3),
('30000000-0000-4000-8000-000000000028', '20000000-0000-4000-8000-000000000007', 'D', 'Circular Wait', 0.0000, NULL, FALSE, 4),
-- Q08 Options
('30000000-0000-4000-8000-000000000029', '20000000-0000-4000-8000-000000000008', 'A', 'POST / 201 Created', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000030', '20000000-0000-4000-8000-000000000008', 'B', 'PUT / 204 No Content', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000031', '20000000-0000-4000-8000-000000000008', 'C', 'PATCH / 202 Accepted', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000032', '20000000-0000-4000-8000-000000000008', 'D', 'GET / 200 OK', 0.0000, NULL, FALSE, 4),

-- TRUE_FALSE Options (Q09 - Q13)
('30000000-0000-4000-8000-000000000033', '20000000-0000-4000-8000-000000000009', 'TRUE', 'True', 1.0000, NULL, TRUE, 1),
('30000000-0000-4000-8000-000000000034', '20000000-0000-4000-8000-000000000009', 'FALSE', 'False', 0.0000, NULL, FALSE, 2),
('30000000-0000-4000-8000-000000000035', '20000000-0000-4000-8000-000000000010', 'TRUE', 'True', 1.0000, NULL, TRUE, 1),
('30000000-0000-4000-8000-000000000036', '20000000-0000-4000-8000-000000000010', 'FALSE', 'False', 0.0000, NULL, FALSE, 2),
('30000000-0000-4000-8000-000000000037', '20000000-0000-4000-8000-000000000011', 'TRUE', 'True', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000038', '20000000-0000-4000-8000-000000000011', 'FALSE', 'False', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000039', '20000000-0000-4000-8000-000000000012', 'TRUE', 'True', 1.0000, NULL, TRUE, 1),
('30000000-0000-4000-8000-000000000040', '20000000-0000-4000-8000-000000000012', 'FALSE', 'False', 0.0000, NULL, FALSE, 2),
('30000000-0000-4000-8000-000000000041', '20000000-0000-4000-8000-000000000013', 'TRUE', 'True', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000042', '20000000-0000-4000-8000-000000000013', 'FALSE', 'False', 1.0000, NULL, TRUE, 2),

-- LIKERT_AGREEMENT Options (Q19 - Q22)
('30000000-0000-4000-8000-000000000043', '20000000-0000-4000-8000-000000000019', '1', 'Strongly Disagree', 0.1500, 'ANALYTICAL_RIGOR', FALSE, 1),
('30000000-0000-4000-8000-000000000044', '20000000-0000-4000-8000-000000000019', '2', 'Disagree', 0.3500, 'ANALYTICAL_RIGOR', FALSE, 2),
('30000000-0000-4000-8000-000000000045', '20000000-0000-4000-8000-000000000019', '3', 'Neutral', 0.6000, 'ANALYTICAL_RIGOR', FALSE, 3),
('30000000-0000-4000-8000-000000000046', '20000000-0000-4000-8000-000000000019', '4', 'Agree', 0.8500, 'ANALYTICAL_RIGOR', FALSE, 4),
('30000000-0000-4000-8000-000000000047', '20000000-0000-4000-8000-000000000019', '5', 'Strongly Agree', 1.0000, 'ANALYTICAL_RIGOR', TRUE, 5),

('30000000-0000-4000-8000-000000000048', '20000000-0000-4000-8000-000000000020', '1', 'Strongly Disagree', 0.1500, 'COLLABORATION', FALSE, 1),
('30000000-0000-4000-8000-000000000049', '20000000-0000-4000-8000-000000000020', '2', 'Disagree', 0.3500, 'COLLABORATION', FALSE, 2),
('30000000-0000-4000-8000-000000000050', '20000000-0000-4000-8000-000000000020', '3', 'Neutral', 0.6000, 'COLLABORATION', FALSE, 3),
('30000000-0000-4000-8000-000000000051', '20000000-0000-4000-8000-000000000020', '4', 'Agree', 0.8500, 'COLLABORATION', FALSE, 4),
('30000000-0000-4000-8000-000000000052', '20000000-0000-4000-8000-000000000020', '5', 'Strongly Agree', 1.0000, 'COLLABORATION', TRUE, 5),

('30000000-0000-4000-8000-000000000053', '20000000-0000-4000-8000-000000000021', '1', 'Strongly Disagree', 0.1500, 'SYSTEMS_THINKING', FALSE, 1),
('30000000-0000-4000-8000-000000000054', '20000000-0000-4000-8000-000000000021', '2', 'Disagree', 0.3500, 'SYSTEMS_THINKING', FALSE, 2),
('30000000-0000-4000-8000-000000000055', '20000000-0000-4000-8000-000000000021', '3', 'Neutral', 0.6000, 'SYSTEMS_THINKING', FALSE, 3),
('30000000-0000-4000-8000-000000000056', '20000000-0000-4000-8000-000000000021', '4', 'Agree', 0.8500, 'SYSTEMS_THINKING', FALSE, 4),
('30000000-0000-4000-8000-000000000057', '20000000-0000-4000-8000-000000000021', '5', 'Strongly Agree', 1.0000, 'SYSTEMS_THINKING', TRUE, 5),

('30000000-0000-4000-8000-000000000058', '20000000-0000-4000-8000-000000000022', '1', 'Strongly Disagree', 0.1500, 'OWNERSHIP', FALSE, 1),
('30000000-0000-4000-8000-000000000059', '20000000-0000-4000-8000-000000000022', '2', 'Disagree', 0.3500, 'OWNERSHIP', FALSE, 2),
('30000000-0000-4000-8000-000000000060', '20000000-0000-4000-8000-000000000022', '3', 'Neutral', 0.6000, 'OWNERSHIP', FALSE, 3),
('30000000-0000-4000-8000-000000000061', '20000000-0000-4000-8000-000000000022', '4', 'Agree', 0.8500, 'OWNERSHIP', FALSE, 4),
('30000000-0000-4000-8000-000000000062', '20000000-0000-4000-8000-000000000022', '5', 'Strongly Agree', 1.0000, 'OWNERSHIP', TRUE, 5),

-- PERSONALITY_TRAIT Options (Q23 - Q26)
('30000000-0000-4000-8000-000000000063', '20000000-0000-4000-8000-000000000023', 'A', 'Wait until the upstream vendor resolves the schema on their timeline', 0.2500, 'OWNERSHIP', FALSE, 1),
('30000000-0000-4000-8000-000000000064', '20000000-0000-4000-8000-000000000023', 'B', 'Wrap the payload behind a defensive adapter, add regression tests, and alert stakeholders', 1.0000, 'OWNERSHIP', TRUE, 2),
('30000000-0000-4000-8000-000000000065', '20000000-0000-4000-8000-000000000023', 'C', 'Patch the UI directly with null-checks without documenting the upstream break', 0.5500, 'OWNERSHIP', FALSE, 3),
('30000000-0000-4000-8000-000000000066', '20000000-0000-4000-8000-000000000023', 'D', 'Disable the integration feature quietly until after release', 0.3000, 'OWNERSHIP', FALSE, 4),

('30000000-0000-4000-8000-000000000067', '20000000-0000-4000-8000-000000000024', 'A', 'Restart the server repeatedly hoping the race condition disappears', 0.1500, 'ANALYTICAL_RIGOR', FALSE, 1),
('30000000-0000-4000-8000-000000000068', '20000000-0000-4000-8000-000000000024', 'B', 'Add thread dumps and correlated trace IDs, then reproduce with a deterministic stress test', 1.0000, 'ANALYTICAL_RIGOR', TRUE, 2),
('30000000-0000-4000-8000-000000000069', '20000000-0000-4000-8000-000000000024', 'C', 'Add synchronized everywhere in the package without profiling contention', 0.4500, 'ANALYTICAL_RIGOR', FALSE, 3),
('30000000-0000-4000-8000-000000000070', '20000000-0000-4000-8000-000000000024', 'D', 'Reassign the ticket to QA to gather more clicks', 0.2000, 'ANALYTICAL_RIGOR', FALSE, 4),

('30000000-0000-4000-8000-000000000071', '20000000-0000-4000-8000-000000000025', 'A', 'Defer immediately without discussing read/write ratios', 0.4000, 'COLLABORATION', FALSE, 1),
('30000000-0000-4000-8000-000000000072', '20000000-0000-4000-8000-000000000025', 'B', 'Present EXPLAIN ANALYZE query plans and storage trade-offs to align on an evidence-backed choice', 1.0000, 'COLLABORATION', TRUE, 2),
('30000000-0000-4000-8000-000000000073', '20000000-0000-4000-8000-000000000025', 'C', 'Implement your preferred schema silently and ask for forgiveness later', 0.1500, 'COLLABORATION', FALSE, 3),
('30000000-0000-4000-8000-000000000074', '20000000-0000-4000-8000-000000000025', 'D', 'Ask another teammate to mediate without sharing metrics', 0.5000, 'COLLABORATION', FALSE, 4),

('30000000-0000-4000-8000-000000000075', '20000000-0000-4000-8000-000000000026', 'A', 'Refuse scope adjustments mid-sprint regardless of business urgency', 0.2000, 'ADAPTABILITY', FALSE, 1),
('30000000-0000-4000-8000-000000000076', '20000000-0000-4000-8000-000000000026', 'B', 'Assess migration effort, isolate the export adapter behind an interface, and revise milestone ETA transparently', 1.0000, 'ADAPTABILITY', TRUE, 2),
('30000000-0000-4000-8000-000000000077', '20000000-0000-4000-8000-000000000026', 'C', 'Rush a hard-coded CSV export while skipping schema tests', 0.5000, 'ADAPTABILITY', FALSE, 3),
('30000000-0000-4000-8000-000000000078', '20000000-0000-4000-8000-000000000026', 'D', 'Work overtime silently without updating sprint estimates', 0.6000, 'ADAPTABILITY', FALSE, 4),

-- BEHAVIORAL_SCENARIO Options (Q27 - Q31)
('30000000-0000-4000-8000-000000000079', '20000000-0000-4000-8000-000000000027', 'A', 'Increase max pool size to 500 without fixing the leak', 0.2500, 'SYSTEMS_THINKING', FALSE, 1),
('30000000-0000-4000-8000-000000000080', '20000000-0000-4000-8000-000000000027', 'B', 'Wrap Connection/Statement/ResultSet in try-with-resources, re-run concurrency tests, and document the fix', 1.0000, 'OWNERSHIP', TRUE, 2),
('30000000-0000-4000-8000-000000000081', '20000000-0000-4000-8000-000000000027', 'C', 'Restart the database right before the demo and hope it holds', 0.1500, 'OWNERSHIP', FALSE, 3),
('30000000-0000-4000-8000-000000000082', '20000000-0000-4000-8000-000000000027', 'D', 'Disable the report endpoint temporarily', 0.4000, 'ADAPTABILITY', FALSE, 4),

('30000000-0000-4000-8000-000000000083', '20000000-0000-4000-8000-000000000028', 'A', 'Offer a focused pairing session to walk through the join plan and unblock the team milestone', 1.0000, 'COLLABORATION', TRUE, 1),
('30000000-0000-4000-8000-000000000084', '20000000-0000-4000-8000-000000000028', 'B', 'Start polishing unrelated UI colors while waiting for them', 0.3000, 'COLLABORATION', FALSE, 2),
('30000000-0000-4000-8000-000000000085', '20000000-0000-4000-8000-000000000028', 'C', 'Rewrite their entire module yourself overnight without telling them', 0.4500, 'COLLABORATION', FALSE, 3),
('30000000-0000-4000-8000-000000000086', '20000000-0000-4000-8000-000000000028', 'D', 'Escalate immediately to management before offering help', 0.2500, 'COLLABORATION', FALSE, 4),

('30000000-0000-4000-8000-000000000087', '20000000-0000-4000-8000-000000000029', 'A', 'Leave the snippet as-is since it compiles locally', 0.0000, 'OWNERSHIP', FALSE, 1),
('30000000-0000-4000-8000-000000000088', '20000000-0000-4000-8000-000000000029', 'B', 'Re-implement cleanly with null-safety tests or verify permissive licensing and log provenance', 1.0000, 'OWNERSHIP', TRUE, 2),
('30000000-0000-4000-8000-000000000089', '20000000-0000-4000-8000-000000000029', 'C', 'Add a TODO comment to check licensing after release', 0.3500, 'OWNERSHIP', FALSE, 3),
('30000000-0000-4000-8000-000000000090', '20000000-0000-4000-8000-000000000029', 'D', 'Suppress null exceptions in a broad catch block', 0.1000, 'OWNERSHIP', FALSE, 4),

('30000000-0000-4000-8000-000000000091', '20000000-0000-4000-8000-000000000030', 'A', 'Ship decorative animations first and test rollbacks manually after demo', 0.2000, 'ANALYTICAL_RIGOR', FALSE, 1),
('30000000-0000-4000-8000-000000000092', '20000000-0000-4000-8000-000000000030', 'B', 'Prioritize automated rollback integration tests to guarantee zero corrupt database state', 1.0000, 'ANALYTICAL_RIGOR', TRUE, 2),
('30000000-0000-4000-8000-000000000093', '20000000-0000-4000-8000-000000000030', 'C', 'Split time evenly and leave both incomplete', 0.4000, 'ANALYTICAL_RIGOR', FALSE, 3),
('30000000-0000-4000-8000-000000000094', '20000000-0000-4000-8000-000000000030', 'D', 'Remove rollback logic to simplify the code', 0.0000, 'ANALYTICAL_RIGOR', FALSE, 4),

('30000000-0000-4000-8000-000000000095', '20000000-0000-4000-8000-000000000031', 'A', 'Tell them to increase -Xss JVM stack size in production', 0.4500, 'SYSTEMS_THINKING', FALSE, 1),
('30000000-0000-4000-8000-000000000096', '20000000-0000-4000-8000-000000000031', 'B', 'Explain JVM frame depth limits and pair on refactoring to an iterative ArrayDeque/Stack traversal', 1.0000, 'COLLABORATION', TRUE, 2),
('30000000-0000-4000-8000-000000000097', '20000000-0000-4000-8000-000000000031', 'C', 'Replace DFS with random sampling', 0.0000, 'COLLABORATION', FALSE, 3),
('30000000-0000-4000-8000-000000000098', '20000000-0000-4000-8000-000000000031', 'D', 'Catch StackOverflowError and return partial nodes', 0.1500, 'COLLABORATION', FALSE, 4),

-- TECH_STACK_CASE Options (Q32 - Q36)
('30000000-0000-4000-8000-000000000099', '20000000-0000-4000-8000-000000000032', 'A', 'Single synchronized servlet writing unindexed JSON blobs to disk', 0.1000, 'SYSTEMS_THINKING', FALSE, 1),
('30000000-0000-4000-8000-000000000100', '20000000-0000-4000-8000-000000000032', 'B', 'Idempotent submission tokens + Kafka/Redis write-behind buffer draining into pooled PostgreSQL batch transactions', 1.0000, 'SYSTEMS_THINKING', TRUE, 2),
('30000000-0000-4000-8000-000000000101', '20000000-0000-4000-8000-000000000032', 'C', 'Client-side localStorage only with manual email uploads', 0.2000, 'SYSTEMS_THINKING', FALSE, 3),
('30000000-0000-4000-8000-000000000102', '20000000-0000-4000-8000-000000000032', 'D', 'Direct PostgreSQL writes with SERIALIZABLE isolation and no connection pooling', 0.3500, 'SYSTEMS_THINKING', FALSE, 4),

('30000000-0000-4000-8000-000000000103', '20000000-0000-4000-8000-000000000033', 'A', 'Upgrade JVM heap to 32GB immediately', 0.1500, 'ANALYTICAL_RIGOR', FALSE, 1),
('30000000-0000-4000-8000-000000000104', '20000000-0000-4000-8000-000000000033', 'B', 'Inspect slow query logs, N+1 loops, and long-held connections inside transactions blocking HikariCP', 1.0000, 'ANALYTICAL_RIGOR', TRUE, 2),
('30000000-0000-4000-8000-000000000105', '20000000-0000-4000-8000-000000000033', 'C', 'Disable HTTPS TLS termination to save CPU', 0.0500, 'ANALYTICAL_RIGOR', FALSE, 3),
('30000000-0000-4000-8000-000000000106', '20000000-0000-4000-8000-000000000033', 'D', 'Switch JSON serializer without profiling DB wait time', 0.2500, 'ANALYTICAL_RIGOR', FALSE, 4),

('30000000-0000-4000-8000-000000000107', '20000000-0000-4000-8000-000000000034', 'A', 'Embed raw JDBC SQL directly inside JavaFX Button click handlers', 0.0500, 'SYSTEMS_THINKING', FALSE, 1),
('30000000-0000-4000-8000-000000000108', '20000000-0000-4000-8000-000000000034', 'B', 'Introduce a clean PlacementRepository interface seam with shared ANSI/PostgreSQL SQL and dual Supabase/H2 adapters', 1.0000, 'SYSTEMS_THINKING', TRUE, 2),
('30000000-0000-4000-8000-000000000109', '20000000-0000-4000-8000-000000000034', 'C', 'Maintain two separate copies of all domain and UI classes for H2 vs Postgres', 0.2000, 'SYSTEMS_THINKING', FALSE, 3),
('30000000-0000-4000-8000-000000000110', '20000000-0000-4000-8000-000000000034', 'D', 'Store everything in CSV files instead of a relational schema', 0.1500, 'SYSTEMS_THINKING', FALSE, 4),

('30000000-0000-4000-8000-000000000111', '20000000-0000-4000-8000-000000000035', 'A', 'Run Thread.sleep() inside the JavaFX Application Thread', 0.0500, 'SYSTEMS_THINKING', FALSE, 1),
('30000000-0000-4000-8000-000000000112', '20000000-0000-4000-8000-000000000035', 'B', 'Maintain synchronized countdown state on the worker thread and dispatch UI updates via Platform.runLater()', 1.0000, 'SYSTEMS_THINKING', TRUE, 2),
('30000000-0000-4000-8000-000000000113', '20000000-0000-4000-8000-000000000035', 'C', 'Suppress IllegalStateException inside an empty catch block', 0.0000, 'SYSTEMS_THINKING', FALSE, 3),
('30000000-0000-4000-8000-000000000114', '20000000-0000-4000-8000-000000000035', 'D', 'Poll the database every 10ms on the FX thread', 0.1500, 'SYSTEMS_THINKING', FALSE, 4),

('30000000-0000-4000-8000-000000000115', '20000000-0000-4000-8000-000000000036', 'A', 'Replace correlated subqueries with a window-function CTE (ROW_NUMBER / DENSE_RANK) and a covering composite index', 1.0000, 'SYSTEMS_THINKING', TRUE, 1),
('30000000-0000-4000-8000-000000000116', '20000000-0000-4000-8000-000000000036', 'B', 'Fetch all 50,000 rows into Java and sort with bubble sort', 0.0500, 'SYSTEMS_THINKING', FALSE, 2),
('30000000-0000-4000-8000-000000000117', '20000000-0000-4000-8000-000000000036', 'C', 'Drop all foreign key constraints to speed up SELECTs', 0.1000, 'SYSTEMS_THINKING', FALSE, 3),
('30000000-0000-4000-8000-000000000118', '20000000-0000-4000-8000-000000000036', 'D', 'Run SELECT * in a loop per student', 0.0500, 'SYSTEMS_THINKING', FALSE, 4)
ON CONFLICT DO NOTHING;

-- 4. ASSESSMENT BLUEPRINTS (2 Blueprints)
INSERT INTO assessment_blueprints (id, title, description, duration_seconds, test_weight_pct, portfolio_weight_pct, passing_pri, published) VALUES
('40000000-0000-4000-8000-000000000001', 'Meridian Full-Stack Placement Readiness Assessment', 'Comprehensive 30-item weighted evaluation spanning DSA, Core Java 21, PostgreSQL DBMS, Operating Systems, System Design, Web Backend, and Behavioral readiness.', 2700, 70.00, 30.00, 65.00, TRUE),
('40000000-0000-4000-8000-000000000002', 'Core Systems & Behavioral Sprint', 'Focused 14-item rapid readiness diagnostic covering core systems, concurrency, SQL transactions, and architectural judgment.', 1200, 75.00, 25.00, 60.00, TRUE)
ON CONFLICT DO NOTHING;

-- Blueprint 1 Mappings (30 questions across all 7 types)
INSERT INTO blueprint_questions (blueprint_id, question_id, display_order) VALUES
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000001', 1),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000002', 2),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000003', 3),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000004', 4),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000005', 5),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000006', 6),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000007', 7),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000008', 8),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000009', 9),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000010', 10),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000011', 11),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000012', 12),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000013', 13),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000014', 14),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000015', 15),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000016', 16),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000017', 17),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000018', 18),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000019', 19),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000020', 20),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000023', 21),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000024', 22),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000027', 23),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000028', 24),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000030', 25),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000032', 26),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000033', 27),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000034', 28),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000035', 29),
('40000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000036', 30)
ON CONFLICT DO NOTHING;

-- Blueprint 2 Mappings (14 questions)
INSERT INTO blueprint_questions (blueprint_id, question_id, display_order) VALUES
('40000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000001', 1),
('40000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000003', 2),
('40000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000005', 3),
('40000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000007', 4),
('40000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000011', 5),
('40000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000012', 6),
('40000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000015', 7),
('40000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000017', 8),
('40000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000021', 9),
('40000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000025', 10),
('40000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000026', 11),
('40000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000029', 12),
('40000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000031', 13),
('40000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000034', 14)
ON CONFLICT DO NOTHING;

-- 5. COMPANIES (10 Companies) & ROLES (18 Roles)
INSERT INTO companies (id, name, tier, industry, hiring_cycle, overview) VALUES
('50000000-0000-4000-8000-000000000001', 'Atlassian', 'TIER_1_PRODUCT', 'Developer Collaboration', '2026 Campus', 'Global engineering teams building Jira, Confluence, and Bitbucket at high reliability.'),
('50000000-0000-4000-8000-000000000002', 'Stripe', 'TIER_1_FINTECH', 'Payments Infrastructure', '2026 Campus', 'Financial APIs and high-consistency distributed ledgers serving internet commerce.'),
('50000000-0000-4000-8000-000000000003', 'Razorpay', 'TIER_1_FINTECH', 'Payments & Banking', '2026 Campus', 'Full-stack payments gateway and business banking rails across India.'),
('50000000-0000-4000-8000-000000000004', 'Google Cloud India', 'FAANG_CLOUD', 'Cloud Infrastructure', '2026 Campus', 'Cloud storage, distributed compute, and Kubernetes control-plane engineering.'),
('50000000-0000-4000-8000-000000000005', 'Microsoft IDC', 'FAANG_CLOUD', 'Enterprise Cloud & AI', '2026 Campus', 'Azure systems, developer tools, and enterprise productivity platforms.'),
('50000000-0000-4000-8000-000000000006', 'Zoho Corp', 'PRODUCT_CORE', 'SaaS Suite', '2026 Campus', 'Deep Java and PostgreSQL SaaS engineering with strong systems fundamentals.'),
('50000000-0000-4000-8000-000000000007', 'Zerodha', 'FINTECH_SCALE', 'Capital Markets', '2026 Off-Campus', 'Low-latency brokerage systems built by lean, high-ownership engineering teams.'),
('50000000-0000-4000-8000-000000000008', 'Postman', 'TIER_1_PRODUCT', 'API Platform', '2026 Campus', 'Collaborative API design, testing, and observability workspace for developers.'),
('50000000-0000-4000-8000-000000000009', 'Accenture Technology', 'ENTERPRISE_CONSULTING', 'Cloud & Digital', '2026 Campus', 'Enterprise backend modernization, Java microservices, and cloud migrations.'),
('50000000-0000-4000-8000-000000000010', 'Infosys Specialist', 'ENTERPRISE_CORE', 'Digital Engineering', '2026 Campus', 'Specialist Programmer track focused on algorithms, Java, and relational systems.')
ON CONFLICT DO NOTHING;

INSERT INTO company_roles (id, company_id, role_title, min_pri, min_cgpa, preferred_project_type, required_stack, ctc_band, recommended_courses) VALUES
('60000000-0000-4000-8000-000000000001', '50000000-0000-4000-8000-000000000001', 'SDE-1 Backend', 80.00, 7.50, 'BACKEND_API', 'Java, PostgreSQL, Microservices', '28 - 34 LPA', 'Distributed Transactions Lab; Graph & Tree Mastery'),
('60000000-0000-4000-8000-000000000002', '50000000-0000-4000-8000-000000000001', 'Platform Reliability Intern', 72.00, 7.20, 'SYSTEMS_INFRA', 'Java, Linux, Docker', '1.1L / mo', 'OS Concurrency & Profiling; Observability Foundations'),
('60000000-0000-4000-8000-000000000003', '50000000-0000-4000-8000-000000000002', 'Payments Systems Engineer', 86.00, 8.00, 'BACKEND_API', 'Java, PostgreSQL, Distributed Systems', '36 - 44 LPA', 'Idempotent API Design; PostgreSQL SSI & Indexing'),
('60000000-0000-4000-8000-000000000004', '50000000-0000-4000-8000-000000000002', 'Full-Stack Product Engineer', 81.00, 7.50, 'FULL_STACK_SYSTEM', 'TypeScript, Java, PostgreSQL', '32 - 38 LPA', 'Full-Stack Checkout Architecture; Clean API Seams'),
('60000000-0000-4000-8000-000000000005', '50000000-0000-4000-8000-000000000003', 'SDE-1 Core Payments', 76.00, 7.00, 'BACKEND_API', 'Java, Spring Boot, Redis, PostgreSQL', '20 - 25 LPA', 'High-Throughput Pooling; SQL Window Analytics'),
('60000000-0000-4000-8000-000000000006', '50000000-0000-4000-8000-000000000003', 'API Integration Engineer', 68.00, 6.80, 'FULL_STACK_SYSTEM', 'REST, Java, SQL', '15 - 19 LPA', 'REST Idempotency & Webhook Security'),
('60000000-0000-4000-8000-000000000007', '50000000-0000-4000-8000-000000000004', 'Cloud Systems Associate', 88.00, 8.20, 'SYSTEMS_INFRA', 'Java, Go, Kubernetes, Linux', '35 - 45 LPA', 'Advanced Graph Algorithms; Linux Kernel & Virtual Memory'),
('60000000-0000-4000-8000-000000000008', '50000000-0000-4000-8000-000000000004', 'Data Pipeline Engineer', 82.00, 7.80, 'DATA_ML_PIPELINE', 'SQL, Java, Distributed Compute', '30 - 38 LPA', 'Query Optimization & Partitioned Storage'),
('60000000-0000-4000-8000-000000000009', '50000000-0000-4000-8000-000000000005', 'Software Engineer (Azure Core)', 84.00, 8.00, 'SYSTEMS_INFRA', 'Java, C#, Distributed Systems', '32 - 42 LPA', 'Concurrency & Deadlock Prevention; Cloud Reliability'),
('60000000-0000-4000-8000-000000000010', '50000000-0000-4000-8000-000000000005', 'Desktop & Tooling Engineer', 74.00, 7.50, 'DESKTOP_NATIVE', 'JavaFX, Java 21, SQL', '24 - 30 LPA', 'Desktop Rendering & Responsive Threading'),
('60000000-0000-4000-8000-000000000011', '50000000-0000-4000-8000-000000000006', 'Member Technical Staff (Java)', 69.00, 6.50, 'DESKTOP_NATIVE', 'Core Java, JDBC, PostgreSQL', '10 - 14 LPA', 'Core Java Internals & Raw JDBC Mastery'),
('60000000-0000-4000-8000-000000000012', '50000000-0000-4000-8000-000000000006', 'Database Internals Associate', 73.00, 7.00, 'BACKEND_API', 'PostgreSQL, Java, OS', '12 - 16 LPA', 'B-Tree Indexing & MVCC Isolation Deep Dive'),
('60000000-0000-4000-8000-000000000013', '50000000-0000-4000-8000-000000000007', 'FOSS & Backend Engineer', 79.00, 6.50, 'OPEN_SOURCE_CONTRIBUTION', 'Go, PostgreSQL, Linux', '22 - 28 LPA', 'Open-Source Maintainership; High-Consistency Postgres'),
('60000000-0000-4000-8000-000000000014', '50000000-0000-4000-8000-000000000008', 'API Platform Engineer', 75.00, 7.00, 'FULL_STACK_SYSTEM', 'HTTP, Node/Java, PostgreSQL', '20 - 26 LPA', 'API Contract Design & Observability'),
('60000000-0000-4000-8000-000000000015', '50000000-0000-4000-8000-000000000008', 'Developer Advocate Intern', 66.00, 6.80, 'OPEN_SOURCE_CONTRIBUTION', 'REST, OpenAPI, Java', '85k / mo', 'Technical Writing & Sample App Engineering'),
('60000000-0000-4000-8000-000000000016', '50000000-0000-4000-8000-000000000009', 'Advanced App Engineering Analyst', 58.00, 6.50, 'FULL_STACK_SYSTEM', 'Java, SQL, REST', '6.5 - 9 LPA', 'Core Java OOP & Relational CRUD'),
('60000000-0000-4000-8000-000000000017', '50000000-0000-4000-8000-000000000010', 'Specialist Programmer', 64.00, 6.50, 'BACKEND_API', 'DSA, Java, DBMS', '9.5 - 12 LPA', 'Problem Solving in Graphs & Dynamic Programming'),
('60000000-0000-4000-8000-000000000018', '50000000-0000-4000-8000-000000000010', 'Digital Specialist Engineer', 55.00, 6.00, 'FULL_STACK_SYSTEM', 'Java, Web Backend, SQL', '6.25 - 8 LPA', 'Java Foundations & Database Normalization')
ON CONFLICT DO NOTHING;

-- Role Topic Cutoffs
INSERT INTO role_topic_cutoffs (id, role_id, topic_domain, min_topic_pct) VALUES
('70000000-0000-4000-8000-000000000001', '60000000-0000-4000-8000-000000000001', 'DSA', 78.00),
('70000000-0000-4000-8000-000000000002', '60000000-0000-4000-8000-000000000001', 'CORE_JAVA', 75.00),
('70000000-0000-4000-8000-000000000003', '60000000-0000-4000-8000-000000000001', 'SYSTEM_DESIGN', 72.00),
('70000000-0000-4000-8000-000000000004', '60000000-0000-4000-8000-000000000002', 'OPERATING_SYSTEMS', 75.00),
('70000000-0000-4000-8000-000000000005', '60000000-0000-4000-8000-000000000002', 'CORE_JAVA', 70.00),
('70000000-0000-4000-8000-000000000006', '60000000-0000-4000-8000-000000000003', 'DSA', 82.00),
('70000000-0000-4000-8000-000000000007', '60000000-0000-4000-8000-000000000003', 'DBMS', 80.00),
('70000000-0000-4000-8000-000000000008', '60000000-0000-4000-8000-000000000003', 'SYSTEM_DESIGN', 80.00),
('70000000-0000-4000-8000-000000000009', '60000000-0000-4000-8000-000000000004', 'WEB_BACKEND', 78.00),
('70000000-0000-4000-8000-000000000010', '60000000-0000-4000-8000-000000000004', 'DBMS', 75.00),
('70000000-0000-4000-8000-000000000011', '60000000-0000-4000-8000-000000000005', 'CORE_JAVA', 74.00),
('70000000-0000-4000-8000-000000000012', '60000000-0000-4000-8000-000000000005', 'DBMS', 74.00),
('70000000-0000-4000-8000-000000000013', '60000000-0000-4000-8000-000000000005', 'WEB_BACKEND', 70.00),
('70000000-0000-4000-8000-000000000014', '60000000-0000-4000-8000-000000000006', 'WEB_BACKEND', 65.00),
('70000000-0000-4000-8000-000000000015', '60000000-0000-4000-8000-000000000006', 'BEHAVIORAL', 68.00),
('70000000-0000-4000-8000-000000000016', '60000000-0000-4000-8000-000000000007', 'DSA', 85.00),
('70000000-0000-4000-8000-000000000017', '60000000-0000-4000-8000-000000000007', 'OPERATING_SYSTEMS', 80.00),
('70000000-0000-4000-8000-000000000018', '60000000-0000-4000-8000-000000000007', 'SYSTEM_DESIGN', 80.00),
('70000000-0000-4000-8000-000000000019', '60000000-0000-4000-8000-000000000008', 'DBMS', 78.00),
('70000000-0000-4000-8000-000000000020', '60000000-0000-4000-8000-000000000008', 'DSA', 76.00),
('70000000-0000-4000-8000-000000000021', '60000000-0000-4000-8000-000000000009', 'OPERATING_SYSTEMS', 78.00),
('70000000-0000-4000-8000-000000000022', '60000000-0000-4000-8000-000000000009', 'SYSTEM_DESIGN', 78.00),
('70000000-0000-4000-8000-000000000023', '60000000-0000-4000-8000-000000000010', 'CORE_JAVA', 75.00),
('70000000-0000-4000-8000-000000000024', '60000000-0000-4000-8000-000000000010', 'BEHAVIORAL', 70.00),
('70000000-0000-4000-8000-000000000025', '60000000-0000-4000-8000-000000000011', 'CORE_JAVA', 72.00),
('70000000-0000-4000-8000-000000000026', '60000000-0000-4000-8000-000000000011', 'DBMS', 65.00),
('70000000-0000-4000-8000-000000000027', '60000000-0000-4000-8000-000000000012', 'DBMS', 78.00),
('70000000-0000-4000-8000-000000000028', '60000000-0000-4000-8000-000000000012', 'OPERATING_SYSTEMS', 68.00),
('70000000-0000-4000-8000-000000000029', '60000000-0000-4000-8000-000000000013', 'SYSTEM_DESIGN', 74.00),
('70000000-0000-4000-8000-000000000030', '60000000-0000-4000-8000-000000000013', 'DBMS', 75.00),
('70000000-0000-4000-8000-000000000031', '60000000-0000-4000-8000-000000000014', 'WEB_BACKEND', 74.00),
('70000000-0000-4000-8000-000000000032', '60000000-0000-4000-8000-000000000014', 'BEHAVIORAL', 70.00),
('70000000-0000-4000-8000-000000000033', '60000000-0000-4000-8000-000000000015', 'BEHAVIORAL', 72.00),
('70000000-0000-4000-8000-000000000034', '60000000-0000-4000-8000-000000000016', 'CORE_JAVA', 55.00),
('70000000-0000-4000-8000-000000000035', '60000000-0000-4000-8000-000000000016', 'DBMS', 52.00),
('70000000-0000-4000-8000-000000000036', '60000000-0000-4000-8000-000000000017', 'DSA', 64.00),
('70000000-0000-4000-8000-000000000037', '60000000-0000-4000-8000-000000000017', 'CORE_JAVA', 60.00),
('70000000-0000-4000-8000-000000000038', '60000000-0000-4000-8000-000000000018', 'WEB_BACKEND', 50.00),
('70000000-0000-4000-8000-000000000039', '60000000-0000-4000-8000-000000000018', 'DBMS', 50.00)
ON CONFLICT DO NOTHING;

-- 6. PORTFOLIO PROJECTS (15 Proof-of-Work Artifacts across Demo Student and Batch Peers)
INSERT INTO portfolio_projects (id, user_id, title, project_type, tech_stack, summary, repo_url, live_demo_url, proof_evidence, complexity_score, verified_by_admin, computed_score) VALUES
('80000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000002', 'Distributed Ledger Settlement Engine', 'BACKEND_API', 'Java 21, PostgreSQL, Redis, Docker', 'Idempotent double-entry payment ledger with serializable Postgres transactions and replay-safe webhook delivery.', 'https://github.com/aarav-sharma/ledger-settlement', 'https://ledger-demo.agrelius.dev', 'Load-tested at 1,800 TPS with zero balance drift across 10k concurrent transfers.', 9, TRUE, 88.50),
('80000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000002', 'Meridian FX Telemetry Desktop', 'DESKTOP_NATIVE', 'JavaFX 21, JDBC, H2, OpenPDF', 'Desktop readiness analytics suite featuring custom PixelBuffer glass rendering and stream-based PDF export.', 'https://github.com/aarav-sharma/meridian-fx', NULL, '42 JUnit 5 tests passing on Java 21 with H2 PostgreSQL compatibility.', 8, FALSE, 71.00),
('80000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000003', 'RaftKV Consensus Store', 'SYSTEMS_INFRA', 'Go, Java, gRPC, Linux', 'Leader-elected replicated key-value engine implementing Raft log replication and snapshotting.', 'https://github.com/diya-nair/raft-kv', 'https://raftkv.diyanair.dev', 'Passes Jepsen-style partition chaos tests across 5-node local Docker cluster.', 10, TRUE, 95.00),
('80000000-0000-4000-8000-000000000004', '10000000-0000-4000-8000-000000000003', 'Postgres Index Advisor CLI', 'OPEN_SOURCE_CONTRIBUTION', 'PostgreSQL, Java, SQL', 'Parses EXPLAIN ANALYZE JSON plans to suggest composite B-Tree indexes for slow joins.', 'https://github.com/diya-nair/pg-index-advisor', 'https://pg-advisor.diyanair.dev', 'Merged 3 upstream PRs and documented benchmarks on 1M-row TPC-H queries.', 9, TRUE, 91.00),
('80000000-0000-4000-8000-000000000005', '10000000-0000-4000-8000-000000000004', 'Campus Placement Scheduler', 'FULL_STACK_SYSTEM', 'TypeScript, Java, PostgreSQL', 'Conflict-free interview slot allocator using bipartite matching and live SSE status updates.', 'https://github.com/rohan-k/campus-scheduler', 'https://scheduler.rohank.dev', 'Used in 2 mock campus drives with 340 candidate slots.', 8, TRUE, 84.00),
('80000000-0000-4000-8000-000000000006', '10000000-0000-4000-8000-000000000005', 'Realtime Fraud Feature Pipeline', 'DATA_ML_PIPELINE', 'Python, Kafka, PostgreSQL', 'Streaming window-aggregation pipeline scoring card anomalies under 45ms p99.', 'https://github.com/ananya-iyer/fraud-stream', 'https://fraud.ananya.dev', 'Benchmarked F1 0.94 on synthetic transaction stream.', 9, TRUE, 89.00),
('80000000-0000-4000-8000-000000000007', '10000000-0000-4000-8000-000000000006', 'Spring Auth Gateway', 'BACKEND_API', 'Java 21, Spring Boot, Redis', 'JWT rotation and sliding-window rate limiter gateway with Prometheus metrics.', 'https://github.com/vikram-d/auth-gateway', NULL, 'Integration suite tests token revocation and Redis failover.', 7, TRUE, 74.00),
('80000000-0000-4000-8000-000000000008', '10000000-0000-4000-8000-000000000007', 'Cloud Cost Optimizer', 'FULL_STACK_SYSTEM', 'Java, React, PostgreSQL', 'Detects idle Kubernetes pods and oversized RDS instances via weekly telemetry snapshots.', 'https://github.com/meera-j/cost-opt', 'https://costopt.meeraj.dev', 'Identified 28% simulated savings across sample cluster metrics.', 8, TRUE, 82.00),
('80000000-0000-4000-8000-000000000009', '10000000-0000-4000-8000-000000000008', 'TaskQueue Mini Broker', 'BACKEND_API', 'Java, Sockets, SQL', 'Persistent socket job queue with exponential backoff retries.', 'https://github.com/kabir-v/mini-broker', NULL, 'Handles 500 queued jobs across restart.', 6, FALSE, 56.00),
('80000000-0000-4000-8000-000000000010', '10000000-0000-4000-8000-000000000009', 'OpenAPI Diff Checker', 'OPEN_SOURCE_CONTRIBUTION', 'Java, OpenAPI, CLI', 'CLI tool detecting breaking REST contract changes in CI pull requests.', 'https://github.com/sanya-rao/openapi-diff', 'https://openapidiff.sanya.dev', '140 GitHub stars and 18 unit tests.', 7, TRUE, 78.00),
('80000000-0000-4000-8000-000000000011', '10000000-0000-4000-8000-000000000010', 'Quiz Note Organizer', 'FULL_STACK_SYSTEM', 'HTML, CSS, SQLite', 'Simple study flashcard web app for semester revision.', 'https://github.com/aditya-b/note-org', NULL, 'Basic CRUD demo video attached.', 4, FALSE, 42.00),
('80000000-0000-4000-8000-000000000012', '10000000-0000-4000-8000-000000000011', 'Observability Trace Collector', 'SYSTEMS_INFRA', 'Java 21, OpenTelemetry, Postgres', 'Lightweight OpenTelemetry span collector batching traces to PostgreSQL.', 'https://github.com/neha-p/otel-collector', 'https://otel.nehap.dev', 'Processes 4,000 spans/sec with bounded ring buffer.', 8, TRUE, 83.00),
('80000000-0000-4000-8000-000000000013', '10000000-0000-4000-8000-000000000012', 'Console Library Manager', 'DESKTOP_NATIVE', 'Java, File I/O', 'Command-line book borrowing ledger stored in local text files.', 'https://github.com/arjun-r/lib-cli', NULL, 'Manual test run screenshot.', 3, FALSE, 35.00),
('80000000-0000-4000-8000-000000000014', '10000000-0000-4000-8000-000000000004', 'K8s Manifest Linter', 'OPEN_SOURCE_CONTRIBUTION', 'Go, YAML, CLI', 'Validates resource limits and readiness probes across deployment YAML files.', 'https://github.com/rohan-k/k8s-lint', NULL, 'Runs as GitHub Action on sample microservices.', 7, FALSE, 68.00),
('80000000-0000-4000-8000-000000000015', '10000000-0000-4000-8000-000000000005', 'SQL Query Visualizer', 'DESKTOP_NATIVE', 'JavaFX, PostgreSQL', 'Visualizes relational join trees and cardinality estimates.', 'https://github.com/ananya-iyer/sql-viz', NULL, 'Verified during database systems coursework.', 8, TRUE, 80.00)
ON CONFLICT DO NOTHING;

-- 7. ATTEMPTS (11 Candidates with realistic scores across CS-2026)
INSERT INTO attempts (id, user_id, blueprint_id, started_at, submitted_at, elapsed_seconds, auto_submitted, test_score_pct, portfolio_score_pct, composite_pri, readiness_band) VALUES
('90000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000002', '40000000-0000-4000-8000-000000000001', '2026-11-20 09:30:00', '2026-11-20 10:08:40', 2320, FALSE, 74.50, 79.75, 76.08, 'PLACEMENT_READY'),
('90000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000003', '40000000-0000-4000-8000-000000000001', '2026-11-20 09:30:00', '2026-11-20 10:04:15', 2055, FALSE, 90.20, 93.00, 91.04, 'ELITE_READY'),
('90000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000004', '40000000-0000-4000-8000-000000000001', '2026-11-20 09:30:00', '2026-11-20 10:11:10', 2470, FALSE, 82.40, 76.00, 80.48, 'PLACEMENT_READY'),
('90000000-0000-4000-8000-000000000004', '10000000-0000-4000-8000-000000000005', '40000000-0000-4000-8000-000000000001', '2026-11-20 09:30:00', '2026-11-20 10:06:50', 2210, FALSE, 86.80, 84.50, 86.11, 'ELITE_READY'),
('90000000-0000-4000-8000-000000000005', '10000000-0000-4000-8000-000000000006', '40000000-0000-4000-8000-000000000001', '2026-11-20 09:30:00', '2026-11-20 10:14:20', 2660, FALSE, 69.00, 74.00, 70.50, 'PLACEMENT_READY'),
('90000000-0000-4000-8000-000000000006', '10000000-0000-4000-8000-000000000007', '40000000-0000-4000-8000-000000000001', '2026-11-20 09:30:00', '2026-11-20 10:09:05', 2345, FALSE, 77.60, 82.00, 78.92, 'PLACEMENT_READY'),
('90000000-0000-4000-8000-000000000007', '10000000-0000-4000-8000-000000000008', '40000000-0000-4000-8000-000000000001', '2026-11-20 09:30:00', '2026-11-20 10:15:00', 2700, TRUE, 61.50, 56.00, 59.85, 'DEVELOPING'),
('90000000-0000-4000-8000-000000000008', '10000000-0000-4000-8000-000000000009', '40000000-0000-4000-8000-000000000001', '2026-11-20 09:30:00', '2026-11-20 10:12:30', 2550, FALSE, 71.20, 78.00, 73.24, 'PLACEMENT_READY'),
('90000000-0000-4000-8000-000000000009', '10000000-0000-4000-8000-000000000010', '40000000-0000-4000-8000-000000000001', '2026-11-20 09:30:00', '2026-11-20 10:15:00', 2700, TRUE, 52.80, 42.00, 49.56, 'NEEDS_INTERVENTION'),
('90000000-0000-4000-8000-000000000010', '10000000-0000-4000-8000-000000000011', '40000000-0000-4000-8000-000000000001', '2026-11-20 09:30:00', '2026-11-20 10:10:15', 2415, FALSE, 75.40, 83.00, 77.68, 'PLACEMENT_READY'),
('90000000-0000-4000-8000-000000000011', '10000000-0000-4000-8000-000000000012', '40000000-0000-4000-8000-000000000001', '2026-11-20 09:30:00', '2026-11-20 10:15:00', 2700, TRUE, 45.00, 35.00, 42.00, 'NEEDS_INTERVENTION'),
-- Earlier historical attempt for Demo Candidate Aarav (enables multi-attempt TreeMap timeline!)
('90000000-0000-4000-8000-000000000012', '10000000-0000-4000-8000-000000000002', '40000000-0000-4000-8000-000000000002', '2026-11-12 14:00:00', '2026-11-12 14:18:20', 1100, FALSE, 64.00, 71.00, 65.75, 'DEVELOPING')
ON CONFLICT DO NOTHING;

-- 8. ATTEMPT TOPIC METRICS (Strengths >= 75, Developing 50-74.99, Weaknesses < 50)
INSERT INTO attempt_topic_metrics (id, attempt_id, topic_domain, earned_points, max_points, accuracy_pct, mastery_status) VALUES
-- Aarav Sharma latest attempt (clear mix of Strengths, Developing, and Weaknesses!)
('a0000000-0000-4000-8000-000000000001', '90000000-0000-4000-8000-000000000001', 'CORE_JAVA', 16.200, 18.000, 90.00, 'STRENGTH'),
('a0000000-0000-4000-8000-000000000002', '90000000-0000-4000-8000-000000000001', 'DBMS', 14.800, 18.500, 80.00, 'STRENGTH'),
('a0000000-0000-4000-8000-000000000003', '90000000-0000-4000-8000-000000000001', 'BEHAVIORAL', 16.400, 20.000, 82.00, 'STRENGTH'),
('a0000000-0000-4000-8000-000000000004', '90000000-0000-4000-8000-000000000001', 'DSA', 11.200, 16.000, 70.00, 'DEVELOPING'),
('a0000000-0000-4000-8000-000000000005', '90000000-0000-4000-8000-000000000001', 'WEB_BACKEND', 7.800, 12.000, 65.00, 'DEVELOPING'),
('a0000000-0000-4000-8000-000000000006', '90000000-0000-4000-8000-000000000001', 'SYSTEM_DESIGN', 6.300, 14.000, 45.00, 'WEAKNESS'),
('a0000000-0000-4000-8000-000000000007', '90000000-0000-4000-8000-000000000001', 'OPERATING_SYSTEMS', 5.400, 12.000, 45.00, 'WEAKNESS'),
-- Diya Nair
('a0000000-0000-4000-8000-000000000008', '90000000-0000-4000-8000-000000000002', 'DSA', 15.000, 16.000, 93.75, 'STRENGTH'),
('a0000000-0000-4000-8000-000000000009', '90000000-0000-4000-8000-000000000002', 'CORE_JAVA', 16.500, 18.000, 91.67, 'STRENGTH'),
('a0000000-0000-4000-8000-000000000010', '90000000-0000-4000-8000-000000000002', 'DBMS', 16.650, 18.500, 90.00, 'STRENGTH'),
('a0000000-0000-4000-8000-000000000011', '90000000-0000-4000-8000-000000000002', 'SYSTEM_DESIGN', 12.600, 14.000, 90.00, 'STRENGTH'),
('a0000000-0000-4000-8000-000000000012', '90000000-0000-4000-8000-000000000002', 'OPERATING_SYSTEMS', 10.200, 12.000, 85.00, 'STRENGTH'),
-- Rohan Kulkarni
('a0000000-0000-4000-8000-000000000013', '90000000-0000-4000-8000-000000000003', 'DSA', 13.600, 16.000, 85.00, 'STRENGTH'),
('a0000000-0000-4000-8000-000000000014', '90000000-0000-4000-8000-000000000003', 'CORE_JAVA', 15.120, 18.000, 84.00, 'STRENGTH'),
('a0000000-0000-4000-8000-000000000015', '90000000-0000-4000-8000-000000000003', 'SYSTEM_DESIGN', 9.800, 14.000, 70.00, 'DEVELOPING'),
-- Ananya Iyer
('a0000000-0000-4000-8000-000000000016', '90000000-0000-4000-8000-000000000004', 'DBMS', 17.020, 18.500, 92.00, 'STRENGTH'),
('a0000000-0000-4000-8000-000000000017', '90000000-0000-4000-8000-000000000004', 'DSA', 13.760, 16.000, 86.00, 'STRENGTH'),
('a0000000-0000-4000-8000-000000000018', '90000000-0000-4000-8000-000000000004', 'SYSTEM_DESIGN', 11.480, 14.000, 82.00, 'STRENGTH'),
-- Kabir Verma & Aditya Bose & Arjun Reddy cohort weaknesses (populate heatmap!)
('a0000000-0000-4000-8000-000000000019', '90000000-0000-4000-8000-000000000007', 'SYSTEM_DESIGN', 5.600, 14.000, 40.00, 'WEAKNESS'),
('a0000000-0000-4000-8000-000000000020', '90000000-0000-4000-8000-000000000007', 'OPERATING_SYSTEMS', 5.400, 12.000, 45.00, 'WEAKNESS'),
('a0000000-0000-4000-8000-000000000021', '90000000-0000-4000-8000-000000000009', 'DSA', 7.200, 16.000, 45.00, 'WEAKNESS'),
('a0000000-0000-4000-8000-000000000022', '90000000-0000-4000-8000-000000000009', 'SYSTEM_DESIGN', 5.320, 14.000, 38.00, 'WEAKNESS'),
('a0000000-0000-4000-8000-000000000023', '90000000-0000-4000-8000-000000000011', 'CORE_JAVA', 8.640, 18.000, 48.00, 'WEAKNESS'),
('a0000000-0000-4000-8000-000000000024', '90000000-0000-4000-8000-000000000011', 'DBMS', 7.400, 18.500, 40.00, 'WEAKNESS'),
('a0000000-0000-4000-8000-000000000025', '90000000-0000-4000-8000-000000000011', 'OPERATING_SYSTEMS', 4.560, 12.000, 38.00, 'WEAKNESS')
ON CONFLICT DO NOTHING;

-- Sample attempt_responses for Demo Candidate Aarav across all 7 question formats & traits (enables immediate Solution Review out-of-the-box!)
INSERT INTO attempt_responses (id, attempt_id, question_id, selected_option_id, raw_text_answer, earned_weight, max_weight, time_spent_seconds, flagged) VALUES
('b0000000-0000-4000-8000-000000000001', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000001', '30000000-0000-4000-8000-000000000002', NULL, 5.000, 5.000, 62, FALSE),
('b0000000-0000-4000-8000-000000000002', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000003', '30000000-0000-4000-8000-000000000009', NULL, 5.000, 5.000, 48, FALSE),
('b0000000-0000-4000-8000-000000000003', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000005', '30000000-0000-4000-8000-000000000019', NULL, 5.000, 5.000, 74, FALSE),
('b0000000-0000-4000-8000-000000000004', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000007', '30000000-0000-4000-8000-000000000026', NULL, -1.250, 5.000, 55, TRUE),
('b0000000-0000-4000-8000-000000000005', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000014', NULL, 'stack', 3.000, 3.000, 29, FALSE),
('b0000000-0000-4000-8000-000000000006', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000015', NULL, 'PreparedStatement', 5.000, 5.000, 33, FALSE),
('b0000000-0000-4000-8000-000000000007', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000032', '30000000-0000-4000-8000-000000000102', NULL, 2.625, 7.500, 95, TRUE),
('b0000000-0000-4000-8000-000000000008', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000009', '30000000-0000-4000-8000-000000000033', NULL, 2.000, 2.000, 22, FALSE),
('b0000000-0000-4000-8000-000000000009', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000011', '30000000-0000-4000-8000-000000000037', NULL, -0.938, 3.750, 36, TRUE),
('b0000000-0000-4000-8000-000000000010', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000019', '30000000-0000-4000-8000-000000000046', NULL, 2.125, 2.500, 19, FALSE),
('b0000000-0000-4000-8000-000000000011', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000020', '30000000-0000-4000-8000-000000000052', NULL, 2.500, 2.500, 16, FALSE),
('b0000000-0000-4000-8000-000000000012', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000023', '30000000-0000-4000-8000-000000000064', NULL, 3.750, 3.750, 41, FALSE),
('b0000000-0000-4000-8000-000000000013', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000024', '30000000-0000-4000-8000-000000000068', NULL, 3.750, 3.750, 44, FALSE),
('b0000000-0000-4000-8000-000000000014', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000027', '30000000-0000-4000-8000-000000000080', NULL, 6.000, 6.000, 58, FALSE),
('b0000000-0000-4000-8000-000000000015', '90000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000028', '30000000-0000-4000-8000-000000000085', NULL, 1.969, 4.375, 51, FALSE),
('b0000000-0000-4000-8000-000000000016', '90000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000001', '30000000-0000-4000-8000-000000000002', NULL, 7.500, 7.500, 68, FALSE),
('b0000000-0000-4000-8000-000000000017', '90000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000003', '30000000-0000-4000-8000-000000000009', NULL, 5.000, 5.000, 52, FALSE),
('b0000000-0000-4000-8000-000000000018', '90000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000005', '30000000-0000-4000-8000-000000000018', NULL, -1.250, 5.000, 81, TRUE),
('b0000000-0000-4000-8000-000000000019', '90000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000007', '30000000-0000-4000-8000-000000000026', NULL, -1.250, 5.000, 64, TRUE),
('b0000000-0000-4000-8000-000000000020', '90000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000011', '30000000-0000-4000-8000-000000000038', NULL, 3.750, 3.750, 31, FALSE),
('b0000000-0000-4000-8000-000000000021', '90000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000012', '30000000-0000-4000-8000-000000000039', NULL, 3.750, 3.750, 29, FALSE),
('b0000000-0000-4000-8000-000000000022', '90000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000015', NULL, 'PreparedStatement', 5.000, 5.000, 38, FALSE),
('b0000000-0000-4000-8000-000000000023', '90000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000017', NULL, 'join', 6.750, 6.750, 42, FALSE),
('b0000000-0000-4000-8000-000000000024', '90000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000021', '30000000-0000-4000-8000-000000000056', NULL, 3.188, 3.750, 25, FALSE),
('b0000000-0000-4000-8000-000000000025', '90000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000025', '30000000-0000-4000-8000-000000000072', NULL, 2.500, 2.500, 34, FALSE),
('b0000000-0000-4000-8000-000000000026', '90000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000026', '30000000-0000-4000-8000-000000000076', NULL, 3.750, 3.750, 44, FALSE),
('b0000000-0000-4000-8000-000000000027', '90000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000029', '30000000-0000-4000-8000-000000000088', NULL, 4.375, 4.375, 47, FALSE),
('b0000000-0000-4000-8000-000000000028', '90000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000031', '30000000-0000-4000-8000-000000000096', NULL, 3.000, 3.000, 36, FALSE),
('b0000000-0000-4000-8000-000000000029', '90000000-0000-4000-8000-000000000012', '20000000-0000-4000-8000-000000000034', '30000000-0000-4000-8000-000000000108', NULL, 7.500, 7.500, 72, FALSE)
ON CONFLICT DO NOTHING;

-- Meridian Placement Eval - Object-Oriented Programming (26CS3PCOOP) Syllabus Assessment (V003)
-- Aligned with BMSCE Semester 3 OOP Java Theory (26CS3PCOOP) & Lab (26CS3PLOPL) Units 1 to 5
-- Compatible with Supabase PostgreSQL 15+ and H2 MODE=PostgreSQL

-- 1. QUESTIONS (25 OOP syllabus-aligned items: 5 per Unit across Units 1 to 5)

-- Unit 1: Java Basics, Primitive Types, Casting, Classes, Objects, Constructors, this, static, final, Overloading
INSERT INTO questions (id, question_type, topic_domain, tech_stack, difficulty_tier, base_weight, negative_penalty, prompt, accepted_answer, explanation, active) VALUES
('20000000-0000-4000-8000-000000000101', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 1: Classes & Java Basics', 'EASY', 3.00, 0.75, 'Why does Java achieve platform independence ("Write Once, Run Anywhere") across operating systems?', NULL, 'javac compiles Java source into intermediate bytecode (.class), which each target platform executes via its own JVM.', TRUE),
('20000000-0000-4000-8000-000000000102', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 1: Classes & Java Basics', 'MEDIUM', 4.00, 1.00, 'In the Book class lab (members bookId, title, author, price), which member tracks the total number of Book objects created across all instances?', NULL, 'A static field belongs to the class rather than individual objects and is shared across every Book instance.', TRUE),
('20000000-0000-4000-8000-000000000103', 'TRUE_FALSE', 'CORE_JAVA', 'Unit 1: Classes & Java Basics', 'EASY', 2.00, 0.50, 'Two methods in the same class with the same name and parameter types can be overloaded solely by changing their return types.', NULL, 'False. Method overloading requires a distinct parameter list (number, type, or order of parameters); return type alone is a compile-time error.', TRUE),
('20000000-0000-4000-8000-000000000104', 'FILL_IN_BLANK', 'CORE_JAVA', 'Unit 1: Classes & Java Basics', 'EASY', 3.00, 0.00, 'Which Java keyword inside a constructor or instance method refers to the current invoking object and resolves parameter-field shadowing?', 'this', 'The this keyword disambiguates instance fields from local parameters and supports constructor chaining via this(...).', TRUE),
('20000000-0000-4000-8000-000000000105', 'TECH_STACK_CASE', 'CORE_JAVA', 'Unit 1: Classes & Java Basics', 'MEDIUM', 4.00, 0.00, 'OOP Case: A method void updateBalance(Account acc) modifies acc.balance inside its body, and then reassigns acc = new Account(...). What happens to the caller''s Account reference?', NULL, 'Java passes object references by value: mutating fields on the passed reference updates the caller''s object, while reassigning the local parameter does not rebind the caller''s variable.', TRUE),

-- Unit 2: Inheritance, super, Method Overriding, Dynamic Method Dispatch, Abstract Classes, final, Packages & Interfaces
('20000000-0000-4000-8000-000000000106', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 2: Inheritance & Interfaces', 'MEDIUM', 4.00, 1.00, 'Given an abstract class EnergySource with abstract double calculateEfficiency(), when an EnergySource ref holds a new SolarEnergy(...) instance and calls ref.calculateEfficiency(), which mechanism selects SolarEnergy''s implementation?', NULL, 'Dynamic method dispatch resolves overridden instance methods at runtime based on the actual object type rather than the reference type.', TRUE),
('20000000-0000-4000-8000-000000000107', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 2: Inheritance & Interfaces', 'MEDIUM', 4.00, 1.00, 'Which statement about Java interface method types (Java 8 and Java 9+) is accurate?', NULL, 'Interfaces support abstract, default, static, and private helper methods; private methods share reusable logic between default/static methods without exposing them to implementers.', TRUE),
('20000000-0000-4000-8000-000000000108', 'TRUE_FALSE', 'CORE_JAVA', 'Unit 2: Inheritance & Interfaces', 'EASY', 2.00, 0.50, 'Declaring a class as final prevents other classes from inheriting from it, whereas declaring a method as final prevents subclasses from overriding it.', NULL, 'True. final on a class blocks inheritance (like String), and final on a method prevents subclass overriding.', TRUE),
('20000000-0000-4000-8000-000000000109', 'FILL_IN_BLANK', 'CORE_JAVA', 'Unit 2: Inheritance & Interfaces', 'EASY', 3.00, 0.00, 'Which keyword must appear as the first statement of a subclass constructor when explicitly invoking a parameterized superclass constructor?', 'super', 'super(...) invokes the immediate parent class constructor and must be the first statement in the subclass constructor.', TRUE),
('20000000-0000-4000-8000-000000000110', 'TECH_STACK_CASE', 'CORE_JAVA', 'Unit 2: Inheritance & Interfaces', 'HARD', 4.50, 0.00, 'Package Design Case: Package transaction defines class Account and package reports needs to read Account''s balance and call deposit() across packages without exposing internal audit fields to arbitrary classes. Which access design fits best?', NULL, 'Make class Account and its deposit/getBalance methods public, keep internal fields private, and import transaction.Account in package reports.', TRUE),

-- Unit 3: Exception Handling & String Handling
('20000000-0000-4000-8000-000000000111', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 3: Exceptions & Strings', 'MEDIUM', 4.00, 1.00, 'In a Railway Reservation try-catch-finally block, when ordering multiple catch clauses for SeatAlreadyBookedException (a custom Exception) and Exception, what rule does the Java compiler enforce?', NULL, 'More specific exception subclasses (SeatAlreadyBookedException) must precede general superclasses (Exception); otherwise the compiler rejects unreachable catch blocks.', TRUE),
('20000000-0000-4000-8000-000000000112', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 3: Exceptions & Strings', 'MEDIUM', 4.00, 1.00, 'In the institution email verification lab, a student enters "  AARAV@BMSCE.AC.IN  ". Which String method sequence normalizes whitespace and verifies the domain ignoring case?', NULL, 'trim() strips leading/trailing spaces, toLowerCase() normalizes case, and endsWith("bmsce.ac.in") or equalsIgnoreCase() validates the domain.', TRUE),
('20000000-0000-4000-8000-000000000113', 'TRUE_FALSE', 'CORE_JAVA', 'Unit 3: Exceptions & Strings', 'MEDIUM', 3.00, 0.75, 'Calling s.replace("bmsce.ac.in", "cse.bmsce.ac.in") mutates the existing String object in place without creating a new String instance.', NULL, 'False. java.lang.String is immutable; replace(), toLowerCase(), and trim() always return a new String without modifying the original reference.', TRUE),
('20000000-0000-4000-8000-000000000114', 'FILL_IN_BLANK', 'CORE_JAVA', 'Unit 3: Exceptions & Strings', 'EASY', 3.00, 0.00, 'Which exception handling block executes reliably whether an exception is thrown or caught (except on JVM exit), making it ideal for closing resources or printing transaction completion status?', 'finally', 'The finally block runs after try and any matching catch clause completes, guaranteeing cleanup or status logging.', TRUE),
('20000000-0000-4000-8000-000000000115', 'TECH_STACK_CASE', 'CORE_JAVA', 'Unit 3: Exceptions & Strings', 'MEDIUM', 4.00, 0.00, 'Exception Design Case: You are writing a checked custom exception SeatAlreadyBookedException thrown by reserveSeat(int seatNo). Which declaration pair is required?', NULL, 'Extend Exception (not RuntimeException) for checked enforcement, declare throws SeatAlreadyBookedException on reserveSeat(), and throw new SeatAlreadyBookedException(...) on conflict.', TRUE),

-- Unit 4: Multithreaded Programming, Input/Output Streams, Enumerations, Type Wrappers & Autoboxing
('20000000-0000-4000-8000-000000000116', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 4: Threads, I/O & Enums', 'MEDIUM', 4.00, 1.00, 'In the BusReservation multithreading lab, two customer threads read availableSeats == 1 simultaneously and both book the last seat. How does adding synchronized to bookSeat() resolve this race condition?', NULL, 'synchronized acquires the object''s intrinsic monitor lock so only one thread executes the check-then-act critical section at a time.', TRUE),
('20000000-0000-4000-8000-000000000117', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 4: Threads, I/O & Enums', 'MEDIUM', 4.00, 1.00, 'Why is wrapping a FileInputStream inside a BufferedInputStream significantly faster for reading large binary files?', NULL, 'BufferedInputStream reads large chunks into an internal byte buffer in memory, reducing expensive OS native read system calls per byte.', TRUE),
('20000000-0000-4000-8000-000000000118', 'TRUE_FALSE', 'CORE_JAVA', 'Unit 4: Threads, I/O & Enums', 'MEDIUM', 3.00, 0.75, 'For two Integer wrapper objects Integer a = 200; Integer b = 200; created via autoboxing, (a == b) is guaranteed to evaluate to true in Java.', NULL, 'False. The Integer cache only guarantees cached identity for values in [-128, 127]; outside that range == compares object references, so equals() must be used.', TRUE),
('20000000-0000-4000-8000-000000000119', 'FILL_IN_BLANK', 'CORE_JAVA', 'Unit 4: Threads, I/O & Enums', 'EASY', 3.00, 0.00, 'Which Thread instance method returns true while a spawned thread has been started and has not yet terminated?', 'isAlive', 'Thread.isAlive() checks whether a thread is currently active before termination, complementing join().', TRUE),
('20000000-0000-4000-8000-000000000120', 'TECH_STACK_CASE', 'CORE_JAVA', 'Unit 4: Threads, I/O & Enums', 'EASY', 3.50, 0.00, 'Result System Case: Given enum Result { PASS, FAIL, ABSENT } and Integer marks stored via autoboxing, what happens if marks is null when evaluating if (marks >= 40)?', NULL, 'Unboxing a null Integer inside a relational expression throws NullPointerException at runtime, so a null check must guard unboxing.', TRUE),

-- Unit 5: Generics & Collections Framework
('20000000-0000-4000-8000-000000000121', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 5: Generics & Collections', 'MEDIUM', 4.00, 1.00, 'In the Hospital Patient Record lab class PatientRecord<T1, T2>, what is the primary advantage of parameterized types over storing raw Object fields?', NULL, 'Generics enforce compile-time type safety and eliminate error-prone explicit downcasts when retrieving patientID and doctorAssigned.', TRUE),
('20000000-0000-4000-8000-000000000122', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 5: Generics & Collections', 'MEDIUM', 4.00, 1.00, 'When building a College Placement Registration System storing Student objects, how do ArrayList, HashSet, TreeSet, and HashMap compare?', NULL, 'ArrayList preserves insertion order and duplicates; HashSet enforces uniqueness without ordering; TreeSet sorts unique elements; HashMap maps unique USN keys to Student values in O(1) expected time.', TRUE),
('20000000-0000-4000-8000-000000000123', 'TRUE_FALSE', 'CORE_JAVA', 'Unit 5: Generics & Collections', 'MEDIUM', 3.00, 0.75, 'Calling list.remove(element) directly inside a for-each loop over an ArrayList is safe and never throws ConcurrentModificationException.', NULL, 'False. Mutating an ArrayList structurally during for-each iteration triggers ConcurrentModificationException; use Iterator.remove() instead.', TRUE),
('20000000-0000-4000-8000-000000000124', 'FILL_IN_BLANK', 'CORE_JAVA', 'Unit 5: Generics & Collections', 'EASY', 3.00, 0.00, 'Which Java collection class implements both List and Deque using a doubly-linked structure, making addFirst/addLast and positional bus-stop insertions efficient without array shifting?', 'LinkedList', 'LinkedList implements List and Deque with doubly-linked nodes, supporting O(1) head/tail operations and safe positional updates.', TRUE),
('20000000-0000-4000-8000-000000000125', 'TECH_STACK_CASE', 'CORE_JAVA', 'Unit 5: Generics & Collections', 'HARD', 4.50, 0.00, 'Collections Case: In the College Placement Registration System, you need O(1) lookup of Student by USN plus sorted alphabetical iteration by USN for printed reports. Which combination satisfies both cleanly?', NULL, 'Maintain a HashMap<String, Student> for O(1) USN lookups or a TreeMap<String, Student> when sorted USN key traversal via Iterator is required without extra sorting.', TRUE)
ON CONFLICT DO NOTHING;

-- 2. QUESTION OPTIONS (for MULTIPLE_CHOICE, TRUE_FALSE, and TECH_STACK_CASE items)
INSERT INTO question_options (id, question_id, option_label, option_text, option_weight, trait_axis, is_optimal, display_order) VALUES
-- Q101
('30000000-0000-4000-8000-000000000201', '20000000-0000-4000-8000-000000000101', 'A', 'javac compiles source directly into native OS machine code', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000202', '20000000-0000-4000-8000-000000000101', 'B', 'javac produces platform-neutral bytecode executed by each OS''s JVM', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000203', '20000000-0000-4000-8000-000000000101', 'C', 'Java embeds a C compiler inside every .java file', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000204', '20000000-0000-4000-8000-000000000101', 'D', 'The JVM skips verification and executes raw text lines', 0.0000, NULL, FALSE, 4),
-- Q102
('30000000-0000-4000-8000-000000000205', '20000000-0000-4000-8000-000000000102', 'A', 'A local variable inside the constructor', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000206', '20000000-0000-4000-8000-000000000102', 'B', 'A static class variable incremented inside constructors', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000207', '20000000-0000-4000-8000-000000000102', 'C', 'A final instance variable without initialization', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000208', '20000000-0000-4000-8000-000000000102', 'D', 'A transient parameter passed to main(String[] args)', 0.0000, NULL, FALSE, 4),
-- Q103
('30000000-0000-4000-8000-000000000209', '20000000-0000-4000-8000-000000000103', 'TRUE', 'True', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000210', '20000000-0000-4000-8000-000000000103', 'FALSE', 'False', 1.0000, NULL, TRUE, 2),
-- Q105
('30000000-0000-4000-8000-000000000211', '20000000-0000-4000-8000-000000000105', 'A', 'The caller sees the updated balance AND the newly reassigned Account object', 0.2500, 'ANALYTICAL_RIGOR', FALSE, 1),
('30000000-0000-4000-8000-000000000212', '20000000-0000-4000-8000-000000000105', 'B', 'The caller sees the mutated balance on the original object, while the parameter reassignment stays local', 1.0000, 'ANALYTICAL_RIGOR', TRUE, 2),
('30000000-0000-4000-8000-000000000213', '20000000-0000-4000-8000-000000000105', 'C', 'Neither mutation nor reassignment affects the caller', 0.1500, 'ANALYTICAL_RIGOR', FALSE, 3),
('30000000-0000-4000-8000-000000000214', '20000000-0000-4000-8000-000000000105', 'D', 'Java throws ClassCastException when reassigning object parameters', 0.0000, 'ANALYTICAL_RIGOR', FALSE, 4),
-- Q106
('30000000-0000-4000-8000-000000000215', '20000000-0000-4000-8000-000000000106', 'A', 'Static binding at compile time based on EnergySource reference type', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000216', '20000000-0000-4000-8000-000000000106', 'B', 'Dynamic method dispatch resolving overridden methods at runtime', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000217', '20000000-0000-4000-8000-000000000106', 'C', 'Method overloading across sibling subclasses', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000218', '20000000-0000-4000-8000-000000000106', 'D', 'Implicit constructor upcasting by the garbage collector', 0.0000, NULL, FALSE, 4),
-- Q107
('30000000-0000-4000-8000-000000000219', '20000000-0000-4000-8000-000000000107', 'A', 'Interfaces cannot contain any method bodies in modern Java', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000220', '20000000-0000-4000-8000-000000000107', 'B', 'Interfaces can define abstract, default, static, and private helper methods', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000221', '20000000-0000-4000-8000-000000000107', 'C', 'Static interface methods are automatically inherited and overridden via implementing objects', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000222', '20000000-0000-4000-8000-000000000107', 'D', 'Interface fields are mutable instance variables by default', 0.0000, NULL, FALSE, 4),
-- Q108
('30000000-0000-4000-8000-000000000223', '20000000-0000-4000-8000-000000000108', 'TRUE', 'True', 1.0000, NULL, TRUE, 1),
('30000000-0000-4000-8000-000000000224', '20000000-0000-4000-8000-000000000108', 'FALSE', 'False', 0.0000, NULL, FALSE, 2),
-- Q110
('30000000-0000-4000-8000-000000000225', '20000000-0000-4000-8000-000000000110', 'A', 'Leave Account package-private and duplicate it inside reports', 0.1500, 'SYSTEMS_THINKING', FALSE, 1),
('30000000-0000-4000-8000-000000000226', '20000000-0000-4000-8000-000000000110', 'B', 'Make Account and its deposit/getBalance methods public while keeping internal state private, and import transaction.Account', 1.0000, 'SYSTEMS_THINKING', TRUE, 2),
('30000000-0000-4000-8000-000000000227', '20000000-0000-4000-8000-000000000110', 'C', 'Mark every field inside Account as public static', 0.1000, 'SYSTEMS_THINKING', FALSE, 3),
('30000000-0000-4000-8000-000000000228', '20000000-0000-4000-8000-000000000110', 'D', 'Merge transaction and reports into the unnamed default package', 0.2500, 'SYSTEMS_THINKING', FALSE, 4),
-- Q111
('30000000-0000-4000-8000-000000000229', '20000000-0000-4000-8000-000000000111', 'A', 'catch (Exception e) must appear before catch (SeatAlreadyBookedException e)', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000230', '20000000-0000-4000-8000-000000000111', 'B', 'catch (SeatAlreadyBookedException e) must appear before catch (Exception e)', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000231', '20000000-0000-4000-8000-000000000111', 'C', 'Both catch blocks can appear in any order at runtime', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000232', '20000000-0000-4000-8000-000000000111', 'D', 'Custom exceptions require omitting the try block', 0.0000, NULL, FALSE, 4),
-- Q112
('30000000-0000-4000-8000-000000000233', '20000000-0000-4000-8000-000000000112', 'A', 'email.trim().toLowerCase().endsWith("bmsce.ac.in")', 1.0000, NULL, TRUE, 1),
('30000000-0000-4000-8000-000000000234', '20000000-0000-4000-8000-000000000112', 'B', 'email.length() == 11', 0.0000, NULL, FALSE, 2),
('30000000-0000-4000-8000-000000000235', '20000000-0000-4000-8000-000000000112', 'C', 'email.charAt(0) == ''@''', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000236', '20000000-0000-4000-8000-000000000112', 'D', 'email.substring(0, 5).equals("bmsce")', 0.0000, NULL, FALSE, 4),
-- Q113
('30000000-0000-4000-8000-000000000237', '20000000-0000-4000-8000-000000000113', 'TRUE', 'True', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000238', '20000000-0000-4000-8000-000000000113', 'FALSE', 'False', 1.0000, NULL, TRUE, 2),
-- Q115
('30000000-0000-4000-8000-000000000239', '20000000-0000-4000-8000-000000000115', 'A', 'Extend Exception, declare throws SeatAlreadyBookedException on reserveSeat, and throw new SeatAlreadyBookedException(...)', 1.0000, 'SYSTEMS_THINKING', TRUE, 1),
('30000000-0000-4000-8000-000000000240', '20000000-0000-4000-8000-000000000115', 'B', 'Extend Error and suppress all exceptions inside an empty catch block', 0.0500, 'SYSTEMS_THINKING', FALSE, 2),
('30000000-0000-4000-8000-000000000241', '20000000-0000-4000-8000-000000000115', 'C', 'Extend Throwable without any constructor or throws signature', 0.2500, 'SYSTEMS_THINKING', FALSE, 3),
('30000000-0000-4000-8000-000000000242', '20000000-0000-4000-8000-000000000115', 'D', 'Return boolean false instead of throwing an exception', 0.2000, 'SYSTEMS_THINKING', FALSE, 4),
-- Q116
('30000000-0000-4000-8000-000000000243', '20000000-0000-4000-8000-000000000116', 'A', 'It pauses the JVM garbage collector until all threads finish', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000244', '20000000-0000-4000-8000-000000000116', 'B', 'It enforces mutual exclusion via the object''s monitor lock so one thread books at a time', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000245', '20000000-0000-4000-8000-000000000116', 'C', 'It forces threads to run sequentially without start()', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000246', '20000000-0000-4000-8000-000000000116', 'D', 'It duplicates the BusReservation instance per thread automatically', 0.0000, NULL, FALSE, 4),
-- Q117
('30000000-0000-4000-8000-000000000247', '20000000-0000-4000-8000-000000000117', 'A', 'It bypasses the OS file system entirely', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000248', '20000000-0000-4000-8000-000000000117', 'B', 'It buffers chunks in memory to minimize native OS read syscalls', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000249', '20000000-0000-4000-8000-000000000117', 'C', 'It automatically compresses bytes using gzip', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000250', '20000000-0000-4000-8000-000000000117', 'D', 'It converts binary bytes into UTF-16 characters', 0.0000, NULL, FALSE, 4),
-- Q118
('30000000-0000-4000-8000-000000000251', '20000000-0000-4000-8000-000000000118', 'TRUE', 'True', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000252', '20000000-0000-4000-8000-000000000118', 'FALSE', 'False', 1.0000, NULL, TRUE, 2),
-- Q120
('30000000-0000-4000-8000-000000000253', '20000000-0000-4000-8000-000000000120', 'A', 'It auto-converts null to 0 and assigns Result.FAIL', 0.1000, 'ANALYTICAL_RIGOR', FALSE, 1),
('30000000-0000-4000-8000-000000000254', '20000000-0000-4000-8000-000000000120', 'B', 'Unboxing null throws NullPointerException at runtime unless guarded before comparison', 1.0000, 'ANALYTICAL_RIGOR', TRUE, 2),
('30000000-0000-4000-8000-000000000255', '20000000-0000-4000-8000-000000000120', 'C', 'It evaluates to Result.ABSENT automatically', 0.1500, 'ANALYTICAL_RIGOR', FALSE, 3),
('30000000-0000-4000-8000-000000000256', '20000000-0000-4000-8000-000000000120', 'D', 'The Java compiler rejects comparing Integer with int literals', 0.0500, 'ANALYTICAL_RIGOR', FALSE, 4),
-- Q121
('30000000-0000-4000-8000-000000000257', '20000000-0000-4000-8000-000000000121', 'A', 'Compile-time type checking without unsafe explicit downcasts', 1.0000, NULL, TRUE, 1),
('30000000-0000-4000-8000-000000000258', '20000000-0000-4000-8000-000000000121', 'B', 'Automatic persistence of generic fields to SQL tables', 0.0000, NULL, FALSE, 2),
('30000000-0000-4000-8000-000000000259', '20000000-0000-4000-8000-000000000121', 'C', 'Allowing primitive int as a direct generic type argument <int>', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000260', '20000000-0000-4000-8000-000000000121', 'D', 'Skipping object allocation entirely at runtime', 0.0000, NULL, FALSE, 4),
-- Q122
('30000000-0000-4000-8000-000000000261', '20000000-0000-4000-8000-000000000122', 'A', 'HashSet maintains sorted order while ArrayList rejects duplicates', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000262', '20000000-0000-4000-8000-000000000122', 'B', 'ArrayList keeps indexed order/duplicates, TreeSet sorts unique elements, and HashMap provides O(1) key lookup', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000263', '20000000-0000-4000-8000-000000000122', 'C', 'HashMap allows duplicate keys and sorts values automatically', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000264', '20000000-0000-4000-8000-000000000122', 'D', 'TreeSet allows null keys and duplicates in insertion order', 0.0000, NULL, FALSE, 4),
-- Q123
('30000000-0000-4000-8000-000000000265', '20000000-0000-4000-8000-000000000123', 'TRUE', 'True', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000266', '20000000-0000-4000-8000-000000000123', 'FALSE', 'False', 1.0000, NULL, TRUE, 2),
-- Q125
('30000000-0000-4000-8000-000000000267', '20000000-0000-4000-8000-000000000125', 'A', 'Store all Students in a LinkedList and linear-scan by USN on every lookup', 0.2500, 'SYSTEMS_THINKING', FALSE, 1),
('30000000-0000-4000-8000-000000000268', '20000000-0000-4000-8000-000000000125', 'B', 'Use HashMap<String, Student> for O(1) USN lookup or TreeMap<String, Student> for sorted USN traversal via Iterator', 1.0000, 'SYSTEMS_THINKING', TRUE, 2),
('30000000-0000-4000-8000-000000000269', '20000000-0000-4000-8000-000000000125', 'C', 'Store Student objects inside a raw Object[] array resized manually', 0.1500, 'SYSTEMS_THINKING', FALSE, 3),
('30000000-0000-4000-8000-000000000270', '20000000-0000-4000-8000-000000000125', 'D', 'Use a HashSet<String> of names without Student references', 0.0500, 'SYSTEMS_THINKING', FALSE, 4)
ON CONFLICT DO NOTHING;

-- 3. ASSESSMENT BLUEPRINT (26CS3PCOOP Object-Oriented Programming Mastery)
INSERT INTO assessment_blueprints (id, title, description, duration_seconds, test_weight_pct, portfolio_weight_pct, passing_pri, published) VALUES
('40000000-0000-4000-8000-000000000003', 'Java OOP Mastery Assessment (26CS3PCOOP)', '25-item syllabus-aligned evaluation covering Units 1 to 5: Classes & Basics, Inheritance & Interfaces, Exceptions & Strings, Threads/I-O/Enums, and Generics & Collections.', 1800, 70.00, 30.00, 65.00, TRUE)
ON CONFLICT DO NOTHING;

-- 4. BLUEPRINT QUESTION MAPPINGS (25 questions in Unit 1 -> Unit 5 order)
INSERT INTO blueprint_questions (blueprint_id, question_id, display_order) VALUES
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000101', 1),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000102', 2),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000103', 3),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000104', 4),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000105', 5),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000106', 6),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000107', 7),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000108', 8),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000109', 9),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000110', 10),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000111', 11),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000112', 12),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000113', 13),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000114', 14),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000115', 15),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000116', 16),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000117', 17),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000118', 18),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000119', 19),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000120', 20),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000121', 21),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000122', 22),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000123', 23),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000124', 24),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000125', 25)
ON CONFLICT DO NOTHING;

-- 9. RECORD MIGRATION MARKERS FOR SCHEMA MIGRATION RUNNER PARITY
INSERT INTO schema_migrations (version, description, checksum) VALUES
('V001', 'Initial normalized schema and analytical views', 'supabase-setup-sql'),
('V002', 'Seed catalog for users, questions, companies, and attempts', 'supabase-setup-sql'),
('V003', 'Seed Object-Oriented Programming (26CS3PCOOP) syllabus assessment', 'supabase-setup-sql')
ON CONFLICT DO NOTHING;
