package com.agrelius.placementeval.domain;

import com.agrelius.placementeval.interfaces.CodedEnum;

/**
 * Seven polymorphic assessment question formats aligned with V001 schema constraints.
 */
public enum QuestionType implements CodedEnum {
    FILL_IN_BLANK("FILL_IN_BLANK", "Fill in the Blank", true),
    MULTIPLE_CHOICE("MULTIPLE_CHOICE", "Multiple Choice", true),
    TRUE_FALSE("TRUE_FALSE", "True / False", true),
    LIKERT_AGREEMENT("LIKERT_AGREEMENT", "Agree / Disagree Likert", false),
    PERSONALITY_TRAIT("PERSONALITY_TRAIT", "Personality Trait", false),
    BEHAVIORAL_SCENARIO("BEHAVIORAL_SCENARIO", "Behavioral Scenario", false),
    TECH_STACK_CASE("TECH_STACK_CASE", "Tech Stack Case", false);

    private final String code;
    private final String displayName;
    private final boolean objective;

    QuestionType(String code, String displayName, boolean objective) {
        this.code = code;
        this.displayName = displayName;
        this.objective = objective;
    }

    @Override
    public String code() {
        return code;
    }

    public String displayName() {
        return displayName;
    }

    public boolean isObjective() {
        return objective;
    }

    public boolean isRubric() {
        return !objective;
    }

    public static QuestionType fromCode(String rawCode) {
        return (QuestionType) CodedEnum.lookup("QuestionType", values(), rawCode);
    }
}
