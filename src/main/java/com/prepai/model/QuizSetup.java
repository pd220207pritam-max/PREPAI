package com.prepai.model;

import java.util.Collections;
import java.util.Set;

public record QuizSetup(
        Set<Integer> categoryIds,
        Difficulty difficulty,
        int questionCount,
        String topic,
        boolean aiMode
) {
    public QuizSetup(Set<Integer> categoryIds, Difficulty difficulty, int questionCount) {
        this(categoryIds, difficulty, questionCount, null, false);
    }

    public QuizSetup {
        categoryIds = categoryIds != null ? Collections.unmodifiableSet(categoryIds) : Collections.emptySet();
        topic = (topic != null && !topic.isBlank()) ? topic.trim() : null;
    }
}
