package com.prepai.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.prepai.ai.AiPromptBuilder;
import com.prepai.ai.AiQuestionParser;
import com.prepai.ai.GroqClient;
import com.prepai.dao.QuizAttemptDao;
import com.prepai.exception.AiException;
import com.prepai.exception.DatabaseException;
import com.prepai.model.AnalyticsData;
import com.prepai.model.Category;
import com.prepai.model.McqQuestion;
import com.prepai.model.QuestionSkillType;
import com.prepai.model.ResultData;
import com.prepai.model.ReviewItem;
import com.prepai.model.SkillPerformance;
import com.prepai.model.TopicPerformance;
import com.prepai.model.WeaknessReport;
import com.prepai.util.DisplayFormat;
import com.prepai.util.QuestionClassifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

public class WeaknessAdviceService {

    private static final Logger LOGGER = Logger.getLogger(WeaknessAdviceService.class.getName());

    private static final String ATTEMPT_SYSTEM_PROMPT = """
            You are an encouraging, practical computer science and aptitude study coach.
            Analyze the student's quiz breakdown and return valid JSON ONLY in this shape:
            {"advice":"short summary line","focusSteps":["bullet 1","bullet 2","bullet 3"]}
            
            Guidelines:
            1. Address the specific topics and question skill types (Calculation, Code Output, Problem Solving, or Conceptual) where the student missed or skipped questions.
            2. Keep "advice" to 1-2 concrete sentences referencing their actual numbers or weak areas.
            3. Provide 2-3 specific, actionable "focusSteps" (under 140 characters each).
            4. Never mention option letters (A, B, C, D). Keep tone constructive and motivating.
            """;

    private static final String OVERALL_SYSTEM_PROMPT = """
            You are an encouraging, practical computer science and aptitude study coach.
            Analyze the student's multi-quiz performance profile and return valid JSON ONLY in this shape:
            {"advice":"short overall diagnosis","focusSteps":["action 1","action 2","action 3"]}
            
            Guidelines:
            1. Pinpoint the top weak topics and skill pattern (for instance, Calculation vs Code Output vs Conceptual vs Problem Solving).
            2. Keep "advice" to 1-2 direct sentences.
            3. Provide 3 short, specific "focusSteps" telling them what to practice next.
            4. Output JSON only without markdown outside JSON.
            """;

    private final GroqClient groqClient;
    private final QuizAttemptDao quizAttemptDao;

    public WeaknessAdviceService(GroqClient groqClient, QuizAttemptDao quizAttemptDao) {
        this.groqClient = groqClient;
        this.quizAttemptDao = quizAttemptDao;
    }

    public static WeaknessReport analyzeAttempt(List<ReviewItem> items, Map<Integer, String> categoryNames,
                                                Optional<String> cachedAiAdvice) {
        if (items == null || items.isEmpty()) {
            return WeaknessReport.empty();
        }

        Map<QuestionSkillType, int[]> skillCounts = new EnumMap<>(QuestionSkillType.class);
        Map<String, TopicAccumulator> topicCounts = new LinkedHashMap<>();

        for (ReviewItem item : items) {
            McqQuestion q = item.question();
            QuestionSkillType skill = q.getSkillType();
            if (skill == null) {
                skill = QuestionClassifier.classifySkillType(q.getCategoryId(), q.getText(), q.getExplanation());
            }
            int[] sc = skillCounts.computeIfAbsent(skill, k -> new int[3]);
            sc[0]++;
            if (item.selectedOption() != null) {
                sc[1]++;
            }
            if (item.isCorrect()) {
                sc[2]++;
            }

            String topic = (q.getTopic() != null && !q.getTopic().isBlank())
                    ? q.getTopic().trim()
                    : QuestionClassifier.classifyTopic(q.getCategoryId(), q.getText(), q.getExplanation());
            String catName = (categoryNames != null)
                    ? categoryNames.getOrDefault(q.getCategoryId(), "Subject " + q.getCategoryId())
                    : ("Subject " + q.getCategoryId());
            String key = q.getCategoryId() + "|" + topic.toLowerCase();

            TopicAccumulator acc = topicCounts.computeIfAbsent(key, k -> new TopicAccumulator(q.getCategoryId(), catName, topic));
            acc.total++;
            if (item.selectedOption() != null) {
                acc.answered++;
            }
            if (item.isCorrect()) {
                acc.correct++;
            }
        }

        List<SkillPerformance> skills = new ArrayList<>();
        for (Map.Entry<QuestionSkillType, int[]> entry : skillCounts.entrySet()) {
            int[] c = entry.getValue();
            skills.add(new SkillPerformance(entry.getKey(), c[0], c[1], c[2]));
        }
        skills.sort(Comparator.comparingDouble(SkillPerformance::getOverallPercent)
                .thenComparing(Comparator.comparingInt(SkillPerformance::getIncorrectCount).reversed())
                .thenComparing(sp -> sp.skillType().name()));

        List<TopicPerformance> topics = new ArrayList<>();
        for (TopicAccumulator acc : topicCounts.values()) {
            topics.add(new TopicPerformance(acc.categoryId, acc.categoryName, acc.topic, acc.total, acc.answered, acc.correct));
        }
        topics.sort(Comparator.comparingDouble(TopicPerformance::getOverallPercent)
                .thenComparing(Comparator.comparingInt(TopicPerformance::getIncorrectCount).reversed())
                .thenComparing(TopicPerformance::topic));

        Optional<SkillPerformance> weakestSkill = findWeakestSkill(skills);
        Optional<TopicPerformance> weakestTopic = findWeakestTopic(topics);
        String advice = buildLocalAdvice(skills, topics, weakestSkill, weakestTopic, false);

        return new WeaknessReport(skills, topics, weakestSkill, weakestTopic, advice,
                cachedAiAdvice != null ? cachedAiAdvice : Optional.empty());
    }

    public static WeaknessReport analyzeOverall(List<SkillPerformance> skillPerf, List<TopicPerformance> topicPerf) {
        List<SkillPerformance> skills = (skillPerf != null) ? new ArrayList<>(skillPerf) : new ArrayList<>();
        skills.sort(Comparator.comparingDouble(SkillPerformance::getAccuracyPercent)
                .thenComparing(Comparator.comparingInt(SkillPerformance::getWrongAnsweredCount).reversed())
                .thenComparing(sp -> sp.skillType().name()));

        List<TopicPerformance> topics = (topicPerf != null) ? new ArrayList<>(topicPerf) : new ArrayList<>();
        topics.sort(Comparator.comparingDouble(TopicPerformance::getAccuracyPercent)
                .thenComparing(Comparator.comparingInt(TopicPerformance::getIncorrectCount).reversed())
                .thenComparing(TopicPerformance::topic));

        Optional<SkillPerformance> weakestSkill = findWeakestSkill(skills);
        Optional<TopicPerformance> weakestTopic = findWeakestTopic(topics);
        String advice = buildLocalAdvice(skills, topics, weakestSkill, weakestTopic, true);

        return new WeaknessReport(skills, topics, weakestSkill, weakestTopic, advice, Optional.empty());
    }

    private static Optional<SkillPerformance> findWeakestSkill(List<SkillPerformance> skills) {
        return skills.stream()
                .filter(sp -> sp.total() > 0 && sp.correct() < sp.total())
                .min(Comparator.comparingDouble(SkillPerformance::getAccuracyPercent)
                        .thenComparing(Comparator.comparingInt(SkillPerformance::getIncorrectCount).reversed()));
    }

    private static Optional<TopicPerformance> findWeakestTopic(List<TopicPerformance> topics) {
        return topics.stream()
                .filter(tp -> tp.total() > 0 && tp.correct() < tp.total())
                .min(Comparator.comparingDouble(TopicPerformance::getAccuracyPercent)
                        .thenComparing(Comparator.comparingInt(TopicPerformance::getIncorrectCount).reversed()));
    }

    private static String buildLocalAdvice(List<SkillPerformance> skills, List<TopicPerformance> topics,
                                          Optional<SkillPerformance> weakestSkill, Optional<TopicPerformance> weakestTopic,
                                          boolean overallMode) {
        if ((skills == null || skills.isEmpty()) && (topics == null || topics.isEmpty())) {
            return "Complete a quiz to unlock personalized topic and skill recommendations.";
        }

        if (weakestSkill.isEmpty() && weakestTopic.isEmpty()) {
            return overallMode
                    ? "Strong consistency across every topic and skill type so far. Step up to Hard difficulty or mix multiple subjects to keep stretching your range."
                    : "Clean sweep on this quiz! Every topic and skill type was answered accurately. Try Hard difficulty or combine multiple topics next.";
        }

        StringBuilder sb = new StringBuilder();
        if (weakestTopic.isPresent()) {
            TopicPerformance tp = weakestTopic.get();
            sb.append("Focus first on ").append(tp.topic())
                    .append(" (").append(tp.categoryName()).append(" — ")
                    .append(DisplayFormat.percent(tp.getAccuracyPercent())).append(", ")
                    .append(tp.correct()).append("/").append(tp.answered() > 0 ? tp.answered() : tp.total())
                    .append(" correct). ");
        }

        if (weakestSkill.isPresent()) {
            SkillPerformance sp = weakestSkill.get();
            sb.append("Your main gap is in ").append(sp.skillType().getDisplayName())
                    .append(" questions (").append(sp.correct()).append("/").append(sp.total()).append("). ");
            sb.append(adviceForSkill(sp.skillType()));
        }

        return sb.toString().trim();
    }

    private static String adviceForSkill(QuestionSkillType type) {
        return switch (type) {
            case CALCULATION -> "Write down the formula and convert units before plugging in numbers, then estimate magnitude to catch arithmetic slips.";
            case CODE_OUTPUT -> "Trace variable values, loop bounds, and edge cases line-by-line on paper before picking an output.";
            case PROBLEM_SOLVING -> "List the constraints explicitly, work through one concrete small case, and eliminate invalid scenarios step-by-step.";
            case CONCEPTUAL -> "Review core definitions and contrast pairs (when to use X vs Y) using the Answer Review explanations.";
        };
    }

    public String getOrGenerateAttemptAdvice(int attemptId, ResultData resultData) {
        Objects.requireNonNull(resultData, "ResultData cannot be null");

        WeaknessReport report = resultData.weaknessReport();
        if (report != null && report.cachedAiAdvice().isPresent()) {
            return report.cachedAiAdvice().get();
        }

        if (quizAttemptDao != null) {
            try {
                Optional<String> existing = quizAttemptDao.findAdvice(attemptId);
                if (existing.isPresent()) {
                    return existing.get();
                }
            } catch (DatabaseException e) {
                LOGGER.log(Level.WARNING, "Could not read cached advice for attempt " + attemptId, e);
            }
        }

        String fallback = (report != null && !report.fallbackAdvice().isBlank())
                ? report.fallbackAdvice()
                : "Review your missed questions to strengthen weak areas.";

        if (groqClient == null) {
            return fallback;
        }

        String userPrompt = buildAttemptPrompt(resultData);
        try {
            String raw = groqClient.complete(new AiPromptBuilder.PromptBundle(ATTEMPT_SYSTEM_PROMPT.trim(), userPrompt), 2);
            String formatted = parseAdviceJson(raw);
            if (formatted != null && !formatted.isBlank()) {
                if (quizAttemptDao != null) {
                    try {
                        quizAttemptDao.saveAdvice(attemptId, formatted);
                    } catch (DatabaseException e) {
                        LOGGER.log(Level.WARNING, "Failed to persist AI advice for attempt " + attemptId, e);
                    }
                }
                return formatted;
            }
        } catch (AiException e) {
            LOGGER.log(Level.INFO, "Using local weakness advice for attempt " + attemptId + ": " + e.getReason());
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Unexpected error generating AI advice", e);
        }

        return fallback;
    }

    public String generateOverallAdvice(AnalyticsData data) {
        Objects.requireNonNull(data, "AnalyticsData cannot be null");
        WeaknessReport report = data.weaknessReport();
        String fallback = (report != null && !report.fallbackAdvice().isBlank())
                ? report.fallbackAdvice()
                : "Complete more quizzes across subjects to generate detailed advice.";

        if (groqClient == null || data.overallStats().attemptsCount() == 0) {
            return fallback;
        }

        String userPrompt = buildOverallPrompt(data);
        try {
            String raw = groqClient.complete(new AiPromptBuilder.PromptBundle(OVERALL_SYSTEM_PROMPT.trim(), userPrompt), 2);
            String formatted = parseAdviceJson(raw);
            if (formatted != null && !formatted.isBlank()) {
                return formatted;
            }
        } catch (AiException e) {
            LOGGER.log(Level.INFO, "Using local overall study advice: " + e.getReason());
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Unexpected error generating overall AI advice", e);
        }

        return fallback;
    }

    private String buildAttemptPrompt(ResultData result) {
        StringBuilder sb = new StringBuilder();
        sb.append("Subjects: ").append(String.join(", ", result.summary().categoryNames())).append("\n");
        sb.append("Difficulty: ").append(result.summary().difficulty().name()).append("\n");
        sb.append("Score: ").append(DisplayFormat.percent(result.summary().scorePercent()))
                .append(" (").append(result.summary().correct()).append("/").append(result.summary().total())
                .append(" correct, ").append(result.notAnsweredCount()).append(" unanswered)\n");

        WeaknessReport report = result.weaknessReport();
        if (report != null) {
            sb.append("\nSkill Breakdown:\n");
            for (SkillPerformance sp : report.skillBreakdown()) {
                sb.append("- ").append(sp.skillType().getDisplayName())
                        .append(": ").append(sp.correct()).append("/").append(sp.total())
                        .append(" (").append(DisplayFormat.percent(sp.getOverallPercent())).append(")\n");
            }
            sb.append("\nTopic Breakdown (weakest first):\n");
            int limit = Math.min(8, report.topicBreakdown().size());
            for (int i = 0; i < limit; i++) {
                TopicPerformance tp = report.topicBreakdown().get(i);
                sb.append("- ").append(tp.topic()).append(" [").append(tp.categoryName()).append("]: ")
                        .append(tp.correct()).append("/").append(tp.total())
                        .append(" (").append(DisplayFormat.percent(tp.getOverallPercent())).append(")\n");
            }
        }
        return sb.toString().trim();
    }

    private String buildOverallPrompt(AnalyticsData data) {
        StringBuilder sb = new StringBuilder();
        sb.append("Completed Quizzes: ").append(data.overallStats().attemptsCount()).append("\n");
        sb.append("Questions Answered: ").append(data.overallStats().questionsAnswered()).append("\n");
        sb.append("Average Score: ").append(DisplayFormat.percent(data.overallStats().averageScore())).append("\n\n");

        WeaknessReport report = data.weaknessReport();
        if (report != null) {
            sb.append("Skill Accuracy:\n");
            for (SkillPerformance sp : report.skillBreakdown()) {
                sb.append("- ").append(sp.skillType().getDisplayName()).append(": ")
                        .append(DisplayFormat.percent(sp.getAccuracyPercent()))
                        .append(" (").append(sp.correct()).append("/").append(sp.answered()).append(" answered)\n");
            }
            sb.append("\nWeakest Topics:\n");
            int limit = Math.min(6, report.topicBreakdown().size());
            for (int i = 0; i < limit; i++) {
                TopicPerformance tp = report.topicBreakdown().get(i);
                sb.append("- ").append(tp.topic()).append(" [").append(tp.categoryName()).append("]: ")
                        .append(DisplayFormat.percent(tp.getAccuracyPercent()))
                        .append(" (").append(tp.correct()).append("/").append(tp.answered()).append(")\n");
            }
        }
        return sb.toString().trim();
    }

    private static String parseAdviceJson(String rawResponse) {
        String clean = AiQuestionParser.stripFences(rawResponse);
        if (clean.isBlank()) {
            return null;
        }
        JsonElement rootEl = JsonParser.parseString(clean);
        if (!rootEl.isJsonObject()) {
            return null;
        }
        JsonObject obj = rootEl.getAsJsonObject();
        StringBuilder out = new StringBuilder();
        if (obj.has("advice") && obj.get("advice").isJsonPrimitive()) {
            out.append(obj.get("advice").getAsString().trim());
        }
        if (obj.has("focusSteps") && obj.get("focusSteps").isJsonArray()) {
            JsonArray arr = obj.getAsJsonArray("focusSteps");
            for (JsonElement el : arr) {
                if (el.isJsonPrimitive()) {
                    String step = el.getAsString().trim();
                    if (!step.isEmpty()) {
                        if (out.length() > 0) {
                            out.append("\n");
                        }
                        out.append("• ").append(step);
                    }
                }
            }
        }
        return out.toString().trim();
    }

    public static Map<Integer, String> toCategoryNameMap(List<Category> categories) {
        Map<Integer, String> map = new LinkedHashMap<>();
        if (categories != null) {
            for (Category c : categories) {
                map.put(c.getId(), c.getName());
            }
        }
        return map;
    }

    private static final class TopicAccumulator {
        final int categoryId;
        final String categoryName;
        final String topic;
        int total;
        int answered;
        int correct;

        TopicAccumulator(int categoryId, String categoryName, String topic) {
            this.categoryId = categoryId;
            this.categoryName = categoryName;
            this.topic = topic;
        }
    }
}
