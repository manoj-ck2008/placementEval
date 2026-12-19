package com.agrelius.placementeval.persistence;

import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.Attempt;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.domain.Company;
import com.agrelius.placementeval.domain.CompanyRole;
import com.agrelius.placementeval.domain.DatabaseConnectionException;
import com.agrelius.placementeval.domain.DifficultyTier;
import com.agrelius.placementeval.domain.DuplicateAttemptException;
import com.agrelius.placementeval.domain.InvalidRubricWeightException;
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

/**
 * Parameterized JDBC implementation of PlacementRepository supporting PostgreSQL and H2 MODE=PostgreSQL.
 */
public final class JdbcPlacementRepository implements PlacementRepository {

    interface AttemptTransactionHook {
        void afterResponsesInserted(Connection connection, Attempt attempt) throws SQLException;
    }

    private interface SqlFunction<I, O> {
        O apply(I input) throws SQLException;
    }

    private static final String USER_COLUMNS =
            "id, email, roll_number, full_name, role, batch_code, department, cgpa, password_hash, password_salt, created_at";

    private static final String QUESTION_COLUMNS =
            "id, question_type, topic_domain, tech_stack, difficulty_tier, base_weight, negative_penalty, "
                    + "prompt, accepted_answer, explanation, active, created_at";

    private static final String OPTION_COLUMNS =
            "id, question_id, option_label, option_text, option_weight, trait_axis, is_optimal, display_order";

    private static final String PORTFOLIO_COLUMNS =
            "id, user_id, title, project_type, tech_stack, summary, repo_url, live_demo_url, "
                    + "proof_evidence, complexity_score, verified_by_admin, computed_score, created_at";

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
    public UserProfile findUserById(final UUID userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        return querySingleUser("SELECT " + USER_COLUMNS + " FROM users WHERE id = ?", new SqlBinder() {
            @Override
            public void bind(PreparedStatement ps) throws SQLException {
                ps.setObject(1, userId);
            }
        });
    }

    @Override
    public UserProfile findUserByEmail(final String email) {
        Objects.requireNonNull(email, "email must not be null");
        return querySingleUser(
                "SELECT " + USER_COLUMNS + " FROM users WHERE LOWER(email) = LOWER(?)",
                new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        ps.setString(1, email.trim());
                    }
                }
        );
    }

    @Override
    public UserProfile findUserByRollNumber(final String rollNumber) {
        Objects.requireNonNull(rollNumber, "rollNumber must not be null");
        return querySingleUser(
                "SELECT " + USER_COLUMNS + " FROM users WHERE LOWER(roll_number) = LOWER(?)",
                new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        ps.setString(1, rollNumber.trim());
                    }
                }
        );
    }

    @Override
    public UserProfile findUserByEmailOrRollNumber(String identifier) {
        Objects.requireNonNull(identifier, "identifier must not be null");
        final String trimmed = identifier.trim();
        return querySingleUser(
                "SELECT " + USER_COLUMNS + " FROM users WHERE LOWER(email) = LOWER(?) OR LOWER(roll_number) = LOWER(?)",
                new SqlBinder() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        ps.setString(1, trimmed);
                        ps.setString(2, trimmed);
                    }
                }
        );
    }

    @Override
    public List<UserProfile> findAllUsers() {
        return withConnection(new SqlFunction<Connection, List<UserProfile>>() {
            @Override
            public List<UserProfile> apply(Connection conn) throws SQLException {
                String sql = "SELECT " + USER_COLUMNS + " FROM users ORDER BY batch_code ASC, roll_number ASC";
                try (PreparedStatement ps = conn.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {
                    List<UserProfile> users = new ArrayList<>();
                    while (rs.next()) {
                        users.add(mapUser(rs));
                    }
                    return immutableList(users);
                }
            }
        });
    }

    @Override
    public List<UserProfile> findUsersByRole(final UserRole role) {
        Objects.requireNonNull(role, "role must not be null");
        return withConnection(new SqlFunction<Connection, List<UserProfile>>() {
            @Override
            public List<UserProfile> apply(Connection conn) throws SQLException {
                String sql = "SELECT " + USER_COLUMNS + " FROM users WHERE role = ? ORDER BY batch_code ASC, roll_number ASC";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, role.code());
                    try (ResultSet rs = ps.executeQuery()) {
                        List<UserProfile> users = new ArrayList<>();
                        while (rs.next()) {
                            users.add(mapUser(rs));
                        }
                        return immutableList(users);
                    }
                }
            }
        });
    }

    @Override
    public UserProfile createUser(final UserProfile user) {
        Objects.requireNonNull(user, "user must not be null");
        return inTransaction(new SqlFunction<Connection, UserProfile>() {
            @Override
            public UserProfile apply(Connection conn) throws SQLException {
                String sql =
                        "INSERT INTO users (\n" +
                        "    id, email, roll_number, full_name, role, batch_code,\n" +
                        "    department, cgpa, password_hash, password_salt, created_at\n" +
                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, user.id());
                    ps.setString(2, user.email());
                    ps.setString(3, user.rollNumber());
                    ps.setString(4, user.fullName());
                    ps.setString(5, user.role().code());
                    ps.setString(6, user.batchCode());
                    ps.setString(7, user.department());
                    ps.setDouble(8, user.cgpa());
                    ps.setString(9, user.passwordHash());
                    ps.setString(10, user.passwordSalt());
                    ps.setTimestamp(11, Timestamp.from(user.createdAt()));
                    ps.executeUpdate();
                    return user;
                }
            }
        });
    }

    @Override
    public UserProfile updateUser(final UserProfile user) {
        Objects.requireNonNull(user, "user must not be null");
        return inTransaction(new SqlFunction<Connection, UserProfile>() {
            @Override
            public UserProfile apply(Connection conn) throws SQLException {
                String sql =
                        "UPDATE users\n" +
                        "SET email = ?, roll_number = ?, full_name = ?, role = ?,\n" +
                        "    batch_code = ?, department = ?, cgpa = ?, password_hash = ?, password_salt = ?\n" +
                        "WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, user.email());
                    ps.setString(2, user.rollNumber());
                    ps.setString(3, user.fullName());
                    ps.setString(4, user.role().code());
                    ps.setString(5, user.batchCode());
                    ps.setString(6, user.department());
                    ps.setDouble(7, user.cgpa());
                    ps.setString(8, user.passwordHash());
                    ps.setString(9, user.passwordSalt());
                    ps.setObject(10, user.id());
                    int updated = ps.executeUpdate();
                    if (updated == 0) {
                        throw new DatabaseConnectionException("User not found for update: " + user.id());
                    }
                    return user;
                }
            }
        });
    }

    private UserProfile querySingleUser(final String sql, final SqlBinder binder) {
        return withConnection(new SqlFunction<Connection, UserProfile>() {
            @Override
            public UserProfile apply(Connection conn) throws SQLException {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    binder.bind(ps);
                    try (ResultSet rs = ps.executeQuery()) {
                        return rs.next() ? mapUser(rs) : null;
                    }
                }
            }
        });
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
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, questionId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            return null;
                        }
                        List<QuestionOption> options = fetchOptionsByQuestionId(conn, questionId);
                        return mapQuestion(rs, options);
                    }
                }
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
                List<Object> params = new ArrayList<>();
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

                Map<UUID, List<QuestionOption>> optionsByQuestion = fetchAllOptionsGrouped(conn);
                try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                    for (int i = 0; i < params.size(); i++) {
                        Object param = params.get(i);
                        if (param instanceof Boolean) {
                            ps.setBoolean(i + 1, (Boolean) param);
                        } else {
                            ps.setString(i + 1, param.toString());
                        }
                    }
                    try (ResultSet rs = ps.executeQuery()) {
                        List<AssessmentQuestion> result = new ArrayList<>();
                        while (rs.next()) {
                            UUID qId = readUuid(rs, "id");
                            result.add(mapQuestion(rs, getListOrEmpty(optionsByQuestion, qId)));
                        }
                        return immutableList(result);
                    }
                }
            }
        });
    }

    @Override
    public AssessmentQuestion createQuestion(final AssessmentQuestion question) {
        Objects.requireNonNull(question, "question must not be null");
        return inTransaction(new SqlFunction<Connection, AssessmentQuestion>() {
            @Override
            public AssessmentQuestion apply(Connection conn) throws SQLException {
                String insertQuestion =
                        "INSERT INTO questions (\n" +
                        "    id, question_type, topic_domain, tech_stack, difficulty_tier,\n" +
                        "    base_weight, negative_penalty, prompt, accepted_answer, explanation, active, created_at\n" +
                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(insertQuestion)) {
                    ps.setObject(1, question.id());
                    ps.setString(2, question.questionType().code());
                    ps.setString(3, question.topicDomain().code());
                    ps.setString(4, question.techStack());
                    ps.setString(5, question.difficultyTier().code());
                    ps.setDouble(6, question.baseWeight());
                    ps.setDouble(7, question.negativePenalty());
                    ps.setString(8, question.prompt());
                    setNullableString(ps, 9, question.acceptedAnswer());
                    ps.setString(10, question.explanation());
                    ps.setBoolean(11, question.active());
                    ps.setTimestamp(12, Timestamp.from(question.createdAt()));
                    ps.executeUpdate();
                }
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
                String updateSql =
                        "UPDATE questions\n" +
                        "SET question_type = ?, topic_domain = ?, tech_stack = ?, difficulty_tier = ?,\n" +
                        "    base_weight = ?, negative_penalty = ?, prompt = ?, accepted_answer = ?,\n" +
                        "    explanation = ?, active = ?\n" +
                        "WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, question.questionType().code());
                    ps.setString(2, question.topicDomain().code());
                    ps.setString(3, question.techStack());
                    ps.setString(4, question.difficultyTier().code());
                    ps.setDouble(5, question.baseWeight());
                    ps.setDouble(6, question.negativePenalty());
                    ps.setString(7, question.prompt());
                    setNullableString(ps, 8, question.acceptedAnswer());
                    ps.setString(9, question.explanation());
                    ps.setBoolean(10, question.active());
                    ps.setObject(11, question.id());
                    if (ps.executeUpdate() == 0) {
                        throw new DatabaseConnectionException("Question not found for update: " + question.id());
                    }
                }
                try (PreparedStatement del = conn.prepareStatement("DELETE FROM question_options WHERE question_id = ?")) {
                    del.setObject(1, question.id());
                    del.executeUpdate();
                }
                insertQuestionOptions(conn, question.id(), question.options());
                return question;
            }
        });
    }

    @Override
    public void setQuestionActive(final UUID questionId, final boolean active) {
        Objects.requireNonNull(questionId, "questionId must not be null");
        inTransaction(new SqlFunction<Connection, Void>() {
            @Override
            public Void apply(Connection conn) throws SQLException {
                try (PreparedStatement ps = conn.prepareStatement("UPDATE questions SET active = ? WHERE id = ?")) {
                    ps.setBoolean(1, active);
                    ps.setObject(2, questionId);
                    if (ps.executeUpdate() == 0) {
                        throw new DatabaseConnectionException("Question not found: " + questionId);
                    }
                    return null;
                }
            }
        });
    }

    @Override
    public boolean deleteQuestion(final UUID questionId) {
        Objects.requireNonNull(questionId, "questionId must not be null");
        return inTransaction(new SqlFunction<Connection, Boolean>() {
            @Override
            public Boolean apply(Connection conn) throws SQLException {
                return executeDeleteById(conn, "DELETE FROM questions WHERE id = ?", questionId);
            }
        });
    }

    private void insertQuestionOptions(Connection conn, UUID questionId, List<QuestionOption> options) throws SQLException {
        if (options.isEmpty()) {
            return;
        }
        String sql =
                "INSERT INTO question_options (\n" +
                "    id, question_id, option_label, option_text, option_weight, trait_axis, is_optimal, display_order\n" +
                ") VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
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
                String sql =
                        "SELECT id, title, description, duration_seconds, test_weight_pct, portfolio_weight_pct,\n" +
                        "       passing_pri, published, created_at\n" +
                        "FROM assessment_blueprints\n" +
                        "WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, blueprintId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            return null;
                        }
                        List<UUID> qIds = fetchBlueprintQuestionIds(conn, blueprintId);
                        return mapBlueprint(rs, qIds);
                    }
                }
            }
        });
    }

    @Override
    public List<AssessmentBlueprint> findAllBlueprints(final boolean publishedOnly) {
        return withConnection(new SqlFunction<Connection, List<AssessmentBlueprint>>() {
            @Override
            public List<AssessmentBlueprint> apply(Connection conn) throws SQLException {
                String sql = publishedOnly
                        ?
                                "SELECT id, title, description, duration_seconds, test_weight_pct, portfolio_weight_pct,\n" +
                                "       passing_pri, published, created_at\n" +
                                "FROM assessment_blueprints\n" +
                                "WHERE published = TRUE\n" +
                                "ORDER BY created_at ASC, title ASC"
                        :
                                "SELECT id, title, description, duration_seconds, test_weight_pct, portfolio_weight_pct,\n" +
                                "       passing_pri, published, created_at\n" +
                                "FROM assessment_blueprints\n" +
                                "ORDER BY created_at ASC, title ASC";
                Map<UUID, List<UUID>> groupedQuestionIds = fetchAllBlueprintQuestionIds(conn);
                try (PreparedStatement ps = conn.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {
                    List<AssessmentBlueprint> list = new ArrayList<>();
                    while (rs.next()) {
                        UUID bpId = readUuid(rs, "id");
                        list.add(mapBlueprint(rs, getListOrEmpty(groupedQuestionIds, bpId)));
                    }
                    return immutableList(list);
                }
            }
        });
    }

    @Override
    public List<AssessmentQuestion> findQuestionsForBlueprint(final UUID blueprintId) {
        Objects.requireNonNull(blueprintId, "blueprintId must not be null");
        return withConnection(new SqlFunction<Connection, List<AssessmentQuestion>>() {
            @Override
            public List<AssessmentQuestion> apply(Connection conn) throws SQLException {
                String sql =
                        "SELECT q.id, q.question_type, q.topic_domain, q.tech_stack, q.difficulty_tier,\n" +
                        "       q.base_weight, q.negative_penalty, q.prompt, q.accepted_answer,\n" +
                        "       q.explanation, q.active, q.created_at\n" +
                        "FROM blueprint_questions bq\n" +
                        "INNER JOIN questions q ON q.id = bq.question_id\n" +
                        "WHERE bq.blueprint_id = ?\n" +
                        "ORDER BY bq.display_order ASC";
                Map<UUID, List<QuestionOption>> optionsByQuestion = fetchAllOptionsGrouped(conn);
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, blueprintId);
                    try (ResultSet rs = ps.executeQuery()) {
                        List<AssessmentQuestion> ordered = new ArrayList<>();
                        while (rs.next()) {
                            UUID qId = readUuid(rs, "id");
                            ordered.add(mapQuestion(rs, getListOrEmpty(optionsByQuestion, qId)));
                        }
                        return immutableList(ordered);
                    }
                }
            }
        });
    }

    @Override
    public AssessmentBlueprint createBlueprint(final AssessmentBlueprint blueprint) {
        Objects.requireNonNull(blueprint, "blueprint must not be null");
        return inTransaction(new SqlFunction<Connection, AssessmentBlueprint>() {
            @Override
            public AssessmentBlueprint apply(Connection conn) throws SQLException {
                String sql =
                        "INSERT INTO assessment_blueprints (\n" +
                        "    id, title, description, duration_seconds, test_weight_pct,\n" +
                        "    portfolio_weight_pct, passing_pri, published, created_at\n" +
                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, blueprint.id());
                    ps.setString(2, blueprint.title());
                    ps.setString(3, blueprint.description());
                    ps.setInt(4, blueprint.durationSeconds());
                    ps.setDouble(5, blueprint.testWeightPct());
                    ps.setDouble(6, blueprint.portfolioWeightPct());
                    ps.setDouble(7, blueprint.passingPri());
                    ps.setBoolean(8, blueprint.published());
                    ps.setTimestamp(9, Timestamp.from(blueprint.createdAt()));
                    ps.executeUpdate();
                }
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
                String sql =
                        "UPDATE assessment_blueprints\n" +
                        "SET title = ?, description = ?, duration_seconds = ?, test_weight_pct = ?,\n" +
                        "    portfolio_weight_pct = ?, passing_pri = ?, published = ?\n" +
                        "WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, blueprint.title());
                    ps.setString(2, blueprint.description());
                    ps.setInt(3, blueprint.durationSeconds());
                    ps.setDouble(4, blueprint.testWeightPct());
                    ps.setDouble(5, blueprint.portfolioWeightPct());
                    ps.setDouble(6, blueprint.passingPri());
                    ps.setBoolean(7, blueprint.published());
                    ps.setObject(8, blueprint.id());
                    if (ps.executeUpdate() == 0) {
                        throw new DatabaseConnectionException("Blueprint not found for update: " + blueprint.id());
                    }
                }
                try (PreparedStatement del = conn.prepareStatement("DELETE FROM blueprint_questions WHERE blueprint_id = ?")) {
                    del.setObject(1, blueprint.id());
                    del.executeUpdate();
                }
                insertBlueprintQuestions(conn, blueprint.id(), blueprint.questionIds());
                return blueprint;
            }
        });
    }

    @Override
    public boolean deleteBlueprint(final UUID blueprintId) {
        Objects.requireNonNull(blueprintId, "blueprintId must not be null");
        return inTransaction(new SqlFunction<Connection, Boolean>() {
            @Override
            public Boolean apply(Connection conn) throws SQLException {
                return executeDeleteById(conn, "DELETE FROM assessment_blueprints WHERE id = ?", blueprintId);
            }
        });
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
                String insertAttempt =
                        "INSERT INTO attempts (\n" +
                        "    id, user_id, blueprint_id, started_at, submitted_at, elapsed_seconds,\n" +
                        "    auto_submitted, test_score_pct, portfolio_score_pct, composite_pri, readiness_band\n" +
                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(insertAttempt)) {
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
                    ps.executeUpdate();
                }

                if (!responses.isEmpty()) {
                    String insertResponse =
                            "INSERT INTO attempt_responses (\n" +
                            "    id, attempt_id, question_id, selected_option_id, raw_text_answer,\n" +
                            "    earned_weight, max_weight, time_spent_seconds, flagged\n" +
                            ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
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
                    String insertMetric =
                            "INSERT INTO attempt_topic_metrics (\n" +
                            "    id, attempt_id, topic_domain, earned_points, max_points, accuracy_pct, mastery_status\n" +
                            ") VALUES (?, ?, ?, ?, ?, ?, ?)";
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
    public Attempt findAttemptById(final UUID attemptId) {
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        return withConnection(new SqlFunction<Connection, Attempt>() {
            @Override
            public Attempt apply(Connection conn) throws SQLException {
                String sql =
                        "SELECT id, user_id, blueprint_id, started_at, submitted_at, elapsed_seconds,\n" +
                        "       auto_submitted, test_score_pct, portfolio_score_pct, composite_pri, readiness_band\n" +
                        "FROM attempts\n" +
                        "WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, attemptId);
                    try (ResultSet rs = ps.executeQuery()) {
                        return rs.next() ? mapAttempt(rs) : null;
                    }
                }
            }
        });
    }

    @Override
    public List<Attempt> findAttemptsByUser(final UUID userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        return withConnection(new SqlFunction<Connection, List<Attempt>>() {
            @Override
            public List<Attempt> apply(Connection conn) throws SQLException {
                String sql =
                        "SELECT id, user_id, blueprint_id, started_at, submitted_at, elapsed_seconds,\n" +
                        "       auto_submitted, test_score_pct, portfolio_score_pct, composite_pri, readiness_band\n" +
                        "FROM attempts\n" +
                        "WHERE user_id = ?\n" +
                        "ORDER BY COALESCE(submitted_at, started_at) DESC, id DESC";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, userId);
                    try (ResultSet rs = ps.executeQuery()) {
                        List<Attempt> list = new ArrayList<>();
                        while (rs.next()) {
                            list.add(mapAttempt(rs));
                        }
                        return immutableList(list);
                    }
                }
            }
        });
    }

    @Override
    public Attempt findLatestAttemptByUser(final UUID userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        return withConnection(new SqlFunction<Connection, Attempt>() {
            @Override
            public Attempt apply(Connection conn) throws SQLException {
                String sql =
                        "SELECT id, user_id, blueprint_id, started_at, submitted_at, elapsed_seconds,\n" +
                        "       auto_submitted, test_score_pct, portfolio_score_pct, composite_pri, readiness_band\n" +
                        "FROM attempts\n" +
                        "WHERE user_id = ? AND submitted_at IS NOT NULL\n" +
                        "ORDER BY submitted_at DESC, id DESC\n" +
                        "LIMIT 1";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, userId);
                    try (ResultSet rs = ps.executeQuery()) {
                        return rs.next() ? mapAttempt(rs) : null;
                    }
                }
            }
        });
    }

    @Override
    public List<AttemptResponse> findResponsesByAttempt(final UUID attemptId) {
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        return withConnection(new SqlFunction<Connection, List<AttemptResponse>>() {
            @Override
            public List<AttemptResponse> apply(Connection conn) throws SQLException {
                String sql =
                        "SELECT id, attempt_id, question_id, selected_option_id, raw_text_answer,\n" +
                        "       earned_weight, max_weight, time_spent_seconds, flagged\n" +
                        "FROM attempt_responses\n" +
                        "WHERE attempt_id = ?\n" +
                        "ORDER BY id ASC";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, attemptId);
                    try (ResultSet rs = ps.executeQuery()) {
                        List<AttemptResponse> list = new ArrayList<>();
                        while (rs.next()) {
                            list.add(new AttemptResponse(
                                    readUuid(rs, "id"),
                                    readUuid(rs, "attempt_id"),
                                    readUuid(rs, "question_id"),
                                    readUuid(rs, "selected_option_id"),
                                    rs.getString("raw_text_answer"),
                                    rs.getDouble("earned_weight"),
                                    rs.getDouble("max_weight"),
                                    rs.getInt("time_spent_seconds"),
                                    rs.getBoolean("flagged")
                            ));
                        }
                        return immutableList(list);
                    }
                }
            }
        });
    }

    @Override
    public List<TopicMetric> findTopicMetricsByAttempt(final UUID attemptId) {
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        return withConnection(new SqlFunction<Connection, List<TopicMetric>>() {
            @Override
            public List<TopicMetric> apply(Connection conn) throws SQLException {
                String sql =
                        "SELECT id, attempt_id, topic_domain, earned_points, max_points, accuracy_pct, mastery_status\n" +
                        "FROM attempt_topic_metrics\n" +
                        "WHERE attempt_id = ?\n" +
                        "ORDER BY topic_domain ASC";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, attemptId);
                    try (ResultSet rs = ps.executeQuery()) {
                        List<TopicMetric> list = new ArrayList<>();
                        while (rs.next()) {
                            list.add(new TopicMetric(
                                    readUuid(rs, "id"),
                                    readUuid(rs, "attempt_id"),
                                    TopicDomain.fromCode(rs.getString("topic_domain")),
                                    rs.getDouble("earned_points"),
                                    rs.getDouble("max_points"),
                                    rs.getDouble("accuracy_pct"),
                                    MasteryStatus.fromCode(rs.getString("mastery_status"))
                            ));
                        }
                        return immutableList(list);
                    }
                }
            }
        });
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
        inTransaction(new SqlFunction<Connection, Void>() {
            @Override
            public Void apply(Connection conn) throws SQLException {
                String sql =
                        "UPDATE attempts\n" +
                        "SET portfolio_score_pct = ?, composite_pri = ?, readiness_band = ?\n" +
                        "WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setDouble(1, portfolioScorePct);
                    ps.setDouble(2, compositePri);
                    ps.setString(3, readinessBand.code());
                    ps.setObject(4, attemptId);
                    if (ps.executeUpdate() == 0) {
                        throw new DatabaseConnectionException("Attempt not found for PRI update: " + attemptId);
                    }
                    return null;
                }
            }
        });
    }

    // -------------------------------------------------------------------------
    // Portfolio Projects
    // -------------------------------------------------------------------------

    @Override
    public PortfolioArtifact findPortfolioProjectById(final UUID projectId) {
        Objects.requireNonNull(projectId, "projectId must not be null");
        return withConnection(new SqlFunction<Connection, PortfolioArtifact>() {
            @Override
            public PortfolioArtifact apply(Connection conn) throws SQLException {
                String sql = "SELECT " + PORTFOLIO_COLUMNS + " FROM portfolio_projects WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, projectId);
                    try (ResultSet rs = ps.executeQuery()) {
                        return rs.next() ? mapPortfolio(rs) : null;
                    }
                }
            }
        });
    }

    @Override
    public List<PortfolioArtifact> findPortfolioProjectsByUser(final UUID userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        return withConnection(new SqlFunction<Connection, List<PortfolioArtifact>>() {
            @Override
            public List<PortfolioArtifact> apply(Connection conn) throws SQLException {
                String sql = "SELECT " + PORTFOLIO_COLUMNS + " FROM portfolio_projects WHERE user_id = ? ORDER BY created_at DESC, id ASC";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, userId);
                    try (ResultSet rs = ps.executeQuery()) {
                        List<PortfolioArtifact> list = new ArrayList<>();
                        while (rs.next()) {
                            list.add(mapPortfolio(rs));
                        }
                        return immutableList(list);
                    }
                }
            }
        });
    }

    @Override
    public List<PortfolioArtifact> findAllPortfolioProjects() {
        return withConnection(new SqlFunction<Connection, List<PortfolioArtifact>>() {
            @Override
            public List<PortfolioArtifact> apply(Connection conn) throws SQLException {
                String sql = "SELECT " + PORTFOLIO_COLUMNS + " FROM portfolio_projects ORDER BY verified_by_admin ASC, created_at DESC";
                try (PreparedStatement ps = conn.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {
                    List<PortfolioArtifact> list = new ArrayList<>();
                    while (rs.next()) {
                        list.add(mapPortfolio(rs));
                    }
                    return immutableList(list);
                }
            }
        });
    }

    @Override
    public PortfolioArtifact createPortfolioProject(final PortfolioArtifact artifact) {
        Objects.requireNonNull(artifact, "artifact must not be null");
        return inTransaction(new SqlFunction<Connection, PortfolioArtifact>() {
            @Override
            public PortfolioArtifact apply(Connection conn) throws SQLException {
                String sql =
                        "INSERT INTO portfolio_projects (\n" +
                        "    id, user_id, title, project_type, tech_stack, summary, repo_url,\n" +
                        "    live_demo_url, proof_evidence, complexity_score, verified_by_admin, computed_score, created_at\n" +
                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, artifact.id());
                    ps.setObject(2, artifact.userId());
                    ps.setString(3, artifact.title());
                    ps.setString(4, artifact.projectType().code());
                    ps.setString(5, artifact.techStack());
                    ps.setString(6, artifact.summary());
                    ps.setString(7, artifact.repoUrl());
                    setNullableString(ps, 8, artifact.liveDemoUrl());
                    ps.setString(9, artifact.proofEvidence());
                    ps.setInt(10, artifact.complexityScore());
                    ps.setBoolean(11, artifact.verifiedByEvaluator());
                    ps.setDouble(12, artifact.computedScore());
                    ps.setTimestamp(13, Timestamp.from(artifact.createdAt()));
                    ps.executeUpdate();
                    return artifact;
                }
            }
        });
    }

    @Override
    public PortfolioArtifact updatePortfolioProject(final PortfolioArtifact artifact) {
        Objects.requireNonNull(artifact, "artifact must not be null");
        return inTransaction(new SqlFunction<Connection, PortfolioArtifact>() {
            @Override
            public PortfolioArtifact apply(Connection conn) throws SQLException {
                String sql =
                        "UPDATE portfolio_projects\n" +
                        "SET title = ?, project_type = ?, tech_stack = ?, summary = ?, repo_url = ?,\n" +
                        "    live_demo_url = ?, proof_evidence = ?, complexity_score = ?,\n" +
                        "    verified_by_admin = ?, computed_score = ?\n" +
                        "WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, artifact.title());
                    ps.setString(2, artifact.projectType().code());
                    ps.setString(3, artifact.techStack());
                    ps.setString(4, artifact.summary());
                    ps.setString(5, artifact.repoUrl());
                    setNullableString(ps, 6, artifact.liveDemoUrl());
                    ps.setString(7, artifact.proofEvidence());
                    ps.setInt(8, artifact.complexityScore());
                    ps.setBoolean(9, artifact.verifiedByEvaluator());
                    ps.setDouble(10, artifact.computedScore());
                    ps.setObject(11, artifact.id());
                    if (ps.executeUpdate() == 0) {
                        throw new DatabaseConnectionException("Portfolio project not found for update: " + artifact.id());
                    }
                    return artifact;
                }
            }
        });
    }

    @Override
    public void setPortfolioProjectVerified(final UUID projectId, final boolean verified) {
        Objects.requireNonNull(projectId, "projectId must not be null");
        inTransaction(new SqlFunction<Connection, Void>() {
            @Override
            public Void apply(Connection conn) throws SQLException {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE portfolio_projects SET verified_by_admin = ? WHERE id = ?")) {
                    ps.setBoolean(1, verified);
                    ps.setObject(2, projectId);
                    if (ps.executeUpdate() == 0) {
                        throw new DatabaseConnectionException("Portfolio project not found: " + projectId);
                    }
                    return null;
                }
            }
        });
    }

    @Override
    public boolean deletePortfolioProject(final UUID projectId) {
        Objects.requireNonNull(projectId, "projectId must not be null");
        return inTransaction(new SqlFunction<Connection, Boolean>() {
            @Override
            public Boolean apply(Connection conn) throws SQLException {
                return executeDeleteById(conn, "DELETE FROM portfolio_projects WHERE id = ?", projectId);
            }
        });
    }

    // -------------------------------------------------------------------------
    // Companies, Roles & Topic Cutoffs
    // -------------------------------------------------------------------------

    @Override
    public Company findCompanyById(final UUID companyId) {
        Objects.requireNonNull(companyId, "companyId must not be null");
        return withConnection(new SqlFunction<Connection, Company>() {
            @Override
            public Company apply(Connection conn) throws SQLException {
                String sql = "SELECT id, name, tier, industry, hiring_cycle, overview FROM companies WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, companyId);
                    try (ResultSet rs = ps.executeQuery()) {
                        return rs.next() ? mapCompany(rs) : null;
                    }
                }
            }
        });
    }

    @Override
    public List<Company> findAllCompanies() {
        return withConnection(new SqlFunction<Connection, List<Company>>() {
            @Override
            public List<Company> apply(Connection conn) throws SQLException {
                String sql = "SELECT id, name, tier, industry, hiring_cycle, overview FROM companies ORDER BY name ASC";
                try (PreparedStatement ps = conn.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {
                    List<Company> companies = new ArrayList<>();
                    while (rs.next()) {
                        companies.add(mapCompany(rs));
                    }
                    return immutableList(companies);
                }
            }
        });
    }

    @Override
    public Company createCompany(final Company company) {
        Objects.requireNonNull(company, "company must not be null");
        return inTransaction(new SqlFunction<Connection, Company>() {
            @Override
            public Company apply(Connection conn) throws SQLException {
                String sql = "INSERT INTO companies (id, name, tier, industry, hiring_cycle, overview) VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, company.id());
                    ps.setString(2, company.name());
                    ps.setString(3, company.tier());
                    ps.setString(4, company.industry());
                    ps.setString(5, company.hiringCycle());
                    ps.setString(6, company.overview());
                    ps.executeUpdate();
                    return company;
                }
            }
        });
    }

    @Override
    public Company updateCompany(final Company company) {
        Objects.requireNonNull(company, "company must not be null");
        return inTransaction(new SqlFunction<Connection, Company>() {
            @Override
            public Company apply(Connection conn) throws SQLException {
                String sql = "UPDATE companies SET name = ?, tier = ?, industry = ?, hiring_cycle = ?, overview = ? WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, company.name());
                    ps.setString(2, company.tier());
                    ps.setString(3, company.industry());
                    ps.setString(4, company.hiringCycle());
                    ps.setString(5, company.overview());
                    ps.setObject(6, company.id());
                    if (ps.executeUpdate() == 0) {
                        throw new DatabaseConnectionException("Company not found for update: " + company.id());
                    }
                    return company;
                }
            }
        });
    }

    @Override
    public boolean deleteCompany(final UUID companyId) {
        Objects.requireNonNull(companyId, "companyId must not be null");
        return inTransaction(new SqlFunction<Connection, Boolean>() {
            @Override
            public Boolean apply(Connection conn) throws SQLException {
                return executeDeleteById(conn, "DELETE FROM companies WHERE id = ?", companyId);
            }
        });
    }

    @Override
    public CompanyRole findCompanyRoleById(final UUID roleId) {
        Objects.requireNonNull(roleId, "roleId must not be null");
        return withConnection(new SqlFunction<Connection, CompanyRole>() {
            @Override
            public CompanyRole apply(Connection conn) throws SQLException {
                String sql =
                        "SELECT id, company_id, role_title, min_pri, min_cgpa, preferred_project_type,\n" +
                        "       required_stack, ctc_band, recommended_courses\n" +
                        "FROM company_roles\n" +
                        "WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, roleId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            return null;
                        }
                        List<RoleTopicCutoff> cutoffs = fetchCutoffsByRole(conn, roleId);
                        return mapCompanyRole(rs, cutoffs);
                    }
                }
            }
        });
    }

    @Override
    public List<CompanyRole> findRolesByCompany(final UUID companyId) {
        Objects.requireNonNull(companyId, "companyId must not be null");
        return withConnection(new SqlFunction<Connection, List<CompanyRole>>() {
            @Override
            public List<CompanyRole> apply(Connection conn) throws SQLException {
                Map<UUID, List<RoleTopicCutoff>> cutoffsByRole = fetchAllCutoffsGrouped(conn);
                String sql =
                        "SELECT id, company_id, role_title, min_pri, min_cgpa, preferred_project_type,\n" +
                        "       required_stack, ctc_band, recommended_courses\n" +
                        "FROM company_roles\n" +
                        "WHERE company_id = ?\n" +
                        "ORDER BY min_pri DESC, role_title ASC";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, companyId);
                    try (ResultSet rs = ps.executeQuery()) {
                        List<CompanyRole> roles = new ArrayList<>();
                        while (rs.next()) {
                            UUID roleId = readUuid(rs, "id");
                            roles.add(mapCompanyRole(rs, getListOrEmpty(cutoffsByRole, roleId)));
                        }
                        return immutableList(roles);
                    }
                }
            }
        });
    }

    @Override
    public List<CompanyRole> findAllCompanyRoles() {
        return withConnection(new SqlFunction<Connection, List<CompanyRole>>() {
            @Override
            public List<CompanyRole> apply(Connection conn) throws SQLException {
                Map<UUID, List<RoleTopicCutoff>> cutoffsByRole = fetchAllCutoffsGrouped(conn);
                String sql =
                        "SELECT id, company_id, role_title, min_pri, min_cgpa, preferred_project_type,\n" +
                        "       required_stack, ctc_band, recommended_courses\n" +
                        "FROM company_roles\n" +
                        "ORDER BY min_pri DESC, role_title ASC";
                try (PreparedStatement ps = conn.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {
                    List<CompanyRole> roles = new ArrayList<>();
                    while (rs.next()) {
                        UUID roleId = readUuid(rs, "id");
                        roles.add(mapCompanyRole(rs, getListOrEmpty(cutoffsByRole, roleId)));
                    }
                    return immutableList(roles);
                }
            }
        });
    }

    @Override
    public CompanyRole createCompanyRole(final CompanyRole role) {
        Objects.requireNonNull(role, "role must not be null");
        return inTransaction(new SqlFunction<Connection, CompanyRole>() {
            @Override
            public CompanyRole apply(Connection conn) throws SQLException {
                String sql =
                        "INSERT INTO company_roles (\n" +
                        "    id, company_id, role_title, min_pri, min_cgpa, preferred_project_type,\n" +
                        "    required_stack, ctc_band, recommended_courses\n" +
                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, role.id());
                    ps.setObject(2, role.companyId());
                    ps.setString(3, role.roleTitle());
                    ps.setDouble(4, role.minPri());
                    ps.setDouble(5, role.minCgpa());
                    ps.setString(6, role.preferredProjectType().code());
                    ps.setString(7, role.requiredStack());
                    ps.setString(8, role.ctcBand());
                    ps.setString(9, role.recommendedCourses());
                    ps.executeUpdate();
                }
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
                String sql =
                        "UPDATE company_roles\n" +
                        "SET company_id = ?, role_title = ?, min_pri = ?, min_cgpa = ?,\n" +
                        "    preferred_project_type = ?, required_stack = ?, ctc_band = ?, recommended_courses = ?\n" +
                        "WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setObject(1, role.companyId());
                    ps.setString(2, role.roleTitle());
                    ps.setDouble(3, role.minPri());
                    ps.setDouble(4, role.minCgpa());
                    ps.setString(5, role.preferredProjectType().code());
                    ps.setString(6, role.requiredStack());
                    ps.setString(7, role.ctcBand());
                    ps.setString(8, role.recommendedCourses());
                    ps.setObject(9, role.id());
                    if (ps.executeUpdate() == 0) {
                        throw new DatabaseConnectionException("CompanyRole not found for update: " + role.id());
                    }
                }
                try (PreparedStatement del = conn.prepareStatement("DELETE FROM role_topic_cutoffs WHERE role_id = ?")) {
                    del.setObject(1, role.id());
                    del.executeUpdate();
                }
                insertRoleTopicCutoffs(conn, role.id(), role.topicCutoffs());
                return role;
            }
        });
    }

    @Override
    public boolean deleteCompanyRole(final UUID roleId) {
        Objects.requireNonNull(roleId, "roleId must not be null");
        return inTransaction(new SqlFunction<Connection, Boolean>() {
            @Override
            public Boolean apply(Connection conn) throws SQLException {
                return executeDeleteById(conn, "DELETE FROM company_roles WHERE id = ?", roleId);
            }
        });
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

        Attempt targetAttempt = attemptId != null
                ? findAttemptById(attemptId)
                : findLatestAttemptByUser(userId);

        final double candidatePri = targetAttempt != null ? targetAttempt.compositePri() : 0.0;
        final UUID resolvedAttemptId = targetAttempt != null ? targetAttempt.id() : null;

        return withConnection(new SqlFunction<Connection, List<CompanyRoleMatch>>() {
            @Override
            public List<CompanyRoleMatch> apply(Connection conn) throws SQLException {
                Set<ProjectType> userProjectTypes = fetchProjectTypesForUser(conn, userId);

                String sql =
                        "SELECT\n" +
                        "    c.id AS company_id,\n" +
                        "    c.name AS company_name,\n" +
                        "    c.tier,\n" +
                        "    c.industry,\n" +
                        "    c.hiring_cycle,\n" +
                        "    c.overview,\n" +
                        "    r.id AS role_id,\n" +
                        "    r.role_title,\n" +
                        "    r.min_pri,\n" +
                        "    r.min_cgpa,\n" +
                        "    r.preferred_project_type,\n" +
                        "    r.required_stack,\n" +
                        "    r.ctc_band,\n" +
                        "    r.recommended_courses,\n" +
                        "    GREATEST(0.0, r.min_pri - ?) AS pri_gap,\n" +
                        "    GREATEST(0.0, r.min_cgpa - ?) AS cgpa_gap,\n" +
                        "    rtc.id AS cutoff_id,\n" +
                        "    rtc.topic_domain,\n" +
                        "    rtc.min_topic_pct,\n" +
                        "    COALESCE(m.accuracy_pct, 0.0) AS candidate_topic_pct,\n" +
                        "    GREATEST(0.0, rtc.min_topic_pct - COALESCE(m.accuracy_pct, 0.0)) AS topic_deficit_pct\n" +
                        "FROM companies c\n" +
                        "INNER JOIN company_roles r ON r.company_id = c.id\n" +
                        "LEFT JOIN role_topic_cutoffs rtc ON rtc.role_id = r.id\n" +
                        "LEFT JOIN attempt_topic_metrics m\n" +
                        "    ON m.attempt_id = ? AND m.topic_domain = rtc.topic_domain\n" +
                        "ORDER BY c.name ASC, r.min_pri DESC, r.role_title ASC, rtc.topic_domain ASC";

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
                                        readUuid(rs, "company_id"),
                                        rs.getString("company_name"),
                                        rs.getString("tier"),
                                        rs.getString("industry"),
                                        rs.getString("hiring_cycle"),
                                        rs.getString("overview")
                                );
                                ProjectType preferredType = ProjectType.fromCode(rs.getString("preferred_project_type"));
                                acc = new CompanyRoleAccumulator(
                                        company,
                                        roleId,
                                        rs.getString("role_title"),
                                        rs.getDouble("min_pri"),
                                        rs.getDouble("min_cgpa"),
                                        preferredType,
                                        rs.getString("required_stack"),
                                        rs.getString("ctc_band"),
                                        rs.getString("recommended_courses"),
                                        rs.getDouble("pri_gap"),
                                        rs.getDouble("cgpa_gap"),
                                        userProjectTypes.contains(preferredType)
                                );
                                grouped.put(roleId, acc);
                            }

                            UUID cutoffId = readUuid(rs, "cutoff_id");
                            if (cutoffId != null) {
                                TopicDomain topic = TopicDomain.fromCode(rs.getString("topic_domain"));
                                double minTopicPct = rs.getDouble("min_topic_pct");
                                double candTopicPct = rs.getDouble("candidate_topic_pct");
                                double deficitPct = rs.getDouble("topic_deficit_pct");
                                acc.cutoffs.add(new RoleTopicCutoff(cutoffId, roleId, topic, minTopicPct));
                                acc.gaps.add(new TopicCutoffGap(topic, minTopicPct, candTopicPct, deficitPct));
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
    public List<LeaderboardEntry> findBatchLeaderboard(final String batchCode) {
        return withConnection(new SqlFunction<Connection, List<LeaderboardEntry>>() {
            @Override
            public List<LeaderboardEntry> apply(Connection conn) throws SQLException {
                boolean filtered = batchCode != null && !batchCode.isBlank();
                String sql = filtered
                        ?
                                "SELECT batch_rank, user_id, roll_number, full_name, batch_code, department, cgpa,\n" +
                                "       attempt_id, test_score_pct, portfolio_score_pct, composite_pri, readiness_band,\n" +
                                "       project_count, verified_project_count\n" +
                                "FROM v_batch_leaderboard\n" +
                                "WHERE batch_code = ?\n" +
                                "ORDER BY batch_rank ASC, composite_pri DESC, roll_number ASC"
                        :
                                "SELECT batch_rank, user_id, roll_number, full_name, batch_code, department, cgpa,\n" +
                                "       attempt_id, test_score_pct, portfolio_score_pct, composite_pri, readiness_band,\n" +
                                "       project_count, verified_project_count\n" +
                                "FROM v_batch_leaderboard\n" +
                                "ORDER BY batch_code ASC, batch_rank ASC, composite_pri DESC, roll_number ASC";

                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    if (filtered) {
                        ps.setString(1, batchCode.trim());
                    }
                    try (ResultSet rs = ps.executeQuery()) {
                        List<LeaderboardEntry> entries = new ArrayList<>();
                        while (rs.next()) {
                            entries.add(new LeaderboardEntry(
                                    rs.getInt("batch_rank"),
                                    readUuid(rs, "user_id"),
                                    rs.getString("roll_number"),
                                    rs.getString("full_name"),
                                    rs.getString("batch_code"),
                                    rs.getString("department"),
                                    rs.getDouble("cgpa"),
                                    readUuid(rs, "attempt_id"),
                                    rs.getDouble("test_score_pct"),
                                    rs.getDouble("portfolio_score_pct"),
                                    rs.getDouble("composite_pri"),
                                    ReadinessBand.fromCode(rs.getString("readiness_band")),
                                    rs.getInt("project_count"),
                                    rs.getInt("verified_project_count")
                            ));
                        }
                        return immutableList(entries);
                    }
                }
            }
        });
    }

    @Override
    public List<CohortTopicWeakness> findCohortTopicWeakness(final String batchCode) {
        return withConnection(new SqlFunction<Connection, List<CohortTopicWeakness>>() {
            @Override
            public List<CohortTopicWeakness> apply(Connection conn) throws SQLException {
                boolean filtered = batchCode != null && !batchCode.isBlank();
                String sql = filtered
                        ?
                                "SELECT batch_code, topic_domain, sample_count, avg_accuracy_pct,\n" +
                                "       min_accuracy_pct, max_accuracy_pct, weakness_count\n" +
                                "FROM v_cohort_topic_weakness\n" +
                                "WHERE batch_code = ?\n" +
                                "ORDER BY avg_accuracy_pct ASC, topic_domain ASC"
                        :
                                "SELECT batch_code, topic_domain, sample_count, avg_accuracy_pct,\n" +
                                "       min_accuracy_pct, max_accuracy_pct, weakness_count\n" +
                                "FROM v_cohort_topic_weakness\n" +
                                "ORDER BY batch_code ASC, avg_accuracy_pct ASC, topic_domain ASC";

                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    if (filtered) {
                        ps.setString(1, batchCode.trim());
                    }
                    try (ResultSet rs = ps.executeQuery()) {
                        List<CohortTopicWeakness> rows = new ArrayList<>();
                        while (rs.next()) {
                            rows.add(new CohortTopicWeakness(
                                    rs.getString("batch_code"),
                                    TopicDomain.fromCode(rs.getString("topic_domain")),
                                    rs.getInt("sample_count"),
                                    rs.getDouble("avg_accuracy_pct"),
                                    rs.getDouble("min_accuracy_pct"),
                                    rs.getDouble("max_accuracy_pct"),
                                    rs.getInt("weakness_count")
                            ));
                        }
                        return immutableList(rows);
                    }
                }
            }
        });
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

    private static boolean executeDeleteById(Connection conn, String sql, UUID id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private List<QuestionOption> fetchOptionsByQuestionId(Connection conn, UUID questionId) throws SQLException {
        String sql = "SELECT " + OPTION_COLUMNS + " FROM question_options WHERE question_id = ? ORDER BY display_order ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, questionId);
            try (ResultSet rs = ps.executeQuery()) {
                List<QuestionOption> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapOption(rs));
                }
                return immutableList(list);
            }
        }
    }

    private Map<UUID, List<QuestionOption>> fetchAllOptionsGrouped(Connection conn) throws SQLException {
        String sql = "SELECT " + OPTION_COLUMNS + " FROM question_options ORDER BY question_id ASC, display_order ASC";
        Map<UUID, List<QuestionOption>> grouped = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                QuestionOption opt = mapOption(rs);
                addGrouped(grouped, opt.questionId(), opt);
            }
        }
        return grouped;
    }

    private List<UUID> fetchBlueprintQuestionIds(Connection conn, UUID blueprintId) throws SQLException {
        String sql = "SELECT question_id FROM blueprint_questions WHERE blueprint_id = ? ORDER BY display_order ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, blueprintId);
            try (ResultSet rs = ps.executeQuery()) {
                List<UUID> ids = new ArrayList<>();
                while (rs.next()) {
                    ids.add(readUuid(rs, "question_id"));
                }
                return immutableList(ids);
            }
        }
    }

    private Map<UUID, List<UUID>> fetchAllBlueprintQuestionIds(Connection conn) throws SQLException {
        String sql = "SELECT blueprint_id, question_id FROM blueprint_questions ORDER BY blueprint_id ASC, display_order ASC";
        Map<UUID, List<UUID>> grouped = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                UUID bpId = readUuid(rs, "blueprint_id");
                UUID qId = readUuid(rs, "question_id");
                addGrouped(grouped, bpId, qId);
            }
        }
        return grouped;
    }

    private List<RoleTopicCutoff> fetchCutoffsByRole(Connection conn, UUID roleId) throws SQLException {
        String sql = "SELECT id, role_id, topic_domain, min_topic_pct FROM role_topic_cutoffs WHERE role_id = ? ORDER BY topic_domain ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, roleId);
            try (ResultSet rs = ps.executeQuery()) {
                List<RoleTopicCutoff> cutoffs = new ArrayList<>();
                while (rs.next()) {
                    cutoffs.add(mapCutoff(rs));
                }
                return immutableList(cutoffs);
            }
        }
    }

    private Map<UUID, List<RoleTopicCutoff>> fetchAllCutoffsGrouped(Connection conn) throws SQLException {
        String sql = "SELECT id, role_id, topic_domain, min_topic_pct FROM role_topic_cutoffs ORDER BY role_id ASC, topic_domain ASC";
        Map<UUID, List<RoleTopicCutoff>> grouped = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                RoleTopicCutoff cutoff = mapCutoff(rs);
                addGrouped(grouped, cutoff.roleId(), cutoff);
            }
        }
        return grouped;
    }

    private Set<ProjectType> fetchProjectTypesForUser(Connection conn, UUID userId) throws SQLException {
        String sql = "SELECT DISTINCT project_type FROM portfolio_projects WHERE user_id = ?";
        Set<ProjectType> types = new HashSet<>();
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

    private static UserProfile mapUser(ResultSet rs) throws SQLException {
        return new UserProfile(
                readUuid(rs, "id"),
                rs.getString("email"),
                rs.getString("roll_number"),
                rs.getString("full_name"),
                UserRole.fromCode(rs.getString("role")),
                rs.getString("batch_code"),
                rs.getString("department"),
                rs.getDouble("cgpa"),
                rs.getString("password_hash"),
                rs.getString("password_salt"),
                readInstant(rs, "created_at")
        );
    }

    private static QuestionOption mapOption(ResultSet rs) throws SQLException {
        return new QuestionOption(
                readUuid(rs, "id"),
                readUuid(rs, "question_id"),
                rs.getString("option_label"),
                rs.getString("option_text"),
                rs.getDouble("option_weight"),
                rs.getString("trait_axis"),
                rs.getBoolean("is_optimal"),
                rs.getInt("display_order")
        );
    }

    private static AssessmentQuestion mapQuestion(ResultSet rs, List<QuestionOption> options) throws SQLException {
        try {
            return AssessmentQuestion.create(
                    readUuid(rs, "id"),
                    QuestionType.fromCode(rs.getString("question_type")),
                    TopicDomain.fromCode(rs.getString("topic_domain")),
                    rs.getString("tech_stack"),
                    DifficultyTier.fromCode(rs.getString("difficulty_tier")),
                    rs.getDouble("base_weight"),
                    rs.getDouble("negative_penalty"),
                    rs.getString("prompt"),
                    rs.getString("accepted_answer"),
                    rs.getString("explanation"),
                    rs.getBoolean("active"),
                    readInstant(rs, "created_at"),
                    options
            );
        } catch (InvalidRubricWeightException ex) {
            throw new DatabaseConnectionException("Corrupt question rubric weight in database", ex);
        }
    }

    private static AssessmentBlueprint mapBlueprint(ResultSet rs, List<UUID> questionIds) throws SQLException {
        return new AssessmentBlueprint(
                readUuid(rs, "id"),
                rs.getString("title"),
                rs.getString("description"),
                rs.getInt("duration_seconds"),
                rs.getDouble("test_weight_pct"),
                rs.getDouble("portfolio_weight_pct"),
                rs.getDouble("passing_pri"),
                rs.getBoolean("published"),
                readInstant(rs, "created_at"),
                questionIds
        );
    }

    private static Attempt mapAttempt(ResultSet rs) throws SQLException {
        return new Attempt(
                readUuid(rs, "id"),
                readUuid(rs, "user_id"),
                readUuid(rs, "blueprint_id"),
                readInstant(rs, "started_at"),
                readNullableInstant(rs, "submitted_at"),
                rs.getInt("elapsed_seconds"),
                rs.getBoolean("auto_submitted"),
                rs.getDouble("test_score_pct"),
                rs.getDouble("portfolio_score_pct"),
                rs.getDouble("composite_pri"),
                ReadinessBand.fromCode(rs.getString("readiness_band"))
        );
    }

    private static PortfolioArtifact mapPortfolio(ResultSet rs) throws SQLException {
        return new PortfolioArtifact(
                readUuid(rs, "id"),
                readUuid(rs, "user_id"),
                rs.getString("title"),
                ProjectType.fromCode(rs.getString("project_type")),
                rs.getString("tech_stack"),
                rs.getString("summary"),
                rs.getString("repo_url"),
                rs.getString("live_demo_url"),
                rs.getString("proof_evidence"),
                rs.getInt("complexity_score"),
                rs.getBoolean("verified_by_admin"),
                rs.getDouble("computed_score"),
                readInstant(rs, "created_at")
        );
    }

    private static Company mapCompany(ResultSet rs) throws SQLException {
        return new Company(
                readUuid(rs, "id"),
                rs.getString("name"),
                rs.getString("tier"),
                rs.getString("industry"),
                rs.getString("hiring_cycle"),
                rs.getString("overview")
        );
    }

    private static CompanyRole mapCompanyRole(ResultSet rs, List<RoleTopicCutoff> cutoffs) throws SQLException {
        return new CompanyRole(
                readUuid(rs, "id"),
                readUuid(rs, "company_id"),
                rs.getString("role_title"),
                rs.getDouble("min_pri"),
                rs.getDouble("min_cgpa"),
                ProjectType.fromCode(rs.getString("preferred_project_type")),
                rs.getString("required_stack"),
                rs.getString("ctc_band"),
                rs.getString("recommended_courses"),
                cutoffs
        );
    }

    private static RoleTopicCutoff mapCutoff(ResultSet rs) throws SQLException {
        return new RoleTopicCutoff(
                readUuid(rs, "id"),
                readUuid(rs, "role_id"),
                TopicDomain.fromCode(rs.getString("topic_domain")),
                rs.getDouble("min_topic_pct")
        );
    }

    private static UUID readUuid(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);
        if (value == null) {
            return null;
        }
        if (value instanceof UUID) {
            return (UUID) value;
        }
        return UUID.fromString(value.toString());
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

    private interface SqlBinder {
        void bind(PreparedStatement ps) throws SQLException;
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
                Company company,
                UUID roleId,
                String roleTitle,
                double minPri,
                double minCgpa,
                ProjectType preferredProjectType,
                String requiredStack,
                String ctcBand,
                String recommendedCourses,
                double priGap,
                double cgpaGap,
                boolean preferredProjectMatched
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
                    preferredProjectType, requiredStack, ctcBand, recommendedCourses, cutoffs
            );
            return new CompanyRoleMatch(
                    company, role, candidatePri, candidateCgpa,
                    priGap, cgpaGap, maxTopicDeficit, gaps, preferredProjectMatched, eligible
            );
        }
    }
}
