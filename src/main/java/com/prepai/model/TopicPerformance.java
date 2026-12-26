package com.prepai.model;

public record TopicPerformance(
        int categoryId,
        String categoryName,
        String topic,
        int total,
        int answered,
        int correct
) {
    public int getIncorrectCount() {
        return Math.max(0, total - correct);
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
