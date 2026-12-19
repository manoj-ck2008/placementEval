package com.agrelius.placementeval.db;

import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.Attempt;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.domain.Company;
import com.agrelius.placementeval.domain.CompanyRole;
import com.agrelius.placementeval.exceptions.DatabaseConnectionException;
import com.agrelius.placementeval.domain.DifficultyTier;
import com.agrelius.placementeval.exceptions.DuplicateAttemptException;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;
import com.agrelius.placementeval.domain.MasteryStatus;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.ProjectType;
import com.agrelius.placementeval.domain.QuestionOption;
import com.agrelius.placementeval.domain.QuestionType;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.RoleTopicCutoff;
import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.TopicMetric;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.domain.UserRole;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import com.agrelius.placementeval.interfaces.PlacementRepository;

/**
 * Parameterized JDBC implementation of PlacementRepository supporting PostgreSQL and H2 MODE=PostgreSQL.
 * Uses reusable query/update/row-mapper helpers to keep CRUD concise and leak-free.
 */
public final class JdbcPlacementRepository implements PlacementRepository {

    interface AttemptTransactionHook {
        void afterResponsesInserted(Connection connection, Attempt attempt) throws SQLException;
    }

    private interface SqlFunction<I, O> {
        O apply(I input) throws SQLException;
    }

    private interface SqlBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    private static final SqlBinder NO_BINDER = new SqlBinder() {
        @Override
        public void bind(PreparedStatement ps) {
        }
    };

    private static final String USER_COLUMNS =
            "id, email, roll_number, full_name, role, batch_code, department, cgpa, password_hash, password_salt, created_at";
    private static final String QUESTION_COLUMNS =
            "id, question_type, topic_domain, tech_stack, difficulty_tier, base_weight, negative_penalty, "
                    + "prompt, accepted_answer, explanation, active, created_at";
    private static final String OPTION_COLUMNS =
            "id, question_id, option_label, option_text, option_weight, trait_axis, is_optimal, display_order";
    private static final String BLUEPRINT_COLUMNS =
            "id, title, description, duration_seconds, test_weight_pct, portfolio_weight_pct, passing_pri, published, created_at";
    private static final String ATTEMPT_COLUMNS =
            "id, user_id, blueprint_id, started_at, submitted_at, elapsed_seconds, auto_submitted, "
                    + "test_score_pct, portfolio_score_pct, composite_pri, readiness_band";
    private static final String PORTFOLIO_COLUMNS =
            "id, user_id, title, project_type, tech_stack, summary, repo_url, live_demo_url, "
                    + "proof_evidence, complexity_score, verified_by_admin, computed_score, created_at";
    private static final String COMPANY_COLUMNS =
            "id, name, tier, industry, hiring_cycle, overview";
    private static final String ROLE_COLUMNS =
            "id, company_id, role_title, min_pri, min_cgpa, preferred_project_type, required_stack, ctc_band, recommended_courses";
    private static final String LEADERBOARD_COLUMNS =
            "batch_rank, user_id, roll_number, full_name, batch_code, department, cgpa, attempt_id, "
                    + "test_score_pct, portfolio_score_pct, composite_pri, readiness_band, project_count, verified_project_count";
    private static final String COHORT_COLUMNS =
            "batch_code, topic_domain, sample_count, avg_accuracy_pct, min_accuracy_pct, max_accuracy_pct, weakness_count";

    private static final RowMapper<UserProfile> USER_MAPPER = new RowMapper<UserProfile>() {
        @Override
        public UserProfile map(ResultSet rs) throws SQLException {
            return new UserProfile(
                    readUuid(rs, "id"), rs.getString("email"), rs.getString("roll_number"),
                    rs.getString("full_name"), UserRole.fromCode(rs.getString("role")),
                    rs.getString("batch_code"), rs.getString("department"), rs.getDouble("cgpa"),
                    rs.getString("password_hash"), rs.getString("password_salt"), readInstant(rs, "created_at"));
        }
    };

    private static final RowMapper<QuestionOption> OPTION_MAPPER = new RowMapper<QuestionOption>() {
        @Override
        public QuestionOption map(ResultSet rs) throws SQLException {
            return new QuestionOption(
                    readUuid(rs, "id"), readUuid(rs, "question_id"), rs.getString("option_label"),
                    rs.getString("option_text"), rs.getDouble("option_weight"), rs.getString("trait_axis"),
                    rs.getBoolean("is_optimal"), rs.getInt("display_order"));
        }
    };

    private static final RowMapper<Attempt> ATTEMPT_MAPPER = new RowMapper<Attempt>() {
        @Override
        public Attempt map(ResultSet rs) throws SQLException {
            return new Attempt(
                    readUuid(rs, "id"), readUuid(rs, "user_id"), readUuid(rs, "blueprint_id"),
                    readInstant(rs, "started_at"), readNullableInstant(rs, "submitted_at"),
                    rs.getInt("elapsed_seconds"), rs.getBoolean("auto_submitted"),
                    rs.getDouble("test_score_pct"), rs.getDouble("portfolio_score_pct"),
                    rs.getDouble("composite_pri"), ReadinessBand.fromCode(rs.getString("readiness_band")));
        }
    };

    private static final RowMapper<AttemptResponse> RESPONSE_MAPPER = new RowMapper<AttemptResponse>() {
        @Override
        public AttemptResponse map(ResultSet rs) throws SQLException {
            return new AttemptResponse(
                    readUuid(rs, "id"), readUuid(rs, "attempt_id"), readUuid(rs, "question_id"),
                    readUuid(rs, "selected_option_id"), rs.getString("raw_text_answer"),
                    rs.getDouble("earned_weight"), rs.getDouble("max_weight"),
                    rs.getInt("time_spent_seconds"), rs.getBoolean("flagged"));
        }
    };

    private static final RowMapper<TopicMetric> TOPIC_METRIC_MAPPER = new RowMapper<TopicMetric>() {
        @Override
        public TopicMetric map(ResultSet rs) throws SQLException {
            return new TopicMetric(
                    readUuid(rs, "id"), readUuid(rs, "attempt_id"),
                    TopicDomain.fromCode(rs.getString("topic_domain")),
                    rs.getDouble("earned_points"), rs.getDouble("max_points"),
                    rs.getDouble("accuracy_pct"), MasteryStatus.fromCode(rs.getString("mastery_status")));
        }
    };

    private static final RowMapper<PortfolioArtifact> PORTFOLIO_MAPPER = new RowMapper<PortfolioArtifact>() {
        @Override
        public PortfolioArtifact map(ResultSet rs) throws SQLException {
            return new PortfolioArtifact(
                    readUuid(rs, "id"), readUuid(rs, "user_id"), rs.getString("title"),
                    ProjectType.fromCode(rs.getString("project_type")), rs.getString("tech_stack"),
                    rs.getString("summary"), rs.getString("repo_url"), rs.getString("live_demo_url"),
                    rs.getString("proof_evidence"), rs.getInt("complexity_score"),
                    rs.getBoolean("verified_by_admin"), rs.getDouble("computed_score"),
                    readInstant(rs, "created_at"));
        }
    };

    private static final RowMapper<Company> COMPANY_MAPPER = new RowMapper<Company>() {
        @Override
        public Company map(ResultSet rs) throws SQLException {
            return new Company(
                    readUuid(rs, "id"), rs.getString("name"), rs.getString("tier"),
                    rs.getString("industry"), rs.getString("hiring_cycle"), rs.getString("overview"));
        }
    };

    private static final RowMapper<RoleTopicCutoff> CUTOFF_MAPPER = new RowMapper<RoleTopicCutoff>() {
        @Override
        public RoleTopicCutoff map(ResultSet rs) throws SQLException {
            return new RoleTopicCutoff(
                    readUuid(rs, "id"), readUuid(rs, "role_id"),
                    TopicDomain.fromCode(rs.getString("topic_domain")), rs.getDouble("min_topic_pct"));
        }
    };

    private static final RowMapper<LeaderboardEntry> LEADERBOARD_MAPPER = new RowMapper<LeaderboardEntry>() {
        @Override
        public LeaderboardEntry map(ResultSet rs) throws SQLException {
            return new LeaderboardEntry(
                    rs.getInt("batch_rank"), readUuid(rs, "user_id"), rs.getString("roll_number"),
                    rs.getString("full_name"), rs.getString("batch_code"), rs.getString("department"),
                    rs.getDouble("cgpa"), readUuid(rs, "attempt_id"), rs.getDouble("test_score_pct"),
                    rs.getDouble("portfolio_score_pct"), rs.getDouble("composite_pri"),
                    ReadinessBand.fromCode(rs.getString("readiness_band")),
                    rs.getInt("project_count"), rs.getInt("verified_project_count"));
        }
    };

    private static final RowMapper<CohortTopicWeakness> COHORT_MAPPER = new RowMapper<CohortTopicWeakness>() {
        @Override
        public CohortTopicWeakness map(ResultSet rs) throws SQLException {
            return new CohortTopicWeakness(
                    rs.getString("batch_code"), TopicDomain.fromCode(rs.getString("topic_domain")),
                    rs.getInt("sample_count"), rs.getDouble("avg_accuracy_pct"),
                    rs.getDouble("min_accuracy_pct"), rs.getDouble("max_accuracy_pct"),
                    rs.getInt("weakness_count"));
        }
    };

    private final JdbcConnectionPool pool;
    private final AttemptTransactionHook attemptHook;

    public JdbcPlacementRepository(JdbcConnectionPool pool) {
        this(pool, new AttemptTransactionHook() {
            @Override
            public void afterResponsesInserted(Connection connection, Attempt attempt) {
            }
        });
    }

    JdbcPlacementRepository(JdbcConnectionPool pool, AttemptTransactionHook attemptHook) {
        this.pool = Objects.requireNonNull(pool, "pool must not be null");
        this.attemptHook = Objects.requireNonNull(attemptHook, "attemptHook must not be null");
    }

    // -------------------------------------------------------------------------
    // Users
    // -------------------------------------------------------------------------

    @Override
    public UserProfile findUserById(UUID userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        return queryOne("SELECT " + USER_COLUMNS + " FROM users WHERE id = ?", idBinder(userId), USER_MAPPER);
    }

    @Override
    public UserProfile findUserByEmail(String email) {
        Objects.requireNonNull(email, "email must not be null");
        return queryOne(
                "SELECT " + USER_COLUMNS + " FROM users WHERE LOWER(email) = LOWER(?)",
                textBinder(email.trim()), USER_MAPPER);
    }

    @Override
    public UserProfile findUserByRollNumber(String rollNumber) {
        Objects.requireNonNull(rollNumber, "rollNumber must not be null");
        return queryOne(
                "SELECT " + USER_COLUMNS + " FROM users WHERE LOWER(roll_number) = LOWER(?)",
                textBinder(rollNumber.trim()), USER_MAPPER);
    }

    @Override
    public UserProfile findUserByEmailOrRollNumber(String identifier) {
        Objects.requireNonNull(identifier, "identifier must not be null");
        final String trimmed = identifier.trim();
        return queryOne(
                "SELECT " + USER_COLUMNS + " FROM users WHERE LOWER(email) = LOWER(?) OR LOWER(roll_number) = LOWER(?)",
                new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        ps.setString(1, trimmed);
                        ps.setString(2, trimmed);
                    }
                }, USER_MAPPER);
    }

    @Override
    public List<UserProfile> findAllUsers() {
        return queryList(
                "SELECT " + USER_COLUMNS + " FROM users ORDER BY batch_code ASC, roll_number ASC",
                NO_BINDER, USER_MAPPER);
    }

    @Override
    public List<UserProfile> findUsersByRole(UserRole role) {
        Objects.requireNonNull(role, "role must not be null");
        return queryList(
                "SELECT " + USER_COLUMNS + " FROM users WHERE role = ? ORDER BY batch_code ASC, roll_number ASC",
                textBinder(role.code()), USER_MAPPER);
    }

    @Override
    public UserProfile createUser(final UserProfile user) {
        Objects.requireNonNull(user, "user must not be null");
        String sql = "INSERT INTO users (id, email, roll_number, full_name, role, batch_code, "
                + "department, cgpa, password_hash, password_salt, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        executeUpdateInTx(sql, new SqlBinder() {
            @Override
            public void bind(PreparedStatement ps) throws SQLException {
                ps.setObject(1, user.id());
                bindUserFields(ps, 2, user);
                ps.setTimestamp(11, Timestamp.from(user.createdAt()));
            }
        }, null);
        return user;
    }

    @Override
    public UserProfile updateUser(final UserProfile user) {
        Objects.requireNonNull(user, "user must not be null");
        String sql = "UPDATE users SET email = ?, roll_number = ?, full_name = ?, role = ?, "
                + "batch_code = ?, department = ?, cgpa = ?, password_hash = ?, password_salt = ? WHERE id = ?";
        executeUpdateInTx(sql, new SqlBinder() {
            @Override
            public void bind(PreparedStatement ps) throws SQLException {
                bindUserFields(ps, 1, user);
                ps.setObject(10, user.id());
            }
        }, "User not found for update: " + user.id());
        return user;
    }

    private static void bindUserFields(PreparedStatement ps, int start, UserProfile u) throws SQLException {
        ps.setString(start, u.email());
        ps.setString(start + 1, u.rollNumber());
        ps.setString(start + 2, u.fullName());
        ps.setString(start + 3, u.role().code());
        ps.setString(start + 4, u.batchCode());
        ps.setString(start + 5, u.department());
        ps.setDouble(start + 6, u.cgpa());
        ps.setString(start + 7, u.passwordHash());
        ps.setString(start + 8, u.passwordSalt());
    }

    // -------------------------------------------------------------------------
    // Questions & Options
    // -------------------------------------------------------------------------

    @Override
    public AssessmentQuestion findQuestionById(final UUID questionId) {
        Objects.requireNonNull(questionId, "questionId must not be null");
        return withConnection(new SqlFunction<Connection, AssessmentQuestion>() {
            @Override
            public AssessmentQuestion apply(Connection conn) throws SQLException {
                String sql = "SELECT " + QUESTION_COLUMNS + " FROM questions WHERE id = ?";
                final List<QuestionOption> options = fetchOptionsByQuestionId(conn, questionId);
                return queryOne(conn, sql, idBinder(questionId), new RowMapper<AssessmentQuestion>() {
                    @Override
                    public AssessmentQuestion map(ResultSet rs) throws SQLException {
                        return mapQuestion(rs, options);
                    }
                });
            }
        });
    }

    @Override
    public List<AssessmentQuestion> findAllQuestions() {
        return findQuestions(null, null, null);
    }

    @Override
    public List<AssessmentQuestion> findQuestions(
            final QuestionType typeFilter,
            final TopicDomain topicFilter,
            final Boolean activeFilter
    ) {
        return withConnection(new SqlFunction<Connection, List<AssessmentQuestion>>() {
            @Override
            public List<AssessmentQuestion> apply(Connection conn) throws SQLException {
                StringBuilder sql = new StringBuilder("SELECT ").append(QUESTION_COLUMNS).append(" FROM questions WHERE 1 = 1");
                final List<Object> params = new ArrayList<>();
                if (typeFilter != null) {
                    sql.append(" AND question_type = ?");
                    params.add(typeFilter.code());
                }
                if (topicFilter != null) {
                    sql.append(" AND topic_domain = ?");
                    params.add(topicFilter.code());
                }
                if (activeFilter != null) {
                    sql.append(" AND active = ?");
                    params.add(activeFilter);
                }
                sql.append(" ORDER BY created_at ASC, id ASC");
                final Map<UUID, List<QuestionOption>> optionsByQuestion = fetchAllOptionsGrouped(conn);
                return queryList(conn, sql.toString(), new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        for (int i = 0; i < params.size(); i++) {
                            Object param = params.get(i);
                            if (param instanceof Boolean) {
                                ps.setBoolean(i + 1, (Boolean) param);
                            } else {
                                ps.setString(i + 1, param.toString());
                            }
                        }
                    }
                }, groupedQuestionMapper(optionsByQuestion));
            }
        });
    }

    @Override
    public AssessmentQuestion createQuestion(final AssessmentQuestion question) {
        Objects.requireNonNull(question, "question must not be null");
        return inTransaction(new SqlFunction<Connection, AssessmentQuestion>() {
            @Override
            public AssessmentQuestion apply(Connection conn) throws SQLException {
                String sql = "INSERT INTO questions (id, question_type, topic_domain, tech_stack, difficulty_tier, "
                        + "base_weight, negative_penalty, prompt, accepted_answer, explanation, active, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                execUpdate(conn, sql, new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        ps.setObject(1, question.id());
                        bindQuestionFields(ps, 2, question);
                        ps.setTimestamp(12, Timestamp.from(question.createdAt()));
                    }
                }, null);
                insertQuestionOptions(conn, question.id(), question.options());
                return question;
            }
        });
    }

    @Override
    public AssessmentQuestion updateQuestion(final AssessmentQuestion question) {
        Objects.requireNonNull(question, "question must not be null");
        return inTransaction(new SqlFunction<Connection, AssessmentQuestion>() {
            @Override
            public AssessmentQuestion apply(Connection conn) throws SQLException {
                String sql = "UPDATE questions SET question_type = ?, topic_domain = ?, tech_stack = ?, "
                        + "difficulty_tier = ?, base_weight = ?, negative_penalty = ?, prompt = ?, "
                        + "accepted_answer = ?, explanation = ?, active = ? WHERE id = ?";
                execUpdate(conn, sql, new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        bindQuestionFields(ps, 1, question);
                        ps.setObject(11, question.id());
                    }
                }, "Question not found for update: " + question.id());
                execUpdate(conn, "DELETE FROM question_options WHERE question_id = ?", idBinder(question.id()), null);
                insertQuestionOptions(conn, question.id(), question.options());
                return question;
            }
        });
    }

    @Override
    public void setQuestionActive(UUID questionId, boolean active) {
        Objects.requireNonNull(questionId, "questionId must not be null");
        executeUpdateInTx(
                "UPDATE questions SET active = ? WHERE id = ?",
                flagAndIdBinder(active, questionId),
                "Question not found: " + questionId);
    }

    @Override
    public boolean deleteQuestion(UUID questionId) {
        return deleteById("DELETE FROM questions WHERE id = ?", questionId, "questionId");
    }

    private static void bindQuestionFields(PreparedStatement ps, int start, AssessmentQuestion q) throws SQLException {
        ps.setString(start, q.questionType().code());
        ps.setString(start + 1, q.topicDomain().code());
        ps.setString(start + 2, q.techStack());
        ps.setString(start + 3, q.difficultyTier().code());
        ps.setDouble(start + 4, q.baseWeight());
        ps.setDouble(start + 5, q.negativePenalty());
        ps.setString(start + 6, q.prompt());
        setNullableString(ps, start + 7, q.acceptedAnswer());
        ps.setString(start + 8, q.explanation());
        ps.setBoolean(start + 9, q.active());
    }

    private void insertQuestionOptions(Connection conn, UUID questionId, List<QuestionOption> options) throws SQLException {
        if (options.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO question_options (id, question_id, option_label, option_text, "
                + "option_weight, trait_axis, is_optimal, display_order) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (QuestionOption option : options) {
                ps.setObject(1, option.id());
                ps.setObject(2, questionId);
                ps.setString(3, option.optionLabel());
                ps.setString(4, option.optionText());
                ps.setDouble(5, option.optionWeight());
                setNullableString(ps, 6, option.traitAxis());
                ps.setBoolean(7, option.optimal());
                ps.setInt(8, option.displayOrder());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    // -------------------------------------------------------------------------
    // Assessment Blueprints
    // -------------------------------------------------------------------------

    @Override
    public AssessmentBlueprint findBlueprintById(final UUID blueprintId) {
        Objects.requireNonNull(blueprintId, "blueprintId must not be null");
        return withConnection(new SqlFunction<Connection, AssessmentBlueprint>() {
            @Override
            public AssessmentBlueprint apply(Connection conn) throws SQLException {
                final List<UUID> qIds = fetchBlueprintQuestionIds(conn, blueprintId);
                return queryOne(
                        conn,
                        "SELECT " + BLUEPRINT_COLUMNS + " FROM assessment_blueprints WHERE id = ?",
                        idBinder(blueprintId),
                        new RowMapper<AssessmentBlueprint>() {
                            @Override
                            public AssessmentBlueprint map(ResultSet rs) throws SQLException {
                                return mapBlueprint(rs, qIds);
                            }
                        });
            }
        });
    }

    @Override
    public List<AssessmentBlueprint> findAllBlueprints(final boolean publishedOnly) {
        return withConnection(new SqlFunction<Connection, List<AssessmentBlueprint>>() {
            @Override
            public List<AssessmentBlueprint> apply(Connection conn) throws SQLException {
                String sql = "SELECT " + BLUEPRINT_COLUMNS + " FROM assessment_blueprints"
                        + (publishedOnly ? " WHERE published = TRUE" : "")
                        + " ORDER BY created_at ASC, title ASC";
                final Map<UUID, List<UUID>> grouped = fetchAllBlueprintQuestionIds(conn);
                return queryList(conn, sql, NO_BINDER, new RowMapper<AssessmentBlueprint>() {
                    @Override
                    public AssessmentBlueprint map(ResultSet rs) throws SQLException {
                        return mapBlueprint(rs, getListOrEmpty(grouped, readUuid(rs, "id")));
                    }
                });
            }
        });
    }

    @Override
    public List<AssessmentQuestion> findQuestionsForBlueprint(final UUID blueprintId) {
        Objects.requireNonNull(blueprintId, "blueprintId must not be null");
        return withConnection(new SqlFunction<Connection, List<AssessmentQuestion>>() {
            @Override
            public List<AssessmentQuestion> apply(Connection conn) throws SQLException {
                String sql = "SELECT q.id, q.question_type, q.topic_domain, q.tech_stack, q.difficulty_tier, "
                        + "q.base_weight, q.negative_penalty, q.prompt, q.accepted_answer, q.explanation, "
                        + "q.active, q.created_at FROM blueprint_questions bq "
                        + "INNER JOIN questions q ON q.id = bq.question_id "
                        + "WHERE bq.blueprint_id = ? ORDER BY bq.display_order ASC";
                Map<UUID, List<QuestionOption>> optionsByQuestion = fetchAllOptionsGrouped(conn);
                return queryList(conn, sql, idBinder(blueprintId), groupedQuestionMapper(optionsByQuestion));
            }
        });
    }

    @Override
    public AssessmentBlueprint createBlueprint(final AssessmentBlueprint blueprint) {
        Objects.requireNonNull(blueprint, "blueprint must not be null");
        return inTransaction(new SqlFunction<Connection, AssessmentBlueprint>() {
            @Override
            public AssessmentBlueprint apply(Connection conn) throws SQLException {
                String sql = "INSERT INTO assessment_blueprints (id, title, description, duration_seconds, "
                        + "test_weight_pct, portfolio_weight_pct, passing_pri, published, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                execUpdate(conn, sql, new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        ps.setObject(1, blueprint.id());
                        bindBlueprintFields(ps, 2, blueprint);
                        ps.setTimestamp(9, Timestamp.from(blueprint.createdAt()));
                    }
                }, null);
                insertBlueprintQuestions(conn, blueprint.id(), blueprint.questionIds());
                return blueprint;
            }
        });
    }

    @Override
    public AssessmentBlueprint updateBlueprint(final AssessmentBlueprint blueprint) {
        Objects.requireNonNull(blueprint, "blueprint must not be null");
        return inTransaction(new SqlFunction<Connection, AssessmentBlueprint>() {
            @Override
            public AssessmentBlueprint apply(Connection conn) throws SQLException {
                String sql = "UPDATE assessment_blueprints SET title = ?, description = ?, duration_seconds = ?, "
                        + "test_weight_pct = ?, portfolio_weight_pct = ?, passing_pri = ?, published = ? WHERE id = ?";
                execUpdate(conn, sql, new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        bindBlueprintFields(ps, 1, blueprint);
                        ps.setObject(8, blueprint.id());
                    }
                }, "Blueprint not found for update: " + blueprint.id());
                execUpdate(conn, "DELETE FROM blueprint_questions WHERE blueprint_id = ?", idBinder(blueprint.id()), null);
                insertBlueprintQuestions(conn, blueprint.id(), blueprint.questionIds());
                return blueprint;
            }
        });
    }

    @Override
    public boolean deleteBlueprint(UUID blueprintId) {
        return deleteById("DELETE FROM assessment_blueprints WHERE id = ?", blueprintId, "blueprintId");
    }

    private static void bindBlueprintFields(PreparedStatement ps, int start, AssessmentBlueprint bp) throws SQLException {
        ps.setString(start, bp.title());
        ps.setString(start + 1, bp.description());
        ps.setInt(start + 2, bp.durationSeconds());
        ps.setDouble(start + 3, bp.testWeightPct());
        ps.setDouble(start + 4, bp.portfolioWeightPct());
        ps.setDouble(start + 5, bp.passingPri());
        ps.setBoolean(start + 6, bp.published());
    }

    private void insertBlueprintQuestions(Connection conn, UUID blueprintId, List<UUID> questionIds) throws SQLException {
        if (questionIds.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO blueprint_questions (blueprint_id, question_id, display_order) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int order = 1;
            for (UUID qId : questionIds) {
                ps.setObject(1, blueprintId);
                ps.setObject(2, qId);
                ps.setInt(3, order++);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    // -------------------------------------------------------------------------
    // Attempts, Responses & Topic Metrics
    // -------------------------------------------------------------------------

    @Override
    public Attempt saveSubmittedAttempt(
            final Attempt attempt,
            final List<AttemptResponse> responses,
            final List<TopicMetric> topicMetrics
    ) {
        Objects.requireNonNull(attempt, "attempt must not be null");
        Objects.requireNonNull(responses, "responses must not be null");
        Objects.requireNonNull(topicMetrics, "topicMetrics must not be null");

        return inTransaction(new SqlFunction<Connection, Attempt>() {
            @Override
            public Attempt apply(Connection conn) throws SQLException {
                String insertAttempt = "INSERT INTO attempts (" + ATTEMPT_COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                execUpdate(conn, insertAttempt, new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        ps.setObject(1, attempt.id());
                        ps.setObject(2, attempt.userId());
                        ps.setObject(3, attempt.blueprintId());
                        ps.setTimestamp(4, Timestamp.from(attempt.startedAt()));
                        setNullableTimestamp(ps, 5, attempt.submittedAt());
                        ps.setInt(6, attempt.elapsedSeconds());
                        ps.setBoolean(7, attempt.autoSubmitted());
                        ps.setDouble(8, attempt.testScorePct());
                        ps.setDouble(9, attempt.portfolioScorePct());
                        ps.setDouble(10, attempt.compositePri());
                        ps.setString(11, attempt.readinessBand().code());
                    }
                }, null);

                if (!responses.isEmpty()) {
                    String insertResponse = "INSERT INTO attempt_responses (id, attempt_id, question_id, "
                            + "selected_option_id, raw_text_answer, earned_weight, max_weight, "
                            + "time_spent_seconds, flagged) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(insertResponse)) {
                        for (AttemptResponse r : responses) {
                            ps.setObject(1, r.id());
                            ps.setObject(2, attempt.id());
                            ps.setObject(3, r.questionId());
                            setNullableUuid(ps, 4, r.selectedOptionId());
                            setNullableString(ps, 5, r.rawTextAnswer());
                            ps.setDouble(6, r.earnedWeight());
                            ps.setDouble(7, r.maxWeight());
                            ps.setInt(8, r.timeSpentSeconds());
                            ps.setBoolean(9, r.flagged());
                            ps.addBatch();
                        }
                        ps.executeBatch();
                    }
                }

                attemptHook.afterResponsesInserted(conn, attempt);

                if (!topicMetrics.isEmpty()) {
                    String insertMetric = "INSERT INTO attempt_topic_metrics (id, attempt_id, topic_domain, "
                            + "earned_points, max_points, accuracy_pct, mastery_status) VALUES (?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(insertMetric)) {
                        for (TopicMetric m : topicMetrics) {
                            ps.setObject(1, m.id());
                            ps.setObject(2, attempt.id());
                            ps.setString(3, m.topicDomain().code());
                            ps.setDouble(4, m.earnedPoints());
                            ps.setDouble(5, m.maxPoints());
                            ps.setDouble(6, m.accuracyPct());
                            ps.setString(7, m.masteryStatus().code());
                            ps.addBatch();
                        }
                        ps.executeBatch();
                    }
                }
                return attempt;
            }
        });
    }

    @Override
    public Attempt findAttemptById(UUID attemptId) {
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        return queryOne("SELECT " + ATTEMPT_COLUMNS + " FROM attempts WHERE id = ?", idBinder(attemptId), ATTEMPT_MAPPER);
    }

    @Override
    public List<Attempt> findAttemptsByUser(UUID userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        return queryList(
                "SELECT " + ATTEMPT_COLUMNS + " FROM attempts WHERE user_id = ? ORDER BY COALESCE(submitted_at, started_at) DESC, id DESC",
                idBinder(userId), ATTEMPT_MAPPER);
    }

    @Override
    public Attempt findLatestAttemptByUser(UUID userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        return queryOne(
                "SELECT " + ATTEMPT_COLUMNS + " FROM attempts WHERE user_id = ? AND submitted_at IS NOT NULL ORDER BY submitted_at DESC, id DESC LIMIT 1",
                idBinder(userId), ATTEMPT_MAPPER);
    }

    @Override
    public List<AttemptResponse> findResponsesByAttempt(UUID attemptId) {
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        return queryList(
                "SELECT id, attempt_id, question_id, selected_option_id, raw_text_answer, earned_weight, max_weight, "
                        + "time_spent_seconds, flagged FROM attempt_responses WHERE attempt_id = ? ORDER BY id ASC",
                idBinder(attemptId), RESPONSE_MAPPER);
    }

    @Override
    public List<TopicMetric> findTopicMetricsByAttempt(UUID attemptId) {
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        return queryList(
                "SELECT id, attempt_id, topic_domain, earned_points, max_points, accuracy_pct, mastery_status "
                        + "FROM attempt_topic_metrics WHERE attempt_id = ? ORDER BY topic_domain ASC",
                idBinder(attemptId), TOPIC_METRIC_MAPPER);
    }

    @Override
    public void updateAttemptPortfolioAndPri(
            final UUID attemptId,
            final double portfolioScorePct,
            final double compositePri,
            final ReadinessBand readinessBand
    ) {
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        Objects.requireNonNull(readinessBand, "readinessBand must not be null");
        executeUpdateInTx(
                "UPDATE attempts SET portfolio_score_pct = ?, composite_pri = ?, readiness_band = ? WHERE id = ?",
                new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        ps.setDouble(1, portfolioScorePct);
                        ps.setDouble(2, compositePri);
                        ps.setString(3, readinessBand.code());
                        ps.setObject(4, attemptId);
                    }
                },
                "Attempt not found for PRI update: " + attemptId);
    }

    // -------------------------------------------------------------------------
    // Portfolio Projects
    // -------------------------------------------------------------------------

    @Override
    public PortfolioArtifact findPortfolioProjectById(UUID projectId) {
        Objects.requireNonNull(projectId, "projectId must not be null");
        return queryOne("SELECT " + PORTFOLIO_COLUMNS + " FROM portfolio_projects WHERE id = ?", idBinder(projectId), PORTFOLIO_MAPPER);
    }

    @Override
    public List<PortfolioArtifact> findPortfolioProjectsByUser(UUID userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        return queryList(
                "SELECT " + PORTFOLIO_COLUMNS + " FROM portfolio_projects WHERE user_id = ? ORDER BY created_at DESC, id ASC",
                idBinder(userId), PORTFOLIO_MAPPER);
    }

    @Override
    public List<PortfolioArtifact> findAllPortfolioProjects() {
        return queryList(
                "SELECT " + PORTFOLIO_COLUMNS + " FROM portfolio_projects ORDER BY verified_by_admin ASC, created_at DESC",
                NO_BINDER, PORTFOLIO_MAPPER);
    }

    @Override
    public PortfolioArtifact createPortfolioProject(final PortfolioArtifact artifact) {
        Objects.requireNonNull(artifact, "artifact must not be null");
        String sql = "INSERT INTO portfolio_projects (" + PORTFOLIO_COLUMNS + ") "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        executeUpdateInTx(sql, new SqlBinder() {
            @Override
            public void bind(PreparedStatement ps) throws SQLException {
                ps.setObject(1, artifact.id());
                ps.setObject(2, artifact.userId());
                bindPortfolioFields(ps, 3, artifact);
                ps.setTimestamp(13, Timestamp.from(artifact.createdAt()));
            }
        }, null);
        return artifact;
    }

    @Override
    public PortfolioArtifact updatePortfolioProject(final PortfolioArtifact artifact) {
        Objects.requireNonNull(artifact, "artifact must not be null");
        String sql = "UPDATE portfolio_projects SET title = ?, project_type = ?, tech_stack = ?, summary = ?, "
                + "repo_url = ?, live_demo_url = ?, proof_evidence = ?, complexity_score = ?, "
                + "verified_by_admin = ?, computed_score = ? WHERE id = ?";
        executeUpdateInTx(sql, new SqlBinder() {
            @Override
            public void bind(PreparedStatement ps) throws SQLException {
                bindPortfolioFields(ps, 1, artifact);
                ps.setObject(11, artifact.id());
            }
        }, "Portfolio project not found for update: " + artifact.id());
        return artifact;
    }

    @Override
    public void setPortfolioProjectVerified(UUID projectId, boolean verified) {
        Objects.requireNonNull(projectId, "projectId must not be null");
        executeUpdateInTx(
                "UPDATE portfolio_projects SET verified_by_admin = ? WHERE id = ?",
                flagAndIdBinder(verified, projectId),
                "Portfolio project not found: " + projectId);
    }

    @Override
    public boolean deletePortfolioProject(UUID projectId) {
        return deleteById("DELETE FROM portfolio_projects WHERE id = ?", projectId, "projectId");
    }

    private static void bindPortfolioFields(PreparedStatement ps, int start, PortfolioArtifact a) throws SQLException {
        ps.setString(start, a.title());
        ps.setString(start + 1, a.projectType().code());
        ps.setString(start + 2, a.techStack());
        ps.setString(start + 3, a.summary());
        ps.setString(start + 4, a.repoUrl());
        setNullableString(ps, start + 5, a.liveDemoUrl());
        ps.setString(start + 6, a.proofEvidence());
        ps.setInt(start + 7, a.complexityScore());
        ps.setBoolean(start + 8, a.verifiedByEvaluator());
        ps.setDouble(start + 9, a.computedScore());
    }

    // -------------------------------------------------------------------------
    // Companies, Roles & Topic Cutoffs
    // -------------------------------------------------------------------------

    @Override
    public Company findCompanyById(UUID companyId) {
        Objects.requireNonNull(companyId, "companyId must not be null");
        return queryOne("SELECT " + COMPANY_COLUMNS + " FROM companies WHERE id = ?", idBinder(companyId), COMPANY_MAPPER);
    }

    @Override
    public List<Company> findAllCompanies() {
        return queryList("SELECT " + COMPANY_COLUMNS + " FROM companies ORDER BY name ASC", NO_BINDER, COMPANY_MAPPER);
    }

    @Override
    public Company createCompany(final Company company) {
        Objects.requireNonNull(company, "company must not be null");
        executeUpdateInTx(
                "INSERT INTO companies (" + COMPANY_COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?)",
                new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        ps.setObject(1, company.id());
                        bindCompanyFields(ps, 2, company);
                    }
                }, null);
        return company;
    }

    @Override
    public Company updateCompany(final Company company) {
        Objects.requireNonNull(company, "company must not be null");
        executeUpdateInTx(
                "UPDATE companies SET name = ?, tier = ?, industry = ?, hiring_cycle = ?, overview = ? WHERE id = ?",
                new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        bindCompanyFields(ps, 1, company);
                        ps.setObject(6, company.id());
                    }
                }, "Company not found for update: " + company.id());
        return company;
    }

    @Override
    public boolean deleteCompany(UUID companyId) {
        return deleteById("DELETE FROM companies WHERE id = ?", companyId, "companyId");
    }

    private static void bindCompanyFields(PreparedStatement ps, int start, Company c) throws SQLException {
        ps.setString(start, c.name());
        ps.setString(start + 1, c.tier());
        ps.setString(start + 2, c.industry());
        ps.setString(start + 3, c.hiringCycle());
        ps.setString(start + 4, c.overview());
    }

    @Override
    public CompanyRole findCompanyRoleById(final UUID roleId) {
        Objects.requireNonNull(roleId, "roleId must not be null");
        return withConnection(new SqlFunction<Connection, CompanyRole>() {
            @Override
            public CompanyRole apply(Connection conn) throws SQLException {
                final List<RoleTopicCutoff> cutoffs = fetchCutoffsByRole(conn, roleId);
                return queryOne(
                        conn,
                        "SELECT " + ROLE_COLUMNS + " FROM company_roles WHERE id = ?",
                        idBinder(roleId),
                        new RowMapper<CompanyRole>() {
                            @Override
                            public CompanyRole map(ResultSet rs) throws SQLException {
                                return mapCompanyRole(rs, cutoffs);
                            }
                        });
            }
        });
    }

    @Override
    public List<CompanyRole> findRolesByCompany(final UUID companyId) {
        Objects.requireNonNull(companyId, "companyId must not be null");
        return queryRoles("WHERE company_id = ? ", idBinder(companyId));
    }

    @Override
    public List<CompanyRole> findAllCompanyRoles() {
        return queryRoles("", NO_BINDER);
    }

    private List<CompanyRole> queryRoles(final String whereClause, final SqlBinder binder) {
        return withConnection(new SqlFunction<Connection, List<CompanyRole>>() {
            @Override
            public List<CompanyRole> apply(Connection conn) throws SQLException {
                final Map<UUID, List<RoleTopicCutoff>> cutoffsByRole = fetchAllCutoffsGrouped(conn);
                String sql = "SELECT " + ROLE_COLUMNS + " FROM company_roles " + whereClause + "ORDER BY min_pri DESC, role_title ASC";
                return queryList(conn, sql, binder, new RowMapper<CompanyRole>() {
                    @Override
                    public CompanyRole map(ResultSet rs) throws SQLException {
                        return mapCompanyRole(rs, getListOrEmpty(cutoffsByRole, readUuid(rs, "id")));
                    }
                });
            }
        });
    }

    @Override
    public CompanyRole createCompanyRole(final CompanyRole role) {
        Objects.requireNonNull(role, "role must not be null");
        return inTransaction(new SqlFunction<Connection, CompanyRole>() {
            @Override
            public CompanyRole apply(Connection conn) throws SQLException {
                String sql = "INSERT INTO company_roles (" + ROLE_COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                execUpdate(conn, sql, new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        ps.setObject(1, role.id());
                        bindRoleFields(ps, 2, role);
                    }
                }, null);
                insertRoleTopicCutoffs(conn, role.id(), role.topicCutoffs());
                return role;
            }
        });
    }

    @Override
    public CompanyRole updateCompanyRole(final CompanyRole role) {
        Objects.requireNonNull(role, "role must not be null");
        return inTransaction(new SqlFunction<Connection, CompanyRole>() {
            @Override
            public CompanyRole apply(Connection conn) throws SQLException {
                String sql = "UPDATE company_roles SET company_id = ?, role_title = ?, min_pri = ?, min_cgpa = ?, "
                        + "preferred_project_type = ?, required_stack = ?, ctc_band = ?, recommended_courses = ? WHERE id = ?";
                execUpdate(conn, sql, new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        bindRoleFields(ps, 1, role);
                        ps.setObject(9, role.id());
                    }
                }, "CompanyRole not found for update: " + role.id());
                execUpdate(conn, "DELETE FROM role_topic_cutoffs WHERE role_id = ?", idBinder(role.id()), null);
                insertRoleTopicCutoffs(conn, role.id(), role.topicCutoffs());
                return role;
            }
        });
    }

    @Override
    public boolean deleteCompanyRole(UUID roleId) {
        return deleteById("DELETE FROM company_roles WHERE id = ?", roleId, "roleId");
    }

    private static void bindRoleFields(PreparedStatement ps, int start, CompanyRole r) throws SQLException {
        ps.setObject(start, r.companyId());
        ps.setString(start + 1, r.roleTitle());
        ps.setDouble(start + 2, r.minPri());
        ps.setDouble(start + 3, r.minCgpa());
        ps.setString(start + 4, r.preferredProjectType().code());
        ps.setString(start + 5, r.requiredStack());
        ps.setString(start + 6, r.ctcBand());
        ps.setString(start + 7, r.recommendedCourses());
    }

    private void insertRoleTopicCutoffs(Connection conn, UUID roleId, List<RoleTopicCutoff> cutoffs) throws SQLException {
        if (cutoffs.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO role_topic_cutoffs (id, role_id, topic_domain, min_topic_pct) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (RoleTopicCutoff cutoff : cutoffs) {
                ps.setObject(1, cutoff.id());
                ps.setObject(2, roleId);
                ps.setString(3, cutoff.topicDomain().code());
                ps.setDouble(4, cutoff.minTopicPct());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    // -------------------------------------------------------------------------
    // Analytical SQL Queries
    // -------------------------------------------------------------------------

    @Override
    public List<CompanyRoleMatch> evaluateCompanyCutoffsForUser(final UUID userId, UUID attemptId) {
        Objects.requireNonNull(userId, "userId must not be null");
        final UserProfile candidate = findUserById(userId);
        if (candidate == null) {
            throw new DatabaseConnectionException("Candidate not found: " + userId);
        }
        Attempt targetAttempt = attemptId != null ? findAttemptById(attemptId) : findLatestAttemptByUser(userId);
        final double candidatePri = targetAttempt != null ? targetAttempt.compositePri() : 0.0;
        final UUID resolvedAttemptId = targetAttempt != null ? targetAttempt.id() : null;

        return withConnection(new SqlFunction<Connection, List<CompanyRoleMatch>>() {
            @Override
            public List<CompanyRoleMatch> apply(Connection conn) throws SQLException {
                Set<ProjectType> userProjectTypes = fetchProjectTypesForUser(conn, userId);
                String sql =
                        "SELECT c.id AS company_id, c.name AS company_name, c.tier, c.industry, c.hiring_cycle, c.overview, "
                        + "r.id AS role_id, r.role_title, r.min_pri, r.min_cgpa, r.preferred_project_type, "
                        + "r.required_stack, r.ctc_band, r.recommended_courses, "
                        + "GREATEST(0.0, r.min_pri - ?) AS pri_gap, GREATEST(0.0, r.min_cgpa - ?) AS cgpa_gap, "
                        + "rtc.id AS cutoff_id, rtc.topic_domain, rtc.min_topic_pct, "
                        + "COALESCE(m.accuracy_pct, 0.0) AS candidate_topic_pct, "
                        + "GREATEST(0.0, rtc.min_topic_pct - COALESCE(m.accuracy_pct, 0.0)) AS topic_deficit_pct "
                        + "FROM companies c INNER JOIN company_roles r ON r.company_id = c.id "
                        + "LEFT JOIN role_topic_cutoffs rtc ON rtc.role_id = r.id "
                        + "LEFT JOIN attempt_topic_metrics m ON m.attempt_id = ? AND m.topic_domain = rtc.topic_domain "
                        + "ORDER BY c.name ASC, r.min_pri DESC, r.role_title ASC, rtc.topic_domain ASC";

                Map<UUID, CompanyRoleAccumulator> grouped = new LinkedHashMap<>();
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setDouble(1, candidatePri);
                    ps.setDouble(2, candidate.cgpa());
                    setNullableUuid(ps, 3, resolvedAttemptId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            UUID roleId = readUuid(rs, "role_id");
                            CompanyRoleAccumulator acc = grouped.get(roleId);
                            if (acc == null) {
                                Company company = new Company(
                                        readUuid(rs, "company_id"), rs.getString("company_name"),
                                        rs.getString("tier"), rs.getString("industry"),
                                        rs.getString("hiring_cycle"), rs.getString("overview"));
                                ProjectType pref = ProjectType.fromCode(rs.getString("preferred_project_type"));
                                acc = new CompanyRoleAccumulator(
                                        company, roleId, rs.getString("role_title"),
                                        rs.getDouble("min_pri"), rs.getDouble("min_cgpa"), pref,
                                        rs.getString("required_stack"), rs.getString("ctc_band"),
                                        rs.getString("recommended_courses"), rs.getDouble("pri_gap"),
                                        rs.getDouble("cgpa_gap"), userProjectTypes.contains(pref));
                                grouped.put(roleId, acc);
                            }
                            UUID cutoffId = readUuid(rs, "cutoff_id");
                            if (cutoffId != null) {
                                TopicDomain topic = TopicDomain.fromCode(rs.getString("topic_domain"));
                                double minPct = rs.getDouble("min_topic_pct");
                                acc.cutoffs.add(new RoleTopicCutoff(cutoffId, roleId, topic, minPct));
                                acc.gaps.add(new TopicCutoffGap(topic, minPct,
                                        rs.getDouble("candidate_topic_pct"), rs.getDouble("topic_deficit_pct")));
                            }
                        }
                    }
                }
                List<CompanyRoleMatch> matches = new ArrayList<>(grouped.size());
                for (CompanyRoleAccumulator acc : grouped.values()) {
                    matches.add(acc.toMatch(candidatePri, candidate.cgpa()));
                }
                return immutableList(matches);
            }
        });
    }

    @Override
    public List<LeaderboardEntry> findBatchLeaderboard(String batchCode) {
        boolean filtered = batchCode != null && !batchCode.isBlank();
        String sql = "SELECT " + LEADERBOARD_COLUMNS + " FROM v_batch_leaderboard"
                + (filtered
                        ? " WHERE batch_code = ? ORDER BY batch_rank ASC, composite_pri DESC, roll_number ASC"
                        : " ORDER BY batch_code ASC, batch_rank ASC, composite_pri DESC, roll_number ASC");
        return queryList(sql, filtered ? textBinder(batchCode.trim()) : NO_BINDER, LEADERBOARD_MAPPER);
    }

    @Override
    public List<CohortTopicWeakness> findCohortTopicWeakness(String batchCode) {
        boolean filtered = batchCode != null && !batchCode.isBlank();
        String sql = "SELECT " + COHORT_COLUMNS + " FROM v_cohort_topic_weakness"
                + (filtered
                        ? " WHERE batch_code = ? ORDER BY avg_accuracy_pct ASC, topic_domain ASC"
                        : " ORDER BY batch_code ASC, avg_accuracy_pct ASC, topic_domain ASC");
        return queryList(sql, filtered ? textBinder(batchCode.trim()) : NO_BINDER, COHORT_MAPPER);
    }

    // -------------------------------------------------------------------------
    // Shared JDBC Helpers & Mappers
    // -------------------------------------------------------------------------

    private <T> T withConnection(SqlFunction<Connection, T> action) {
        Connection conn = pool.borrow();
        try {
            return action.apply(conn);
        } catch (SQLException ex) {
            throw translateSqlException("Database query failed", ex);
        } finally {
            pool.release(conn);
        }
    }

    private <T> T inTransaction(SqlFunction<Connection, T> action) {
        Connection conn = pool.borrow();
        boolean previousAutoCommit = true;
        try {
            previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            T result = action.apply(conn);
            conn.commit();
            return result;
        } catch (SQLException ex) {
            rollbackQuietly(conn);
            throw translateSqlException("Database transaction failed", ex);
        } catch (RuntimeException ex) {
            rollbackQuietly(conn);
            throw ex;
        } finally {
            try {
                conn.setAutoCommit(previousAutoCommit);
            } catch (SQLException ignored) {
                // Pool release handles cleanup if connection became unusable
            }
            pool.release(conn);
        }
    }

    private <T> T queryOne(final String sql, final SqlBinder binder, final RowMapper<T> mapper) {
        return withConnection(new SqlFunction<Connection, T>() {
            @Override
            public T apply(Connection conn) throws SQLException {
                return queryOne(conn, sql, binder, mapper);
            }
        });
    }

    private static <T> T queryOne(Connection conn, String sql, SqlBinder binder, RowMapper<T> mapper) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper.map(rs) : null;
            }
        }
    }

    private <T> List<T> queryList(final String sql, final SqlBinder binder, final RowMapper<T> mapper) {
        return withConnection(new SqlFunction<Connection, List<T>>() {
            @Override
            public List<T> apply(Connection conn) throws SQLException {
                return queryList(conn, sql, binder, mapper);
            }
        });
    }

    private static <T> List<T> queryList(Connection conn, String sql, SqlBinder binder, RowMapper<T> mapper) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapper.map(rs));
                }
                return immutableList(results);
            }
        }
    }

    private void executeUpdateInTx(final String sql, final SqlBinder binder, final String notFoundMessage) {
        inTransaction(new SqlFunction<Connection, Void>() {
            @Override
            public Void apply(Connection conn) throws SQLException {
                execUpdate(conn, sql, binder, notFoundMessage);
                return null;
            }
        });
    }

    private static int execUpdate(Connection conn, String sql, SqlBinder binder, String notFoundMessage) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            int affected = ps.executeUpdate();
            if (notFoundMessage != null && affected == 0) {
                throw new DatabaseConnectionException(notFoundMessage);
            }
            return affected;
        }
    }

    private boolean deleteById(final String sql, final UUID id, String label) {
        Objects.requireNonNull(id, label + " must not be null");
        return inTransaction(new SqlFunction<Connection, Boolean>() {
            @Override
            public Boolean apply(Connection conn) throws SQLException {
                return execUpdate(conn, sql, idBinder(id), null) > 0;
            }
        });
    }

    private static SqlBinder idBinder(final UUID id) {
        return new SqlBinder() {
            @Override
            public void bind(PreparedStatement ps) throws SQLException {
                ps.setObject(1, id);
            }
        };
    }

    private static SqlBinder textBinder(final String text) {
        return new SqlBinder() {
            @Override
            public void bind(PreparedStatement ps) throws SQLException {
                ps.setString(1, text);
            }
        };
    }

    private static SqlBinder flagAndIdBinder(final boolean flag, final UUID id) {
        return new SqlBinder() {
            @Override
            public void bind(PreparedStatement ps) throws SQLException {
                ps.setBoolean(1, flag);
                ps.setObject(2, id);
            }
        };
    }

    private static RowMapper<AssessmentQuestion> groupedQuestionMapper(final Map<UUID, List<QuestionOption>> optionsByQuestion) {
        return new RowMapper<AssessmentQuestion>() {
            @Override
            public AssessmentQuestion map(ResultSet rs) throws SQLException {
                return mapQuestion(rs, getListOrEmpty(optionsByQuestion, readUuid(rs, "id")));
            }
        };
    }

    private List<QuestionOption> fetchOptionsByQuestionId(Connection conn, UUID questionId) throws SQLException {
        return queryList(conn,
                "SELECT " + OPTION_COLUMNS + " FROM question_options WHERE question_id = ? ORDER BY display_order ASC",
                idBinder(questionId), OPTION_MAPPER);
    }

    private Map<UUID, List<QuestionOption>> fetchAllOptionsGrouped(Connection conn) throws SQLException {
        Map<UUID, List<QuestionOption>> grouped = new LinkedHashMap<>();
        String sql = "SELECT " + OPTION_COLUMNS + " FROM question_options ORDER BY question_id ASC, display_order ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                QuestionOption opt = OPTION_MAPPER.map(rs);
                addGrouped(grouped, opt.questionId(), opt);
            }
        }
        return grouped;
    }

    private List<UUID> fetchBlueprintQuestionIds(Connection conn, UUID blueprintId) throws SQLException {
        return queryList(conn,
                "SELECT question_id FROM blueprint_questions WHERE blueprint_id = ? ORDER BY display_order ASC",
                idBinder(blueprintId), new RowMapper<UUID>() {
                    @Override
                    public UUID map(ResultSet rs) throws SQLException {
                        return readUuid(rs, "question_id");
                    }
                });
    }

    private Map<UUID, List<UUID>> fetchAllBlueprintQuestionIds(Connection conn) throws SQLException {
        Map<UUID, List<UUID>> grouped = new LinkedHashMap<>();
        String sql = "SELECT blueprint_id, question_id FROM blueprint_questions ORDER BY blueprint_id ASC, display_order ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                addGrouped(grouped, readUuid(rs, "blueprint_id"), readUuid(rs, "question_id"));
            }
        }
        return grouped;
    }

    private List<RoleTopicCutoff> fetchCutoffsByRole(Connection conn, UUID roleId) throws SQLException {
        return queryList(conn,
                "SELECT id, role_id, topic_domain, min_topic_pct FROM role_topic_cutoffs WHERE role_id = ? ORDER BY topic_domain ASC",
                idBinder(roleId), CUTOFF_MAPPER);
    }

    private Map<UUID, List<RoleTopicCutoff>> fetchAllCutoffsGrouped(Connection conn) throws SQLException {
        Map<UUID, List<RoleTopicCutoff>> grouped = new LinkedHashMap<>();
        String sql = "SELECT id, role_id, topic_domain, min_topic_pct FROM role_topic_cutoffs ORDER BY role_id ASC, topic_domain ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                RoleTopicCutoff cutoff = CUTOFF_MAPPER.map(rs);
                addGrouped(grouped, cutoff.roleId(), cutoff);
            }
        }
        return grouped;
    }

    private Set<ProjectType> fetchProjectTypesForUser(Connection conn, UUID userId) throws SQLException {
        Set<ProjectType> types = new HashSet<>();
        String sql = "SELECT DISTINCT project_type FROM portfolio_projects WHERE user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    types.add(ProjectType.fromCode(rs.getString("project_type")));
                }
            }
        }
        return types;
    }

    private static AssessmentQuestion mapQuestion(ResultSet rs, List<QuestionOption> options) throws SQLException {
        try {
            return AssessmentQuestion.create(
                    readUuid(rs, "id"), QuestionType.fromCode(rs.getString("question_type")),
                    TopicDomain.fromCode(rs.getString("topic_domain")), rs.getString("tech_stack"),
                    DifficultyTier.fromCode(rs.getString("difficulty_tier")),
                    rs.getDouble("base_weight"), rs.getDouble("negative_penalty"),
                    rs.getString("prompt"), rs.getString("accepted_answer"), rs.getString("explanation"),
                    rs.getBoolean("active"), readInstant(rs, "created_at"), options);
        } catch (InvalidRubricWeightException ex) {
            throw new DatabaseConnectionException("Corrupt question rubric weight in database", ex);
        }
    }

    private static AssessmentBlueprint mapBlueprint(ResultSet rs, List<UUID> questionIds) throws SQLException {
        return new AssessmentBlueprint(
                readUuid(rs, "id"), rs.getString("title"), rs.getString("description"),
                rs.getInt("duration_seconds"), rs.getDouble("test_weight_pct"),
                rs.getDouble("portfolio_weight_pct"), rs.getDouble("passing_pri"),
                rs.getBoolean("published"), readInstant(rs, "created_at"), questionIds);
    }

    private static CompanyRole mapCompanyRole(ResultSet rs, List<RoleTopicCutoff> cutoffs) throws SQLException {
        return new CompanyRole(
                readUuid(rs, "id"), readUuid(rs, "company_id"), rs.getString("role_title"),
                rs.getDouble("min_pri"), rs.getDouble("min_cgpa"),
                ProjectType.fromCode(rs.getString("preferred_project_type")),
                rs.getString("required_stack"), rs.getString("ctc_band"),
                rs.getString("recommended_courses"), cutoffs);
    }

    private static RuntimeException translateSqlException(String context, SQLException ex) {
        String state = ex.getSQLState();
        if (state != null && state.equals("23505")) {
            return new DuplicateAttemptException(context + ": duplicate unique record (" + ex.getMessage() + ")", ex);
        }
        return new DatabaseConnectionException(context + ": " + ex.getMessage(), ex);
    }

    private static void rollbackQuietly(Connection conn) {
        try {
            if (conn != null && !conn.isClosed()) {
                conn.rollback();
            }
        } catch (SQLException ignored) {
            // Preserve root cause exception
        }
    }

    private static UUID readUuid(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);
        if (value == null) {
            return null;
        }
        return value instanceof UUID ? (UUID) value : UUID.fromString(value.toString());
    }

    private static Instant readInstant(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return ts != null ? ts.toInstant() : Instant.now();
    }

    private static Instant readNullableInstant(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return ts != null ? ts.toInstant() : null;
    }

    private static void setNullableUuid(PreparedStatement ps, int index, UUID value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.OTHER);
        } else {
            ps.setObject(index, value);
        }
    }

    private static void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }

    private static void setNullableTimestamp(PreparedStatement ps, int index, Instant value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(index, Timestamp.from(value));
        }
    }

    private static <T> List<T> immutableList(List<T> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<>(source));
    }

    private static <K, V> List<V> getListOrEmpty(Map<K, List<V>> map, K key) {
        List<V> found = map.get(key);
        return found != null ? found : Collections.emptyList();
    }

    private static <K, V> void addGrouped(Map<K, List<V>> map, K key, V value) {
        List<V> bucket = map.get(key);
        if (bucket == null) {
            bucket = new ArrayList<>();
            map.put(key, bucket);
        }
        bucket.add(value);
    }

    private static final class CompanyRoleAccumulator {
        final Company company;
        final UUID roleId;
        final String roleTitle;
        final double minPri;
        final double minCgpa;
        final ProjectType preferredProjectType;
        final String requiredStack;
        final String ctcBand;
        final String recommendedCourses;
        final double priGap;
        final double cgpaGap;
        final boolean preferredProjectMatched;
        final List<RoleTopicCutoff> cutoffs = new ArrayList<>();
        final List<TopicCutoffGap> gaps = new ArrayList<>();

        CompanyRoleAccumulator(
                Company company, UUID roleId, String roleTitle, double minPri, double minCgpa,
                ProjectType preferredProjectType, String requiredStack, String ctcBand,
                String recommendedCourses, double priGap, double cgpaGap, boolean preferredProjectMatched
        ) {
            this.company = company;
            this.roleId = roleId;
            this.roleTitle = roleTitle;
            this.minPri = minPri;
            this.minCgpa = minCgpa;
            this.preferredProjectType = preferredProjectType;
            this.requiredStack = requiredStack;
            this.ctcBand = ctcBand;
            this.recommendedCourses = recommendedCourses;
            this.priGap = priGap;
            this.cgpaGap = cgpaGap;
            this.preferredProjectMatched = preferredProjectMatched;
        }

        CompanyRoleMatch toMatch(double candidatePri, double candidateCgpa) {
            double maxTopicDeficit = 0.0;
            for (TopicCutoffGap gap : gaps) {
                if (gap.deficitPct() > maxTopicDeficit) {
                    maxTopicDeficit = gap.deficitPct();
                }
            }
            boolean eligible = priGap <= 0.0001 && cgpaGap <= 0.0001 && maxTopicDeficit <= 0.0001;
            CompanyRole role = new CompanyRole(
                    roleId, company.id(), roleTitle, minPri, minCgpa,
                    preferredProjectType, requiredStack, ctcBand, recommendedCourses, cutoffs);
            return new CompanyRoleMatch(
                    company, role, candidatePri, candidateCgpa,
                    priGap, cgpaGap, maxTopicDeficit, gaps, preferredProjectMatched, eligible);
        }
    }
}
