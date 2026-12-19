package com.agrelius.placementeval.interfaces;

import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.Attempt;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.domain.Company;
import com.agrelius.placementeval.domain.CompanyRole;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.QuestionType;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.TopicMetric;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.domain.UserRole;
import java.util.List;
import java.util.UUID;
import com.agrelius.placementeval.db.CohortTopicWeakness;
import com.agrelius.placementeval.db.CompanyRoleMatch;
import com.agrelius.placementeval.db.LeaderboardEntry;

/**
 * Narrow JDBC persistence seam isolating domain, scoring, and UI layers from SQL and adapter details.
 */
public interface PlacementRepository {

    // Users
    UserProfile findUserById(UUID userId);

    UserProfile findUserByEmail(String email);

    UserProfile findUserByRollNumber(String rollNumber);

    UserProfile findUserByEmailOrRollNumber(String identifier);

    List<UserProfile> findAllUsers();

    List<UserProfile> findUsersByRole(UserRole role);

    UserProfile createUser(UserProfile user);

    UserProfile updateUser(UserProfile user);

    // Questions & Options
    AssessmentQuestion findQuestionById(UUID questionId);

    List<AssessmentQuestion> findAllQuestions();

    List<AssessmentQuestion> findQuestions(QuestionType typeFilter, TopicDomain topicFilter, Boolean activeFilter);

    AssessmentQuestion createQuestion(AssessmentQuestion question);

    AssessmentQuestion updateQuestion(AssessmentQuestion question);

    void setQuestionActive(UUID questionId, boolean active);

    boolean deleteQuestion(UUID questionId);

    // Assessment Blueprints
    AssessmentBlueprint findBlueprintById(UUID blueprintId);

    List<AssessmentBlueprint> findAllBlueprints(boolean publishedOnly);

    List<AssessmentQuestion> findQuestionsForBlueprint(UUID blueprintId);

    AssessmentBlueprint createBlueprint(AssessmentBlueprint blueprint);

    AssessmentBlueprint updateBlueprint(AssessmentBlueprint blueprint);

    boolean deleteBlueprint(UUID blueprintId);

    // Attempts, Responses & Topic Metrics
    Attempt saveSubmittedAttempt(Attempt attempt, List<AttemptResponse> responses, List<TopicMetric> topicMetrics);

    Attempt findAttemptById(UUID attemptId);

    List<Attempt> findAttemptsByUser(UUID userId);

    Attempt findLatestAttemptByUser(UUID userId);

    List<AttemptResponse> findResponsesByAttempt(UUID attemptId);

    List<TopicMetric> findTopicMetricsByAttempt(UUID attemptId);

    void updateAttemptPortfolioAndPri(UUID attemptId, double portfolioScorePct, double compositePri, ReadinessBand readinessBand);

    // Portfolio Projects
    PortfolioArtifact findPortfolioProjectById(UUID projectId);

    List<PortfolioArtifact> findPortfolioProjectsByUser(UUID userId);

    List<PortfolioArtifact> findAllPortfolioProjects();

    PortfolioArtifact createPortfolioProject(PortfolioArtifact artifact);

    PortfolioArtifact updatePortfolioProject(PortfolioArtifact artifact);

    void setPortfolioProjectVerified(UUID projectId, boolean verified);

    boolean deletePortfolioProject(UUID projectId);

    // Companies, Roles & Topic Cutoffs
    Company findCompanyById(UUID companyId);

    List<Company> findAllCompanies();

    Company createCompany(Company company);

    Company updateCompany(Company company);

    boolean deleteCompany(UUID companyId);

    CompanyRole findCompanyRoleById(UUID roleId);

    List<CompanyRole> findRolesByCompany(UUID companyId);

    List<CompanyRole> findAllCompanyRoles();

    CompanyRole createCompanyRole(CompanyRole role);

    CompanyRole updateCompanyRole(CompanyRole role);

    boolean deleteCompanyRole(UUID roleId);

    // Analytical SQL Queries
    List<CompanyRoleMatch> evaluateCompanyCutoffsForUser(UUID userId, UUID attemptId);

    List<LeaderboardEntry> findBatchLeaderboard(String batchCode);

    List<CohortTopicWeakness> findCohortTopicWeakness(String batchCode);
}
