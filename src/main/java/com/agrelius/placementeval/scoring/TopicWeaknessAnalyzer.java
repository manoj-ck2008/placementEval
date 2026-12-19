package com.agrelius.placementeval.scoring;

import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.domain.MasteryStatus;
import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.TopicMetric;
import com.agrelius.placementeval.interfaces.WeightedGradable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.UUID;

/**
 * Classifies candidate attempt performance per TopicDomain into Strengths (>= 75%),
 * Developing (50..74.99%), and Weaknesses (< 50%), and builds a PriorityQueue remediation plan.
 */
public final class TopicWeaknessAnalyzer {

    private static final double STRENGTH_TARGET_PCT = 75.0;

    /**
     * Analyzes topic mastery against the canonical 75% Strength target.
     */
    public TopicAnalysisResult analyze(
            UUID attemptId,
            List<AssessmentQuestion> questions,
            List<AttemptResponse> evaluatedResponses
    ) {
        return analyze(attemptId, questions, evaluatedResponses, Collections.emptyMap());
    }

    /**
     * Overloaded analysis allowing custom per-topic target accuracy thresholds (e.g., company cutoffs).
     */
    public TopicAnalysisResult analyze(
            UUID attemptId,
            List<AssessmentQuestion> questions,
            List<AttemptResponse> evaluatedResponses,
            Map<TopicDomain, Double> customTargetByTopic
    ) {
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        Objects.requireNonNull(questions, "questions must not be null");
        Objects.requireNonNull(evaluatedResponses, "evaluatedResponses must not be null");

        Map<UUID, AssessmentQuestion> questionById = new HashMap<>(questions.size() * 2);
        for (AssessmentQuestion question : questions) {
            questionById.put(question.id(), question);
        }

        HashMap<TopicDomain, Double> earnedByTopic = new HashMap<>();
        HashMap<TopicDomain, Double> maxByTopic = new HashMap<>();

        for (AttemptResponse response : evaluatedResponses) {
            AssessmentQuestion question = questionById.get(response.questionId());
            if (question == null) {
                continue;
            }
            TopicDomain topic = question.topicDomain();
            double max = response.maxWeight() > 0.0 ? response.maxWeight() : question.maxWeightedScore();
            addTopicScore(earnedByTopic, topic, response.earnedWeight());
            addTopicScore(maxByTopic, topic, max);
        }

        HashMap<TopicDomain, TopicMetric> metricsByTopic = new HashMap<>();
        List<TopicMetric> strengths = new ArrayList<>();
        List<TopicMetric> developing = new ArrayList<>();
        List<TopicMetric> weaknesses = new ArrayList<>();
        PriorityQueue<RemediationAction> queue = new PriorityQueue<>();

        for (TopicDomain topic : TopicDomain.values()) {
            double maxPoints = getDoubleOrDefault(maxByTopic, topic, 0.0);
            if (maxPoints <= 0.0) {
                continue;
            }
            double earnedPoints = getDoubleOrDefault(earnedByTopic, topic, 0.0);
            double accuracyPct = WeightedScoringEngine.clampPercentage((earnedPoints / maxPoints) * 100.0);
            MasteryStatus status = MasteryStatus.fromAccuracy(accuracyPct);

            TopicMetric metric = new TopicMetric(
                    UUID.randomUUID(),
                    attemptId,
                    topic,
                    WeightedGradable.roundScore(earnedPoints),
                    WeightedGradable.roundScore(maxPoints),
                    accuracyPct,
                    status
            );
            metricsByTopic.put(topic, metric);

            switch (status) {
                case STRENGTH:
                    strengths.add(metric);
                    break;
                case DEVELOPING:
                    developing.add(metric);
                    break;
                case WEAKNESS:
                    weaknesses.add(metric);
                    break;
                default:
                    break;
            }

            double targetPct = customTargetByTopic != null
                    ? getDoubleOrDefault(customTargetByTopic, topic, STRENGTH_TARGET_PCT)
                    : STRENGTH_TARGET_PCT;
            if (accuracyPct < targetPct) {
                queue.add(new RemediationAction(
                        topic,
                        accuracyPct,
                        targetPct,
                        WeightedScoringEngine.clampPercentage(targetPct - accuracyPct),
                        status,
                        recommendedStudyFocus(topic)
                ));
            }
        }

        List<RemediationAction> ordered = new ArrayList<>(queue.size());
        while (!queue.isEmpty()) {
            ordered.add(queue.poll());
        }

        return new TopicAnalysisResult(metricsByTopic, strengths, developing, weaknesses, ordered);
    }

    private static String recommendedStudyFocus(TopicDomain topic) {
        switch (topic) {
            case DSA:
                return "Practice graph shortest paths, trees/LCA, and complexity edge cases.";
            case CORE_JAVA:
                return "Drill Java 21 virtual threads, collections internals, and JDBC safety.";
            case DBMS:
                return "Focus on composite B-Tree index prefixes, MVCC isolation, and window SQL.";
            case OPERATING_SYSTEMS:
                return "Review Coffman deadlock conditions, virtual memory paging, and synchronization.";
            case SYSTEM_DESIGN:
                return "Study write-ahead buffering, connection pool sizing, and consistent hashing.";
            case WEB_BACKEND:
                return "Reinforce HTTP idempotency semantics, HikariCP diagnostics, and PBKDF2 hashing.";
            case BEHAVIORAL:
            default:
                return "Apply ownership, reproducible root-cause debugging, and collaborative trade-offs.";
        }
    }

    private static void addTopicScore(Map<TopicDomain, Double> map, TopicDomain topic, double delta) {
        Double existing = map.get(topic);
        map.put(topic, existing != null ? existing + delta : delta);
    }

    private static double getDoubleOrDefault(Map<TopicDomain, Double> map, TopicDomain topic, double fallback) {
        Double existing = map.get(topic);
        return existing != null ? existing : fallback;
    }
}
