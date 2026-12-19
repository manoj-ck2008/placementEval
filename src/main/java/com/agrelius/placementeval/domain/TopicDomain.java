package com.agrelius.placementeval.domain;

import com.agrelius.placementeval.interfaces.CodedEnum;

/**
 * Technical and behavioral competency domains evaluated across assessments and company cutoffs.
 */
public enum TopicDomain implements CodedEnum {
    DSA("DSA", "Data Structures & Algorithms"),
    CORE_JAVA("CORE_JAVA", "Core Java"),
    DBMS("DBMS", "Database Management Systems"),
    OPERATING_SYSTEMS("OPERATING_SYSTEMS", "Operating Systems"),
    SYSTEM_DESIGN("SYSTEM_DESIGN", "System Design"),
    WEB_BACKEND("WEB_BACKEND", "Web Backend & APIs"),
    BEHAVIORAL("BEHAVIORAL", "Behavioral & Engineering Ethics");

    private final String code;
    private final String displayName;

    TopicDomain(String code, String displayName) {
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

    public static TopicDomain fromCode(String rawCode) {
        return (TopicDomain) CodedEnum.lookup("TopicDomain", values(), rawCode);
    }
}
