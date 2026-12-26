package com.prepai.model;

public record SkillPerformance(
        QuestionSkillType skillType,
        int total,
        int answered,
        int correct
) {
    public int getIncorrectCount() {
        return Math.max(0, total - correct);
    }

    public int getWrongAnsweredCount() {
        return Math.max(0, answered - correct);
    }

    public double getAccuracyPercent() {
        if (answered <= 0) {
            return 0.0;
        }
        return (100.0 * correct) / answered;
    }

    public double getOverallPercent() {
        if (total <= 0) {
            return 0.0;
        }
        return (100.0 * correct) / total;
    }
}
