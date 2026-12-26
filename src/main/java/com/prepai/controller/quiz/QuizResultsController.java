package com.prepai.controller.quiz;

import com.prepai.config.AppContext;
import com.prepai.controller.BaseController;
import com.prepai.controller.shell.AppShellController;
import com.prepai.exception.DatabaseException;
import com.prepai.model.Difficulty;
import com.prepai.model.PositionResult;
import com.prepai.model.QuestionResultStatus;
import com.prepai.model.QuizSetup;
import com.prepai.model.ResultData;
import com.prepai.model.ReviewFilter;
import com.prepai.model.SkillPerformance;
import com.prepai.model.TopicPerformance;
import com.prepai.model.User;
import com.prepai.model.WeaknessReport;
import com.prepai.util.AsyncLoader;
import com.prepai.util.DisplayFormat;
import com.prepai.util.Messages;
import com.prepai.util.ScoreComparison;
import com.prepai.util.TimeUtil;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public class QuizResultsController extends BaseController {

    private static final Logger LOGGER = Logger.getLogger(QuizResultsController.class.getName());

    @FXML private VBox loadingPane;
    @FXML private Label loadingTextLabel;
    @FXML private VBox errorPane;
    @FXML private Label errorTextLabel;
    @FXML private Button retryButton;
    @FXML private VBox contentPane;

    @FXML private Label metaLabel;
    @FXML private Label yourScoreLabel;
    @FXML private Label scoreLabel;

    @FXML private Label correctTitleLabel;
    @FXML private Label correctCountLabel;

    @FXML private Label incorrectTitleLabel;
    @FXML private Label incorrectCountLabel;
    @FXML private Label notAnsweredLabel;

    @FXML private Label timeTakenTitleLabel;
    @FXML private Label timeTakenLabel;
    @FXML private Label timeAllowedLabel;

    @FXML private Label autoSubmittedLabel;
    @FXML private Label comparisonLabel;

    @FXML private Label legendCorrectLabel;
    @FXML private Label legendIncorrectLabel;
    @FXML private Label legendUnansweredLabel;

    @FXML private FlowPane squaresPane;

    @FXML private VBox insightsCard;
    @FXML private Label insightsTitleLabel;
    @FXML private VBox skillBreakdownBox;
    @FXML private VBox topicBreakdownBox;
    @FXML private VBox adviceCalloutBox;
    @FXML private Label adviceTagLabel;
    @FXML private Label adviceStatusLabel;
    @FXML private Label adviceBodyLabel;

    @FXML private Button reviewButton;
    @FXML private Button startAnotherButton;
    @FXML private Button backToDashboardButton;

    private AppShellController appShellController;
    private AsyncLoader asyncLoader;
    private int attemptId;
    private ResultData currentData;
    private boolean active = true;

    @FXML
    public void initialize() {
        if (loadingTextLabel != null) {
            loadingTextLabel.setText(Messages.LOADING_RESULTS);
        }
        if (errorTextLabel != null) {
            errorTextLabel.setText(Messages.DATA_LOAD_ERROR);
        }
        if (retryButton != null) {
            retryButton.setText(Messages.TRY_AGAIN);
        }
        if (yourScoreLabel != null) {
            yourScoreLabel.setText(Messages.YOUR_SCORE);
        }
        if (correctTitleLabel != null) {
            correctTitleLabel.setText(Messages.CORRECT);
        }
        if (incorrectTitleLabel != null) {
            incorrectTitleLabel.setText(Messages.INCORRECT);
        }
        if (timeTakenTitleLabel != null) {
            timeTakenTitleLabel.setText(Messages.TIME_TAKEN);
        }
        if (legendCorrectLabel != null) {
            legendCorrectLabel.setText(Messages.STATUS_CORRECT);
        }
        if (legendIncorrectLabel != null) {
            legendIncorrectLabel.setText(Messages.STATUS_INCORRECT);
        }
        if (legendUnansweredLabel != null) {
            legendUnansweredLabel.setText(Messages.STATUS_NOT_ANSWERED);
        }
        if (reviewButton != null) {
            reviewButton.setText(Messages.REVIEW_ANSWERS);
        }
        if (startAnotherButton != null) {
            startAnotherButton.setText(Messages.START_ANOTHER_QUIZ);
        }
        if (backToDashboardButton != null) {
            backToDashboardButton.setText(Messages.BACK_TO_DASHBOARD);
        }
    }

    public void setAppShellController(AppShellController appShellController) {
        this.appShellController = appShellController;
    }

    public void deactivate() {
        this.active = false;
    }

    public void onInit(int attemptId) {
        this.attemptId = attemptId;
        AppContext context = appContext != null ? appContext : AppContext.getInstance();
        this.asyncLoader = new AsyncLoader(context.getAppExecutor(), loadingPane, errorPane, contentPane, () -> active);
        loadData();
    }

    @FXML
    private void onRetryClick() {
        loadData();
    }

    private void loadData() {
        AppContext context = appContext != null ? appContext : AppContext.getInstance();
        User user = context.getSessionManager().getCurrentUser();
        int userId = (user != null) ? user.getId() : 1;

        asyncLoader.load(() -> context.getAttemptService().loadResult(userId, attemptId), this::populateData);
    }

private void populateData(ResultData data) {
        this.currentData = data;
        if (data == null) {
            return;
        }

        if (metaLabel != null) {
            metaLabel.setText(formatMetaLine(data.summary().categoryNames(), data.summary().difficulty(), data.summary().submittedAt()));
        }

        if (scoreLabel != null) {
            scoreLabel.setText(DisplayFormat.percent(data.summary().scorePercent()));
        }

        if (correctCountLabel != null) {
            correctCountLabel.setText(String.valueOf(data.summary().correct()));
        }

        int incorrectTotal = data.summary().total() - data.summary().correct();
        if (incorrectCountLabel != null) {
            incorrectCountLabel.setText(String.valueOf(incorrectTotal));
        }

        if (notAnsweredLabel != null) {
            if (data.notAnsweredCount() > 0) {
                notAnsweredLabel.setText(String.format(Messages.NOT_ANSWERED_COUNT, data.notAnsweredCount()));
                notAnsweredLabel.setVisible(true);
                notAnsweredLabel.setManaged(true);
            } else {
                notAnsweredLabel.setVisible(false);
                notAnsweredLabel.setManaged(false);
            }
        }

        if (timeTakenLabel != null) {
            timeTakenLabel.setText(DisplayFormat.duration(data.summary().timeTaken()));
        }

        if (timeAllowedLabel != null) {
            String allowedStr = DisplayFormat.formatMmSs(data.timeLimitSeconds());
            timeAllowedLabel.setText(String.format(Messages.OF_TIME_ALLOWED, allowedStr));
        }

        if (autoSubmittedLabel != null) {
            if (data.summary().autoSubmitted()) {
                autoSubmittedLabel.setText(Messages.SUBMITTED_AUTOMATICALLY);
                autoSubmittedLabel.setVisible(true);
                autoSubmittedLabel.setManaged(true);
            } else {
                autoSubmittedLabel.setVisible(false);
                autoSubmittedLabel.setManaged(false);
            }
        }

        if (comparisonLabel != null) {
            Optional<String> cmp = ScoreComparison.compare(data.summary().scorePercent(), data.priorAverage());
            if (cmp.isPresent()) {
                comparisonLabel.setText(cmp.get());
                comparisonLabel.setVisible(true);
                comparisonLabel.setManaged(true);
            } else {
                comparisonLabel.setVisible(false);
                comparisonLabel.setManaged(false);
            }
        }

        populateSquares(data.questionStatuses());
        populateInsights(data);
    }

    private void populateInsights(ResultData data) {
        if (insightsCard == null) {
            return;
        }
        WeaknessReport report = data.weaknessReport();
        if (report == null || (report.skillBreakdown().isEmpty() && report.topicBreakdown().isEmpty())) {
            insightsCard.setVisible(false);
            insightsCard.setManaged(false);
            return;
        }

        insightsCard.setVisible(true);
        insightsCard.setManaged(true);

        if (skillBreakdownBox != null) {
            skillBreakdownBox.getChildren().clear();
            int weakestIdx = -1;
            if (report.weakestSkill().isPresent()) {
                for (int i = 0; i < report.skillBreakdown().size(); i++) {
                    if (report.skillBreakdown().get(i).skillType() == report.weakestSkill().get().skillType()) {
                        weakestIdx = i;
                        break;
                    }
                }
            }
            for (int i = 0; i < report.skillBreakdown().size(); i++) {
                SkillPerformance sp = report.skillBreakdown().get(i);
                boolean isWeakest = (i == weakestIdx);
                VBox row = new VBox(5.0);

                HBox top = new HBox(8.0);
                top.setAlignment(Pos.CENTER_LEFT);
                Label nameLbl = new Label(sp.skillType().getDisplayName());
                nameLbl.getStyleClass().add("body-md");
                top.getChildren().add(nameLbl);

                if (isWeakest) {
                    Label weakPill = new Label("NEEDS WORK");
                    weakPill.getStyleClass().addAll("pill-tag", "tag-needs-work");
                    top.getChildren().add(weakPill);
                }

                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.ALWAYS);
                top.getChildren().add(spacer);

                Label statLbl = new Label(DisplayFormat.percent(sp.getOverallPercent())
                        + "  " + sp.correct() + "/" + sp.total());
                statLbl.getStyleClass().add("label-mono-sm");
                top.getChildren().add(statLbl);

                StackPane track = new StackPane();
                track.getStyleClass().add("analytics-subject-bar-track");
                track.setMinHeight(6.0);
                track.setPrefHeight(6.0);
                track.setMaxHeight(6.0);
                track.setAlignment(Pos.CENTER_LEFT);

                Region bar = new Region();
                bar.setMinHeight(6.0);
                bar.setPrefHeight(6.0);
                bar.setMaxHeight(6.0);
                if (isWeakest) {
                    bar.getStyleClass().add("analytics-subject-bar-vermilion");
                } else if (sp.correct() == sp.total()) {
                    bar.getStyleClass().add("analytics-subject-bar-lime");
                } else {
                    bar.getStyleClass().add("analytics-subject-bar-ink");
                }
                double fraction = Math.min(1.0, Math.max(0.0, sp.getOverallPercent() / 100.0));
                bar.prefWidthProperty().bind(track.widthProperty().multiply(fraction));
                track.getChildren().add(bar);

                row.getChildren().addAll(top, track);
                skillBreakdownBox.getChildren().add(row);
            }
        }

        if (topicBreakdownBox != null) {
            topicBreakdownBox.getChildren().clear();
            for (TopicPerformance tp : report.topicBreakdown()) {
                HBox row = new HBox(10.0);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("hairline-row");

                Label topicLbl = new Label(tp.topic());
                topicLbl.getStyleClass().add("body-sm");
                topicLbl.setWrapText(true);
                HBox.setHgrow(topicLbl, Priority.ALWAYS);

                Label statLbl = new Label(DisplayFormat.percent(tp.getOverallPercent())
                        + " (" + tp.correct() + "/" + tp.total() + ")");
                statLbl.getStyleClass().add("label-mono-sm");
                if (tp.correct() < tp.total()) {
                    statLbl.getStyleClass().add("text-vermilion");
                }

                row.getChildren().addAll(topicLbl, statLbl);

                if (tp.correct() < tp.total()) {
                    Button practiceBtn = new Button("Practice →");
                    practiceBtn.getStyleClass().add("btn-link");
                    practiceBtn.setOnAction(e -> {
                        AppContext context = appContext != null ? appContext : AppContext.getInstance();
                        QuizSetup aiSetup = new QuizSetup(
                                java.util.Set.of(tp.categoryId()),
                                data.summary().difficulty(),
                                10,
                                tp.topic(),
                                true
                        );
                        context.getNavigationState().setPendingAiQuizSetup(aiSetup);
                        if (appShellController != null) {
                            appShellController.showMockInterview();
                        }
                    });
                    row.getChildren().add(practiceBtn);
                }

                topicBreakdownBox.getChildren().add(row);
            }
        }

        if (adviceTagLabel != null) {
            adviceTagLabel.getStyleClass().removeAll("tag-strongest", "tag-needs-work");
            adviceTagLabel.getStyleClass().add(report.weakestSkill().isEmpty() && report.weakestTopic().isEmpty()
                    ? "tag-strongest" : "tag-needs-work");
        }

        if (report.cachedAiAdvice().isPresent()) {
            if (adviceStatusLabel != null) {
                adviceStatusLabel.setText("AI study advice");
            }
            if (adviceBodyLabel != null) {
                adviceBodyLabel.setText(report.cachedAiAdvice().get());
            }
            return;
        }

        if (adviceBodyLabel != null) {
            adviceBodyLabel.setText(report.fallbackAdvice());
        }

        AppContext context = appContext != null ? appContext : AppContext.getInstance();
        if (context.getGroqConfig() != null && context.getGroqConfig().isConfigured()
                && context.getWeaknessAdviceService() != null) {
            if (adviceStatusLabel != null) {
                adviceStatusLabel.setText("Generating AI advice…");
            }
            final int targetAttemptId = attemptId;
            context.getAppExecutor().execute(() -> {
                String generated = context.getWeaknessAdviceService().getOrGenerateAttemptAdvice(targetAttemptId, data);
                Platform.runLater(() -> {
                    if (!active) {
                        return;
                    }
                    if (adviceBodyLabel != null && generated != null && !generated.isBlank()) {
                        adviceBodyLabel.setText(generated);
                    }
                    if (adviceStatusLabel != null) {
                        adviceStatusLabel.setText("Personalized study advice");
                    }
                });
            });
        } else if (adviceStatusLabel != null) {
            adviceStatusLabel.setText("Diagnostic summary");
        }
    }

    private void populateSquares(List<PositionResult> statuses) {
        if (squaresPane == null || statuses == null) {
            return;
        }
        squaresPane.getChildren().clear();

        for (PositionResult pos : statuses) {
            StackPane square = new StackPane();
            square.getStyleClass().add("results-square");

            String statusWord;
            if (pos.status() == QuestionResultStatus.CORRECT) {
                square.getStyleClass().add("results-square-correct");
                statusWord = Messages.STATUS_CORRECT;
            } else if (pos.status() == QuestionResultStatus.NOT_ANSWERED) {
                square.getStyleClass().add("results-square-unanswered");
                statusWord = Messages.STATUS_NOT_ANSWERED;
            } else {
                square.getStyleClass().add("results-square-incorrect");
                statusWord = Messages.STATUS_INCORRECT;
            }

            Label numLabel = new Label(String.valueOf(pos.position()));
            numLabel.getStyleClass().add("results-square-label");
            square.getChildren().add(numLabel);

            String tooltipText = String.format(Messages.QUESTION_TOOLTIP, pos.position(), statusWord);
            Tooltip.install(square, new Tooltip(tooltipText));

            square.setFocusTraversable(true);
            square.setOnKeyPressed(e -> {
                if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) {
                    if (appShellController != null) {
                        appShellController.showReview(attemptId, pos.position(), ReviewFilter.ALL);
                    }
                    e.consume();
                }
            });
            square.setOnMouseClicked(e -> {
                if (appShellController != null) {
                    appShellController.showReview(attemptId, pos.position(), ReviewFilter.ALL);
                }
            });

            squaresPane.getChildren().add(square);
        }
    }

    private String formatMetaLine(List<String> categoryNames, Difficulty difficulty, String submittedAt) {
        String cats;
        if (categoryNames == null || categoryNames.isEmpty()) {
            cats = "";
        } else if (categoryNames.size() == 1) {
            cats = categoryNames.get(0);
        } else if (categoryNames.size() == 2) {
            cats = categoryNames.get(0) + ", " + categoryNames.get(1);
        } else {
            cats = categoryNames.get(0) + ", " + categoryNames.get(1) + " (+" + (categoryNames.size() - 2) + ")";
        }

        String diff = (difficulty != null) ? difficulty.name() : "";
        String dateStr = TimeUtil.formatDateShort(submittedAt);
        return cats + " · " + diff + " · " + dateStr;
    }

    @FXML
    private void onReviewAnswersClick() {
        if (appShellController != null) {
            appShellController.showReview(attemptId, 1, ReviewFilter.ALL);
        }
    }

    @FXML
    private void onStartAnotherQuizClick() {
        if (currentData == null) {
            return;
        }
        AppContext context = appContext != null ? appContext : AppContext.getInstance();
        try {
            Set<Integer> catIds = context.getQuizAttemptDao().findCategoryIdsByAttemptId(attemptId);
            boolean aiAttempt = context.getQuizAttemptDao().isAiAttempt(attemptId);
            QuizSetup setup = new QuizSetup(catIds, currentData.summary().difficulty(), currentData.summary().total(), null, aiAttempt);
            if (appShellController != null) {
                if (aiAttempt) {
                    context.getNavigationState().setPendingAiQuizSetup(setup);
                    appShellController.showMockInterview();
                } else {
                    context.getNavigationState().setPendingQuizSetup(setup);
                    appShellController.showPractice();
                }
            }
        } catch (DatabaseException e) {
            LOGGER.log(Level.SEVERE, "Failed to load attempt categories for retrying quiz", e);
        }
    }

    @FXML
    private void onBackToDashboardClick() {
        if (appShellController != null) {
            appShellController.showDashboard();
        }
    }
}
