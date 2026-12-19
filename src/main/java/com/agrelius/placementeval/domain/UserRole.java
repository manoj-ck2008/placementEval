package com.agrelius.placementeval.domain;

import com.agrelius.placementeval.interfaces.CodedEnum;

/**
 * User roles recognized by Meridian Placement Eval.
 */
public enum UserRole implements CodedEnum {
    CANDIDATE("CANDIDATE", "Candidate"),
    EVALUATOR("EVALUATOR", "Evaluator");

    private final String code;
    private final String displayName;

    UserRole(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    @Override
    public String code() {
        return code;
    }

    public String displayName() {
        return displayName;
    }

    public boolean isEvaluator() {
        return this == EVALUATOR;
    }

    public static UserRole fromCode(String rawCode) {
        return (UserRole) CodedEnum.lookup("UserRole", values(), rawCode);
    }
}
