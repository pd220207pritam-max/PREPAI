package com.prepai.model;

import java.util.Locale;

public enum QuestionSkillType {
    CALCULATION("Calculation"),
    CONCEPTUAL("Conceptual"),
    CODE_OUTPUT("Code Output"),
    PROBLEM_SOLVING("Problem Solving");

    private final String displayName;

    QuestionSkillType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static QuestionSkillType fromString(String value) {
        if (value == null || value.isBlank()) {
            return CONCEPTUAL;
        }
        String normalized = value.trim().toUpperCase(Locale.ENGLISH)
                .replace('-', '_')
                .replace(' ', '_');
        return switch (normalized) {
            case "CALCULATION", "NUMERIC", "NUMERICAL", "MATH", "QUANTITATIVE" -> CALCULATION;
            case "CODE_OUTPUT", "CODE", "CODING", "SYNTAX", "SQL" -> CODE_OUTPUT;
            case "PROBLEM_SOLVING", "REASONING", "LOGICAL", "DEBUGGING", "SCENARIO", "ANALYTICAL" -> PROBLEM_SOLVING;
            default -> CONCEPTUAL;
        };
    }
}
