package com.agrelius.placementeval.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.concurrency.AutosaveSnapshot;
import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.BehavioralScenarioQuestion;
import com.agrelius.placementeval.domain.DifficultyTier;
import com.agrelius.placementeval.domain.FillInBlankQuestion;
import com.agrelius.placementeval.domain.LikertAgreementQuestion;
import com.agrelius.placementeval.domain.MasteryStatus;
import com.agrelius.placementeval.domain.MultipleChoiceQuestion;
import com.agrelius.placementeval.domain.PersonalityTraitQuestion;
import com.agrelius.placementeval.domain.QuestionOption;
import com.agrelius.placementeval.domain.QuestionType;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.TechStackCaseQuestion;
import com.agrelius.placementeval.domain.TimerUrgencyState;
import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.TopicMetric;
import com.agrelius.placementeval.domain.TraitAxis;
import com.agrelius.placementeval.domain.TrueFalseQuestion;
import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import com.agrelius.placementeval.scoring.RemediationAction;
import com.agrelius.placementeval.scoring.ReviewEntry;
import com.agrelius.placementeval.scoring.ReviewFilterMode;
import com.agrelius.placementeval.ui.arena.ArenaSessionModel;
import com.agrelius.placementeval.ui.arena.DynamicCountdownHeader;
import com.agrelius.placementeval.ui.review.SolutionReviewView;
import com.agrelius.placementeval.ui.scorecard.ScorecardView;
import com.agrelius.placementeval.ui.scorecard.TopicMetricsView;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ArenaAndScorecardViewModelTest {

    @BeforeAll
    static void initToolkit() {
        FxToolkitSupport.ensureStarted();
    }

    @Test
    void arenaSessionModelTracksSevenQuestionFormatsNavigationStackAndAutosaveSnapshots() throws Exception {
        List<AssessmentQuestion> questions = sampleSevenQuestions();
        List<UUID> questionIds = new ArrayList<>(questions.size());
        for (AssessmentQuestion q : questions) {
            questionIds.add(q.id());
        }
        AssessmentBlueprint blueprint = new AssessmentBlueprint(
                UUID.randomUUID(), "Meridian Full-Stack Readiness", "7-format test",
                2700, 70.0, 30.0, 65.0, true, Instant.now(),
                questionIds
        );

        ArenaSessionModel model = new ArenaSessionModel(blueprint, questions);
        assertEquals(0, model.currentIndex());
        assertEquals(0, model.answeredCount());
        assertTrue(model.navigationStack().isEmpty());

        model.recordOptionSelection(questions.get(0).id(), questions.get(0).options().get(0).id());
        model.selectQuestion(2);
        assertEquals(2, model.currentIndex());
        assertEquals(1, model.navigationStack().size());

        model.recordTextAnswer(questions.get(2).id(), "PreparedStatement");
        model.toggleFlag(questions.get(2).id());
        assertTrue(model.isFlagged(questions.get(2).id()));
        assertEquals(2, model.answeredCount());
        assertEquals(1, model.flaggedCount());

        assertEquals(0, model.goBack());
        assertEquals(0, model.currentIndex());
        assertEquals(-1, model.goBack());

        UUID attemptId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        AutosaveSnapshot snapshot = model.buildSnapshot(attemptId, userId, 120);
        assertEquals(120, snapshot.elapsedSeconds());
        assertEquals(7, snapshot.responses().size());
        assertEquals(7, model.buildSubmissionResponses(attemptId).size());
    }

    @Test
    void dynamicCountdownHeaderUpdatesUrgencyStylesAndTabularReadout() throws Exception {
        DynamicCountdownHeader header = new DynamicCountdownHeader();
        header.setReducedMotion(true);
        runOnFxAndWait(() -> {
            header.configureSession("Meridian Full-Stack Readiness", 2700, 30);

            header.updateTimer(605, 2700, TimerUrgencyState.EMERALD, 5, 30);
            assertEquals("10:05", header.timerText());
            assertTrue(header.progressBarStyleClasses().contains(ObsidianCopperTokens.TIMER_NORMAL_CLASS));

            header.updateTimer(240, 2700, TimerUrgencyState.AMBER, 15, 30);
            assertEquals("04:00", header.timerText());
            assertTrue(header.progressBarStyleClasses().contains(ObsidianCopperTokens.TIMER_WARNING_CLASS));
            assertFalse(header.progressBarStyleClasses().contains(ObsidianCopperTokens.TIMER_NORMAL_CLASS));

            header.updateTimer(45, 2700, TimerUrgencyState.CRIMSON, 28, 30);
            assertEquals("00:45", header.timerText());
            assertTrue(header.progressBarStyleClasses().contains(ObsidianCopperTokens.TIMER_CRITICAL_CLASS));
            assertEquals("28 / 30 Answered", header.answeredText());

            header.dispose();
        });
    }

    private static void runOnFxAndWait(Runnable action) throws Exception {
        if (Platform.isFxApplicationThread()) {
            action.run();
            return;
        }
        CountDownLatch latch = new CountDownLatch(1);
        java.util.concurrent.atomic.AtomicReference<Throwable> error = new java.util.concurrent.atomic.AtomicReference<>();
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable t) {
                error.set(t);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(5, TimeUnit.SECONDS), "FX action timed out");
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    @Test
    void scorecardTopicMetricsAndSolutionReviewFilterRenderReportCleanly() {
        PlacementReadinessReport report = sampleReport();

        TopicMetricsView topicMetricsView = new TopicMetricsView();
        topicMetricsView.render(report);
        assertEquals(1, topicMetricsView.strengthCount());
        assertEquals(1, topicMetricsView.developingCount());
        assertEquals(1, topicMetricsView.weaknessCount());
        assertEquals(2, topicMetricsView.remediationCount());

        ScorecardView scorecardView = new ScorecardView();
        scorecardView.setReducedMotion(true);
        scorecardView.render(report);
        assertEquals("76.1", scorecardView.priScoreText());
        assertEquals("Placement Ready", scorecardView.readinessBandText());
        scorecardView.dispose();

        SolutionReviewView reviewView = new SolutionReviewView();
        reviewView.setReducedMotion(true);
        reviewView.render(report);
        assertEquals(3, reviewView.visibleEntryCount());

        reviewView.applyFilter(ReviewFilterMode.INCORRECT);
        assertEquals(2, reviewView.visibleEntryCount());

        reviewView.applyFilter(ReviewFilterMode.FLAGGED);
        assertEquals(1, reviewView.visibleEntryCount());

        reviewView.applyFilter(ReviewFilterMode.WEAK_TOPICS);
        assertEquals(1, reviewView.visibleEntryCount());
        reviewView.dispose();
    }

    private static List<AssessmentQuestion> sampleSevenQuestions() throws Exception {
        UUID q1 = UUID.randomUUID();
        UUID q2 = UUID.randomUUID();
        UUID q3 = UUID.randomUUID();
        UUID q4 = UUID.randomUUID();
        UUID q5 = UUID.randomUUID();
        UUID q6 = UUID.randomUUID();
        UUID q7 = UUID.randomUUID();

        return List.of(
                new MultipleChoiceQuestion(q1, TopicDomain.DSA, "Algorithms", DifficultyTier.MEDIUM, 4.0, 1.0,
                        "LCA complexity?", "O(log N)",
                        List.of(new QuestionOption(UUID.randomUUID(), q1, "B", "O(log N)", 1.0, null, true, 1))),
                new TrueFalseQuestion(q2, TopicDomain.OPERATING_SYSTEMS, "OS", DifficultyTier.EASY, 2.0, 0.5,
                        "FIFO has Belady anomaly?", "True",
                        List.of(new QuestionOption(UUID.randomUUID(), q2, "TRUE", "True", 1.0, null, true, 1))),
                new FillInBlankQuestion(q3, TopicDomain.CORE_JAVA, "JDBC", DifficultyTier.MEDIUM, 4.0, 0.0,
                        "SQL injection safe interface?", "PreparedStatement", "Uses bound parameters."),
                new LikertAgreementQuestion(q4, TopicDomain.BEHAVIORAL, "Tests", DifficultyTier.EASY, 2.5,
                        "I write unit tests first.", "Prevents regressions.",
                        List.of(new QuestionOption(UUID.randomUUID(), q4, "5", "Strongly Agree", 1.0, "ANALYTICAL_RIGOR", true, 1))),
                new PersonalityTraitQuestion(q5, TopicDomain.BEHAVIORAL, "Ownership", DifficultyTier.MEDIUM, 3.0,
                        "API breaks. Action?", "Adapter + tests.",
                        List.of(new QuestionOption(UUID.randomUUID(), q5, "A", "Adapter", 1.0, "OWNERSHIP", true, 1))),
                new BehavioralScenarioQuestion(q6, TopicDomain.BEHAVIORAL, "Team", DifficultyTier.HARD, 4.0,
                        "Teammate blocked.", "Pair cleanly.",
                        List.of(new QuestionOption(UUID.randomUUID(), q6, "A", "Pair", 1.0, "COLLABORATION", true, 1))),
                new TechStackCaseQuestion(q7, TopicDomain.SYSTEM_DESIGN, "Postgres", DifficultyTier.HARD, 5.0,
                        "15k burst submits?", "Queue + pooled Postgres.",
                        List.of(new QuestionOption(UUID.randomUUID(), q7, "B", "Buffer", 1.0, "SYSTEMS_THINKING", true, 1)))
        );
    }

    private static PlacementReadinessReport sampleReport() {
        UUID attemptId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID blueprintId = UUID.randomUUID();

        TopicMetric s = new TopicMetric(UUID.randomUUID(), attemptId, TopicDomain.CORE_JAVA, 16.2, 18.0, 90.0, MasteryStatus.STRENGTH);
        TopicMetric d = new TopicMetric(UUID.randomUUID(), attemptId, TopicDomain.DSA, 11.2, 16.0, 70.0, MasteryStatus.DEVELOPING);
        TopicMetric w = new TopicMetric(UUID.randomUUID(), attemptId, TopicDomain.OPERATING_SYSTEMS, 5.4, 12.0, 45.0, MasteryStatus.WEAKNESS);

        List<ReviewEntry> entries = List.of(
                new ReviewEntry(UUID.randomUUID(), QuestionType.MULTIPLE_CHOICE, TopicDomain.CORE_JAVA, DifficultyTier.MEDIUM,
                        "Virtual threads?", "A: Virtual Threads", "A: Virtual Threads", 5.0, 5.0, true, false, 40,
                        "Project Loom virtual threads.", MasteryStatus.STRENGTH),
                new ReviewEntry(UUID.randomUUID(), QuestionType.TRUE_FALSE, TopicDomain.DSA, DifficultyTier.EASY,
                        "Every connected graph with V-1 edges is a tree?", "FALSE", "TRUE", -0.5, 2.0, false, false, 20,
                        "Connected + V-1 edges implies acyclic tree.", MasteryStatus.DEVELOPING),
                new ReviewEntry(UUID.randomUUID(), QuestionType.TECH_STACK_CASE, TopicDomain.OPERATING_SYSTEMS, DifficultyTier.HARD,
                        "Deadlock Coffman conditions?", "A: Starvation", "C: Circular Wait", -1.25, 5.0, false, true, 65,
                        "Circular Wait is one of the 4 Coffman conditions.", MasteryStatus.WEAKNESS)
        );

        return new PlacementReadinessReport(
                attemptId, userId, blueprintId,
                74.50, 79.75, 76.08, ReadinessBand.PLACEMENT_READY, true,
                Map.of(TopicDomain.CORE_JAVA, s, TopicDomain.DSA, d, TopicDomain.OPERATING_SYSTEMS, w),
                List.of(s), List.of(d), List.of(w),
                List.of(
                        new RemediationAction(TopicDomain.OPERATING_SYSTEMS, 45.0, 75.0, 30.0, MasteryStatus.WEAKNESS, "Review deadlocks."),
                        new RemediationAction(TopicDomain.DSA, 70.0, 75.0, 5.0, MasteryStatus.DEVELOPING, "Drill graphs.")
                ),
                Map.of(
                        TraitAxis.ANALYTICAL_RIGOR, 88.0,
                        TraitAxis.OWNERSHIP, 92.0,
                        TraitAxis.COLLABORATION, 80.0,
                        TraitAxis.SYSTEMS_THINKING, 72.0,
                        TraitAxis.ADAPTABILITY, 76.0
                ),
                Set.of("Java 21", "PostgreSQL"),
                entries
        );
    }
}
