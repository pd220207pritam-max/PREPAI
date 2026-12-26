package com.prepai.dao;

import com.prepai.exception.DatabaseException;
import com.prepai.model.Difficulty;
import com.prepai.model.McqQuestion;

import java.util.List;
import java.util.Set;

public interface QuestionDao {

    List<McqQuestion> findByCategoriesAndDifficulty(Set<Integer> categoryIds, Difficulty difficulty)
            throws DatabaseException;

    List<McqQuestion> insertAiQuestions(int subjectId, Difficulty difficulty, List<McqQuestion> questions)
            throws DatabaseException;

    int deleteUnreferencedAiQuestions() throws DatabaseException;
}
