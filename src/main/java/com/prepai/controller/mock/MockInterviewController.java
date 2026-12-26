package com.prepai.controller.mock;

import com.prepai.config.AppConfig;
import com.prepai.config.AppContext;
import com.prepai.config.SubjectTopicCatalog;
import com.prepai.controller.BaseController;
import com.prepai.exception.AiException;
import com.prepai.exception.DatabaseException;
import com.prepai.model.Category;
import com.prepai.model.Difficulty;
import com.prepai.model.QuizSetup;
import com.prepai.service.QuizService.PreparedQuiz;
import com.prepai.util.DisplayFormat;
import com.prepai.util.Messages;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MockInterviewController extends BaseController {

    private static final Logger LOGGER = Logger.getLogger(MockInterviewController.class.getName());

    @FXML private Label titleLabel;
    @FXML private Label subtitleLabel;
    @FXML private GridPane subjectGrid;
    @FXML private Label selectedSubjectLabel;

    @FXML private VBox topicsSection;
    @FXML private Label topicsHintLabel;
    @FXML private FlowPane topicsFlowPane;
    @FXML private Label topicCountLabel;
    @FXML private HBox topicActionsBox;

    @FXML private VBox difficultyEasyCard;
    @FXML private VBox difficultyMediumCard;
    @FXML private VBox difficultyHardCard;

    @FXML private Button quickPick5;
    @FXML private Button quickPick10;
    @FXML private Button quickPick15;
    @FXML private Button quickPick20;
    @FXML private Label questionCountValueLabel;

    @FXML private Label receiptSubjectLabel;
    @FXML private Label receiptTopicsLabel;
    @FXML private Label receiptDifficultyLabel;
    @FXML private Label receiptQuestionsLabel;
    @FXML private Label receiptTimeLimitLabel;

    @FXML private VBox errorBanner;
    @FXML private Label errorMessageLabel;

    @FXML private Button generateButton;
    @FXML private Label hintLabel;

    private volatile boolean active = true;
    private boolean generating = false;

    private List<Category> categories = new ArrayList<>();
    private int selectedSubjectId = -1;
    private String selectedSubjectName = null;
    private final Set<String> selectedTopics = new LinkedHashSet<>();
    private Difficulty selectedDifficulty = Difficulty.MEDIUM;
    private int selectedCount = 10;

    private final Map<Integer, VBox> subjectTileNodes = new LinkedHashMap<>();
    private final Map<String, Button> topicButtonNodes = new LinkedHashMap<>();

    public void deactivate() {
        this.active = false;
    }

    @Override
    public void onInit() {
        this.active = true;
        AppContext context = appContext != null ? appContext : AppContext.getInstance();

        try {
            this.categories = context.getCategoryDao().findAll();
        } catch (DatabaseException e) {
            LOGGER.log(Level.SEVERE, "Failed to load categories", e);
            showError("Could not load subjects. Please try again.");
        }

        if (titleLabel != null) {
            titleLabel.setText(Messages.AI_QUIZ_TITLE);
        }
        if (subtitleLabel != null) {
            subtitleLabel.setText(Messages.AI_QUIZ_SUBTITLE);
        }

        buildSubjectGrid();
        applyPendingSetup(context);
        updateDifficultyUi();
        updateCountUi();
        updateTopicsSection();
        updateReceipt();
        setupKeyboardNavigation();
    }

    private void applyPendingSetup(AppContext context) {
        QuizSetup pending = context.getNavigationState().getPendingAiQuizSetup();
        if (pending == null) {
            return;
        }
        context.getNavigationState().setPendingAiQuizSetup(null);

        if (pending.difficulty() != null) {
            selectedDifficulty = pending.difficulty();
        }
        if (pending.questionCount() >= AppConfig.AI_MIN_QUESTIONS
                && pending.questionCount() <= AppConfig.AI_MAX_QUESTIONS) {
            int snapped = ((pending.questionCount() + 2) / 5) * 5;
            selectedCount = Math.max(AppConfig.AI_MIN_QUESTIONS, Math.min(AppConfig.AI_MAX_QUESTIONS, snapped));
        }
        if (pending.categoryIds() != null && !pending.categoryIds().isEmpty()) {
            int targetCatId = pending.categoryIds().iterator().next();
            for (Category cat : categories) {
                if (cat.getId() == targetCatId) {
                    selectSubject(cat.getId(), cat.getName());
                    break;
                }
            }
        }
        if (pending.topic() != null && selectedSubjectId > 0) {
            List<String> catalogTopics = SubjectTopicCatalog.getTopics(selectedSubjectId);
            String requested = pending.topic().trim();
            for (String ct : catalogTopics) {
                if (ct.equalsIgnoreCase(requested) || requested.toLowerCase().contains(ct.toLowerCase())) {
                    selectedTopics.add(ct);
                }
            }
        }
    }

    private void setupKeyboardNavigation() {
        if (difficultyEasyCard != null) {
            difficultyEasyCard.setOnKeyPressed(e -> {
                if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) {
                    onSelectEasy();
                    e.consume();
                }
            });
        }
        if (difficultyMediumCard != null) {
            difficultyMediumCard.setOnKeyPressed(e -> {
                if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) {
                    onSelectMedium();
                    e.consume();
                }
            });
        }
        if (difficultyHardCard != null) {
            difficultyHardCard.setOnKeyPressed(e -> {
                if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) {
                    onSelectHard();
                    e.consume();
                }
            });
        }
    }

    private void buildSubjectGrid() {
        if (subjectGrid == null) {
            return;
        }
        subjectGrid.getChildren().clear();
        subjectTileNodes.clear();

        for (int i = 0; i < categories.size(); i++) {
            Category cat = categories.get(i);
            int row = i / 2;
            int col = i % 2;

            VBox tile = createSubjectTile(cat);
            subjectGrid.add(tile, col, row);
            subjectTileNodes.put(cat.getId(), tile);
        }
    }

    private VBox createSubjectTile(Category cat) {
        VBox tile = new VBox();
        tile.getStyleClass().add("practice-tile");
        tile.setSpacing(6.0);
        tile.setPadding(new Insets(14.0, 16.0, 14.0, 16.0));

        Label nameLabel = new Label(cat.getName());
        nameLabel.getStyleClass().add("practice-tile-name");

        int topicCount = SubjectTopicCatalog.getTopics(cat.getId()).size();
        Label countLabel = new Label(topicCount + " TOPICS");
        countLabel.getStyleClass().addAll("label-mono-sm", "text-muted");

        tile.getChildren().addAll(nameLabel, countLabel);

        tile.setFocusTraversable(true);
        tile.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) {
                selectSubject(cat.getId(), cat.getName());
                e.consume();
            }
        });
        tile.setOnMouseClicked(e -> selectSubject(cat.getId(), cat.getName()));

        return tile;
    }

    private void selectSubject(int categoryId, String categoryName) {
        if (generating || selectedSubjectId == categoryId) {
            return;
        }

        selectedSubjectId = categoryId;
        selectedSubjectName = categoryName;
        selectedTopics.clear();

        for (Map.Entry<Integer, VBox> entry : subjectTileNodes.entrySet()) {
            VBox tile = entry.getValue();
            if (entry.getKey() == categoryId) {
                if (!tile.getStyleClass().contains("practice-tile-selected")) {
                    tile.getStyleClass().add("practice-tile-selected");
                }
            } else {
                tile.getStyleClass().remove("practice-tile-selected");
            }
        }

        if (selectedSubjectLabel != null) {
            selectedSubjectLabel.setText(categoryName);
        }

        updateTopicsSection();
        updateReceipt();
    }

    private void updateTopicsSection() {
        if (topicsFlowPane == null) {
            return;
        }
        topicsFlowPane.getChildren().clear();
        topicButtonNodes.clear();

        boolean hasSubject = selectedSubjectId > 0;

        if (topicsHintLabel != null) {
            topicsHintLabel.setText(hasSubject
                    ? "Pick one or more topics below, or leave empty to cover all topics."
                    : "Select a subject to see available topics.");
            topicsHintLabel.setVisible(true);
            topicsHintLabel.setManaged(true);
        }
        if (topicActionsBox != null) {
            topicActionsBox.setVisible(hasSubject);
            topicActionsBox.setManaged(hasSubject);
        }

        if (!hasSubject) {
            if (topicCountLabel != null) {
                topicCountLabel.setText("");
            }
            return;
        }

        List<String> topics = SubjectTopicCatalog.getTopics(selectedSubjectId);
        for (String topic : topics) {
            Button chip = new Button(topic);
            chip.getStyleClass().add("topic-chip");
            if (selectedTopics.contains(topic)) {
                if (!chip.getStyleClass().contains("topic-chip-selected")) {
                    chip.getStyleClass().add("topic-chip-selected");
                }
            }
            chip.setOnAction(e -> toggleTopic(topic));
            topicsFlowPane.getChildren().add(chip);
            topicButtonNodes.put(topic, chip);
        }

        updateTopicCountLabel();
    }

    private void toggleTopic(String topic) {
        if (generating) {
            return;
        }
        if (selectedTopics.contains(topic)) {
            selectedTopics.remove(topic);
        } else {
            selectedTopics.add(topic);
        }
        updateTopicChipStyle(topic);
        updateTopicCountLabel();
        updateReceipt();
    }

    private void updateTopicChipStyle(String topic) {
        Button chip = topicButtonNodes.get(topic);
        if (chip == null) {
            return;
        }
        if (selectedTopics.contains(topic)) {
            if (!chip.getStyleClass().contains("topic-chip-selected")) {
                chip.getStyleClass().add("topic-chip-selected");
            }
        } else {
            chip.getStyleClass().remove("topic-chip-selected");
        }
    }

    private void updateTopicCountLabel() {
        if (topicCountLabel == null) {
            return;
        }
        if (selectedTopics.isEmpty()) {
            topicCountLabel.setText("");
        } else {
            topicCountLabel.setText(selectedTopics.size() + " SELECTED");
        }
    }

    @FXML
    private void onSelectAllTopicsClick() {
        if (generating || selectedSubjectId < 0) {
            return;
        }
        List<String> allTopics = SubjectTopicCatalog.getTopics(selectedSubjectId);
        selectedTopics.addAll(allTopics);
        for (String topic : allTopics) {
            updateTopicChipStyle(topic);
        }
        updateTopicCountLabel();
        updateReceipt();
    }

    @FXML
    private void onClearTopicsClick() {
        if (generating) {
            return;
        }
        List<String> cleared = new ArrayList<>(selectedTopics);
        selectedTopics.clear();
        for (String topic : cleared) {
            updateTopicChipStyle(topic);
        }
        updateTopicCountLabel();
        updateReceipt();
    }

    @FXML
    private void onSelectEasy() {
        if (generating) {
            return;
        }
        selectedDifficulty = Difficulty.EASY;
        updateDifficultyUi();
        updateReceipt();
    }

    @FXML
    private void onSelectMedium() {
        if (generating) {
            return;
        }
        selectedDifficulty = Difficulty.MEDIUM;
        updateDifficultyUi();
        updateReceipt();
    }

    @FXML
    private void onSelectHard() {
        if (generating) {
            return;
        }
        selectedDifficulty = Difficulty.HARD;
        updateDifficultyUi();
        updateReceipt();
    }

    private void updateDifficultyUi() {
        setCardActive(difficultyEasyCard, selectedDifficulty == Difficulty.EASY);
        setCardActive(difficultyMediumCard, selectedDifficulty == Difficulty.MEDIUM);
        setCardActive(difficultyHardCard, selectedDifficulty == Difficulty.HARD);
    }

    private void setCardActive(VBox card, boolean active) {
        if (card == null) {
            return;
        }
        if (active) {
            if (!card.getStyleClass().contains("difficulty-card-selected")) {
                card.getStyleClass().add("difficulty-card-selected");
            }
        } else {
            card.getStyleClass().remove("difficulty-card-selected");
        }
    }

    @FXML
    private void onQuickPick5() {
        if (generating) return;
        selectedCount = 5;
        updateCountUi();
        updateReceipt();
    }

    @FXML
    private void onQuickPick10() {
        if (generating) return;
        selectedCount = 10;
        updateCountUi();
        updateReceipt();
    }

    @FXML
    private void onQuickPick15() {
        if (generating) return;
        selectedCount = 15;
        updateCountUi();
        updateReceipt();
    }

    @FXML
    private void onQuickPick20() {
        if (generating) return;
        selectedCount = 20;
        updateCountUi();
        updateReceipt();
    }

    @FXML
    private void onIncrementQuestions() {
        if (!generating && selectedCount < AppConfig.AI_MAX_QUESTIONS) {
            selectedCount += 5;
            updateCountUi();
            updateReceipt();
        }
    }

    @FXML
    private void onDecrementQuestions() {
        if (!generating && selectedCount > AppConfig.AI_MIN_QUESTIONS) {
            selectedCount -= 5;
            updateCountUi();
            updateReceipt();
        }
    }

    private void updateCountUi() {
        if (questionCountValueLabel != null) {
            questionCountValueLabel.setText(String.valueOf(selectedCount));
        }
        setQuickPickActive(quickPick5, selectedCount == 5);
        setQuickPickActive(quickPick10, selectedCount == 10);
        setQuickPickActive(quickPick15, selectedCount == 15);
        setQuickPickActive(quickPick20, selectedCount == 20);
    }

    private void setQuickPickActive(Button btn, boolean active) {
        if (btn == null) {
            return;
        }
        if (active) {
            if (!btn.getStyleClass().contains("quick-pick-btn-selected")) {
                btn.getStyleClass().add("quick-pick-btn-selected");
            }
        } else {
            btn.getStyleClass().remove("quick-pick-btn-selected");
        }
    }

    private void updateReceipt() {
        if (receiptSubjectLabel != null) {
            receiptSubjectLabel.setText(selectedSubjectName != null ? selectedSubjectName : "None");
        }

        if (receiptTopicsLabel != null) {
            if (selectedSubjectId < 0) {
                receiptTopicsLabel.setText("—");
            } else if (selectedTopics.isEmpty()) {
                receiptTopicsLabel.setText("All topics");
            } else {
                List<String> allTopics = SubjectTopicCatalog.getTopics(selectedSubjectId);
                if (selectedTopics.size() == allTopics.size()) {
                    receiptTopicsLabel.setText("All topics");
                } else if (selectedTopics.size() <= 2) {
                    receiptTopicsLabel.setText(String.join(", ", selectedTopics));
                } else {
                    List<String> list = new ArrayList<>(selectedTopics);
                    receiptTopicsLabel.setText(list.get(0) + ", " + list.get(1)
                            + " +" + (selectedTopics.size() - 2));
                }
            }
        }

        if (receiptDifficultyLabel != null) {
            receiptDifficultyLabel.setText(selectedDifficulty.name());
        }

        if (receiptQuestionsLabel != null) {
            receiptQuestionsLabel.setText(String.valueOf(selectedCount));
        }

        if (receiptTimeLimitLabel != null) {
            receiptTimeLimitLabel.setText(DisplayFormat.timeLimit(selectedCount));
        }

        boolean canGenerate = selectedSubjectId > 0 && !generating;
        if (generateButton != null) {
            generateButton.setDisable(!canGenerate);
        }
        if (hintLabel != null) {
            hintLabel.setVisible(selectedSubjectId <= 0);
        }
    }

    @FXML
    private void onGenerateQuizClick() {
        if (selectedSubjectId < 0 || generating) {
            return;
        }

        generating = true;
        hideError();
        if (generateButton != null) {
            generateButton.setDisable(true);
            generateButton.setText(Messages.AI_QUIZ_GENERATING);
        }

        List<String> topicsForPrompt = new ArrayList<>();
        if (!selectedTopics.isEmpty()) {
            List<String> allTopics = SubjectTopicCatalog.getTopics(selectedSubjectId);
            if (selectedTopics.size() < allTopics.size()) {
                topicsForPrompt.addAll(selectedTopics);
            }
        }

        final List<String> finalTopics = List.copyOf(topicsForPrompt);
        AppContext context = appContext != null ? appContext : AppContext.getInstance();

        Task<PreparedQuiz> generateTask = new Task<>() {
            @Override
            protected PreparedQuiz call() throws Exception {
                return context.getAiQuizService().generateForTopics(
                        selectedSubjectId, finalTopics, selectedDifficulty, selectedCount
                );
            }
        };

        generateTask.setOnSucceeded(e -> {
            generating = false;
            if (!active) {
                return;
            }
            if (generateButton != null) {
                generateButton.setDisable(false);
                generateButton.setText(Messages.AI_QUIZ_GENERATE_BUTTON);
            }
            PreparedQuiz prepared = generateTask.getValue();
            if (navigator != null) {
                navigator.startActiveQuiz(prepared.session());
            }
        });

        generateTask.setOnFailed(e -> {
            generating = false;
            if (!active) {
                return;
            }
            if (generateButton != null) {
                generateButton.setDisable(false);
                generateButton.setText(Messages.AI_QUIZ_GENERATE_BUTTON);
            }
            Throwable ex = generateTask.getException();
            LOGGER.log(Level.SEVERE, "Failed to generate AI quiz", ex);
            if (ex instanceof AiException aiEx) {
                showError(aiEx.getUserMessage());
            } else {
                showError("Could not generate quiz. Please try again.");
            }
        });

        context.getAppExecutor().execute(generateTask);
    }

    private void showError(String message) {
        if (errorBanner != null && errorMessageLabel != null) {
            errorMessageLabel.setText(message);
            errorBanner.setVisible(true);
            errorBanner.setManaged(true);
        }
    }

    private void hideError() {
        if (errorBanner != null) {
            errorBanner.setVisible(false);
            errorBanner.setManaged(false);
        }
    }
}
