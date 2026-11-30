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
