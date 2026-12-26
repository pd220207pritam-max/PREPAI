package com.prepai.model;

public class NavigationState {

    private QuizSetup pendingQuizSetup;
    private QuizSetup pendingAiQuizSetup;

    public NavigationState() {
    }

    public QuizSetup getPendingQuizSetup() {
        return pendingQuizSetup;
    }

    public void setPendingQuizSetup(QuizSetup pendingQuizSetup) {
        this.pendingQuizSetup = pendingQuizSetup;
    }

    public QuizSetup getPendingAiQuizSetup() {
        return pendingAiQuizSetup;
    }

    public void setPendingAiQuizSetup(QuizSetup pendingAiQuizSetup) {
        this.pendingAiQuizSetup = pendingAiQuizSetup;
    }

    public void reset() {
        this.pendingQuizSetup = null;
        this.pendingAiQuizSetup = null;
    }
}
