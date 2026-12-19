package com.agrelius.placementeval.domain;

import com.agrelius.placementeval.interfaces.CodedEnum;

/**
 * Portfolio artifact project classifications aligned with V001 and company role preferences.
 */
public enum ProjectType implements CodedEnum {
    FULL_STACK_SYSTEM("FULL_STACK_SYSTEM", "Full-Stack System"),
    BACKEND_API("BACKEND_API", "Backend API"),
    DATA_ML_PIPELINE("DATA_ML_PIPELINE", "Data & ML Pipeline"),
    SYSTEMS_INFRA("SYSTEMS_INFRA", "Systems & Infrastructure"),
    DESKTOP_NATIVE("DESKTOP_NATIVE", "Desktop Native"),
    OPEN_SOURCE_CONTRIBUTION("OPEN_SOURCE_CONTRIBUTION", "Open-Source Contribution");

    private final String code;
    private final String displayName;

    ProjectType(String code, String displayName) {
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

    public static ProjectType fromCode(String rawCode) {
        return (ProjectType) CodedEnum.lookup("ProjectType", values(), rawCode);
    }
}
