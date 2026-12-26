package com.prepai.service;

import com.prepai.ai.AiPromptBuilder;
import com.prepai.ai.AiQuestionParser;
import com.prepai.ai.GroqClient;
import com.prepai.config.AppConfig;
import com.prepai.dao.CategoryDao;
import com.prepai.dao.QuestionDao;
import com.prepai.exception.AiException;
import com.prepai.exception.DatabaseException;
import com.prepai.exception.ValidationException;
import com.prepai.model.Category;
import com.prepai.model.Difficulty;
import com.prepai.model.McqQuestion;
import com.prepai.model.QuizSession;
import com.prepai.model.QuizSetup;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

public class AiQuizService {

    private final QuestionDao questionDao;
    private final CategoryDao categoryDao;
    private final GroqClient groqClient;
    private final Random random = new Random();

    public AiQuizService(QuestionDao questionDao, CategoryDao categoryDao, GroqClient groqClient) {
        this.questionDao = Objects.requireNonNull(questionDao, "QuestionDao cannot be null");
        this.categoryDao = Objects.requireNonNull(categoryDao, "CategoryDao cannot be null");
        this.groqClient = Objects.requireNonNull(groqClient, "GroqClient cannot be null");
    }

    public QuizService.PreparedQuiz generateForTopics(int subjectId, List<String> topics, Difficulty difficulty, int count)
            throws AiException, DatabaseException, ValidationException {
        Objects.requireNonNull(difficulty, "Difficulty cannot be null");

        if (count < AppConfig.AI_MIN_QUESTIONS || count > AppConfig.AI_MAX_QUESTIONS) {
            throw new ValidationException("Question count must be between "
                    + AppConfig.AI_MIN_QUESTIONS + " and " + AppConfig.AI_MAX_QUESTIONS);
        }

        List<String> cleanList = new ArrayList<>();
        if (topics != null) {
            for (String t : topics) {
                String sanitized = AiPromptBuilder.sanitizeTopic(t);
                if (sanitized != null && !cleanList.contains(sanitized)) {
                    cleanList.add(sanitized);
                }
            }
        }

        String subjectName = resolveSubjectName(subjectId);
        AiPromptBuilder.PromptBundle prompt = AiPromptBuilder.buildPromptForTopics(subjectName, cleanList, difficulty, count);
        String topicSummary = summarizeTopics(cleanList);
        return executeGeneration(subjectId, difficulty, count, topicSummary, prompt);
    }

    private String resolveSubjectName(int subjectId) throws DatabaseException, ValidationException {
        Optional<Category> categoryOpt = categoryDao.findAll().stream()
                .filter(c -> c.getId() == subjectId)
                .findFirst();
        if (categoryOpt.isEmpty()) {
            throw new ValidationException("Subject not found for id: " + subjectId);
        }
        return categoryOpt.get().getName();
    }

    private QuizService.PreparedQuiz executeGeneration(int subjectId, Difficulty difficulty, int count,
                                                       String topicSummary, AiPromptBuilder.PromptBundle prompt)
            throws AiException, DatabaseException {
        String rawResponse = groqClient.complete(prompt, count);
        List<McqQuestion> parsed = AiQuestionParser.parse(subjectId, difficulty, topicSummary, rawResponse, random);

        List<McqQuestion> stored = questionDao.insertAiQuestions(subjectId, difficulty, parsed);
        int actualCount = stored.size();
        int timeLimitSeconds = actualCount * AppConfig.getSecondsPerQuestion();

        QuizSetup setup = new QuizSetup(Set.of(subjectId), difficulty, actualCount, topicSummary, true);
        QuizSession session = new QuizSession(stored, setup, timeLimitSeconds);

        return new QuizService.PreparedQuiz(session);
    }

    private static String summarizeTopics(List<String> topics) {
        if (topics == null || topics.isEmpty()) {
            return null;
        }
        String joined = String.join(", ", topics);
        if (joined.length() <= 120) {
            return joined;
        }
        if (topics.size() <= 2) {
            return joined.substring(0, 120).trim();
        }
        return topics.get(0) + ", " + topics.get(1) + " +" + (topics.size() - 2) + " more";
    }
}
