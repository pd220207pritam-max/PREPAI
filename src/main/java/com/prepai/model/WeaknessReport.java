package com.prepai.model;

import java.util.List;
import java.util.Optional;

public record WeaknessReport(
        List<SkillPerformance> skillBreakdown,
        List<TopicPerformance> topicBreakdown,
        Optional<SkillPerformance> weakestSkill,
        Optional<TopicPerformance> weakestTopic,
        String fallbackAdvice,
        Optional<String> cachedAiAdvice
) {
    public static WeaknessReport empty() {
        return new WeaknessReport(
                List.of(),
                List.of(),
                Optional.empty(),
                Optional.empty(),
                "",
                Optional.empty()
        );
    }
}
