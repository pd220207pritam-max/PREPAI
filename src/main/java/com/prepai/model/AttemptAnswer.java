package com.prepai.model;

public class AttemptAnswer {

    private final int questionId;
    private final int position;
    private final AnswerOption selectedOption;
    private final boolean isCorrect;

    public AttemptAnswer(int questionId, int position,
                         AnswerOption selectedOption, boolean isCorrect) {
        if (position <= 0) {
            throw new IllegalArgumentException("Position must be positive");
        }
        if (selectedOption == null && isCorrect) {
            throw new IllegalArgumentException("Unanswered question cannot be marked correct");
        }
        this.questionId = questionId;
        this.position = position;
        this.selectedOption = selectedOption;
        this.isCorrect = isCorrect;
    }

    public int getQuestionId() {
        return questionId;
    }

    public int getPosition() {
        return position;
    }

    public AnswerOption getSelectedOption() {
        return selectedOption;
    }

    public boolean isCorrect() {
        return isCorrect;
    }
}
