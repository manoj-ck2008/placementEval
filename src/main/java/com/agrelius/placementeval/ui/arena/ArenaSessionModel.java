package com.agrelius.placementeval.ui.arena;

import com.agrelius.placementeval.threads.AutosaveSnapshot;
import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.collections.QuestionNavigationStack;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Pure presentation state model for an active timed assessment session, managing
 * question responses, flag state, and the QuestionNavigationStack backtrack history.
 */
public final class ArenaSessionModel {

    private final AssessmentBlueprint blueprint;
    private final List<AssessmentQuestion> questions;
    private final Instant startedAt;
    private final QuestionNavigationStack navigationStack = new QuestionNavigationStack();
    private final Map<UUID, UUID> selectedOptionByQuestion = new HashMap<>();
    private final Map<UUID, String> textAnswerByQuestion = new HashMap<>();
    private final Map<UUID, Integer> timeSpentByQuestion = new HashMap<>();
    private final Set<UUID> flaggedQuestions = new HashSet<>();

    private int currentIndex;
    private long questionEnteredMillis;

    public ArenaSessionModel(AssessmentBlueprint blueprint, List<AssessmentQuestion> questions) {
        this.blueprint = Objects.requireNonNull(blueprint, "blueprint must not be null");
        Objects.requireNonNull(questions, "questions must not be null");
        if (questions.isEmpty()) {
            throw new IllegalArgumentException("Assessment requires at least one question");
        }
        this.questions = Collections.unmodifiableList(new ArrayList<>(questions));
        this.startedAt = Instant.now();
        this.currentIndex = 0;
        this.questionEnteredMillis = System.currentTimeMillis();
    }

    public AssessmentBlueprint blueprint() {
        return blueprint;
    }

    public List<AssessmentQuestion> questions() {
        return questions;
    }

    public Instant startedAt() {
        return startedAt;
    }

    public int currentIndex() {
        return currentIndex;
    }

    public AssessmentQuestion currentQuestion() {
        return questions.get(currentIndex);
    }

    public QuestionNavigationStack navigationStack() {
        return navigationStack;
    }

    public void selectQuestion(int nextIndex) {
        if (nextIndex < 0 || nextIndex >= questions.size() || nextIndex == currentIndex) {
            return;
        }
        accumulateCurrentQuestionTime();
        navigationStack.pushIfDistinct(currentIndex);
        currentIndex = nextIndex;
        questionEnteredMillis = System.currentTimeMillis();
    }

    public int goBack() {
        int previous = navigationStack.pop();
        if (previous >= 0 && previous < questions.size()) {
            accumulateCurrentQuestionTime();
            currentIndex = previous;
            questionEnteredMillis = System.currentTimeMillis();
        }
        return previous;
    }

    public void recordOptionSelection(UUID questionId, UUID optionId) {
        Objects.requireNonNull(questionId, "questionId must not be null");
        if (optionId == null) {
            selectedOptionByQuestion.remove(questionId);
        } else {
            selectedOptionByQuestion.put(questionId, optionId);
        }
    }

    public void recordTextAnswer(UUID questionId, String rawText) {
        Objects.requireNonNull(questionId, "questionId must not be null");
        if (rawText == null || rawText.isBlank()) {
            textAnswerByQuestion.remove(questionId);
        } else {
            textAnswerByQuestion.put(questionId, rawText);
        }
    }

    public boolean toggleFlag(UUID questionId) {
        Objects.requireNonNull(questionId, "questionId must not be null");
        if (flaggedQuestions.contains(questionId)) {
            flaggedQuestions.remove(questionId);
            return false;
        }
        flaggedQuestions.add(questionId);
        return true;
    }

    public UUID selectedOptionId(UUID questionId) {
        return selectedOptionByQuestion.get(questionId);
    }

    public String textAnswer(UUID questionId) {
        String text = textAnswerByQuestion.get(questionId);
        return text != null ? text : "";
    }

    public boolean isAnswered(UUID questionId) {
        if (selectedOptionByQuestion.containsKey(questionId)) {
            return true;
        }
        String text = textAnswerByQuestion.get(questionId);
        return text != null && !text.isBlank();
    }

    public boolean isFlagged(UUID questionId) {
        return flaggedQuestions.contains(questionId);
    }

    public int answeredCount() {
        int count = 0;
        for (AssessmentQuestion q : questions) {
            if (isAnswered(q.id())) {
                count++;
            }
        }
        return count;
    }

    public int flaggedCount() {
        return flaggedQuestions.size();
    }

    public AutosaveSnapshot buildSnapshot(UUID attemptId, UUID userId, int elapsedSeconds) {
        return new AutosaveSnapshot(
                attemptId,
                userId,
                blueprint.id(),
                Math.max(0, elapsedSeconds),
                buildSubmissionResponses(attemptId),
                Instant.now()
        );
    }

    public List<AttemptResponse> buildSubmissionResponses(UUID attemptId) {
        accumulateCurrentQuestionTime();
        List<AttemptResponse> result = new ArrayList<>(questions.size());
        for (AssessmentQuestion q : questions) {
            UUID optId = selectedOptionByQuestion.get(q.id());
            String text = textAnswerByQuestion.get(q.id());
            Integer spentValue = timeSpentByQuestion.get(q.id());
            int spent = spentValue != null ? spentValue : 0;
            boolean flagged = flaggedQuestions.contains(q.id());
            result.add(new AttemptResponse(
                    UUID.randomUUID(),
                    attemptId,
                    q.id(),
                    optId,
                    text,
                    0.0,
                    0.0,
                    spent,
                    flagged
            ));
        }
        return result;
    }

    private void accumulateCurrentQuestionTime() {
        long now = System.currentTimeMillis();
        int deltaSeconds = (int) Math.max(0L, (now - questionEnteredMillis) / 1000L);
        UUID currentId = questions.get(currentIndex).id();
        if (deltaSeconds > 0) {
            Integer prev = timeSpentByQuestion.get(currentId);
            timeSpentByQuestion.put(currentId, (prev != null ? prev : 0) + deltaSeconds);
        }
        questionEnteredMillis = now;
    }
}
