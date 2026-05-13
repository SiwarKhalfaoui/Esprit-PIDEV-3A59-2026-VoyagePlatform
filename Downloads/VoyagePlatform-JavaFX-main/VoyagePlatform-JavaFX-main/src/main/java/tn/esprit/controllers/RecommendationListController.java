package tn.esprit.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import tn.esprit.entities.RecommendationFeedback;
import tn.esprit.entities.Recommendation;
import tn.esprit.services.BadWordService;
import tn.esprit.services.RecommendationFeedbackService;
import tn.esprit.services.RecommendationService;

import java.util.List;
import java.util.Optional;

public class RecommendationListController {

    private Integer currentFeedbackUserId;

    @FXML private FlowPane container;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> scoreFilter;

    private final RecommendationService recommendationService = new RecommendationService();
    private final RecommendationFeedbackService recommendationFeedbackService = new RecommendationFeedbackService();
    private final BadWordService badWordService = new BadWordService();
    private List<Recommendation> allRecommendations;

    @FXML
    public void initialize() {
        currentFeedbackUserId = recommendationFeedbackService.getFirstUserId();

        scoreFilter.getItems().addAll("All Scores", "25+", "50+", "75+");
        scoreFilter.setValue("All Scores");

        allRecommendations = recommendationService.getAll();
        loadRecommendations(allRecommendations);
    }

    @FXML
    private void handleFilter() {
        String query = searchField.getText().toLowerCase().trim();
        int minScore = switch (scoreFilter.getValue()) {
            case "25+" -> 25;
            case "50+" -> 50;
            case "75+" -> 75;
            default -> 0;
        };

        List<Recommendation> filtered = allRecommendations.stream()
                .filter(r -> r.getDestination().getName().toLowerCase().contains(query))
                .filter(r -> r.getScore() >= minScore)
                .toList();

        loadRecommendations(filtered);
    }

    @FXML
    private void handleAdd() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/tn/esprit/recommendation_form.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) container.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Add Recommendation");
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void loadRecommendations(List<Recommendation> list) {
        container.getChildren().clear();
        for (Recommendation rec : list) {
            container.getChildren().add(buildCard(rec));
        }
    }

    @FXML
    private void handleOpenRecommendationAdmin() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/tn/esprit/admin_dashboards/recomAdmin.fxml"));
            Stage stage = (Stage) container.getScene().getWindow();
            stage.setScene(new Scene(root, 1200, 700));
            stage.setTitle("Recommendation Admin");
            stage.show();
        } catch (Exception e) {
            Alert errorAlert = new Alert(Alert.AlertType.ERROR);
            errorAlert.setTitle("Navigation Error");
            errorAlert.setHeaderText("Unable to open recommendation admin");
            errorAlert.setContentText(e.getMessage());
            errorAlert.showAndWait();
        }
    }

    private void refreshRecommendations() {
        allRecommendations = recommendationService.getAll();
        handleFilter();
    }

    private VBox buildCard(Recommendation rec) {
        // Calculate dynamic score based on feedbacks
        double calculatedScore = recommendationFeedbackService.getCalculatedScore(rec.getId());
        rec.setScore(calculatedScore);

        // --- Image placeholder ---
        Pane imgPane = new Pane();
        imgPane.getStyleClass().add("card-img");
        imgPane.setPrefHeight(110);

        // Score badge
        VBox scoreBadge = new VBox();
        scoreBadge.getStyleClass().add("score-badge");
        scoreBadge.getStyleClass().add(getScoreBadgeStyleClass(rec.getScore()));
        Label scoreNum = new Label(String.valueOf(rec.getScore()));
        scoreNum.getStyleClass().add("score-num");
        Label scoreLbl = new Label("Score");
        scoreLbl.getStyleClass().add("score-lbl");
        scoreBadge.getChildren().addAll(scoreNum, scoreLbl);
        scoreBadge.setLayoutX(130);
        scoreBadge.setLayoutY(85);
        imgPane.getChildren().add(scoreBadge);

        // --- Body ---
        Label destName = new Label(rec.getDestination().getName());
        destName.getStyleClass().add("dest-name");

        Label country = new Label(rec.getDestination().getCountry());
        country.getStyleClass().add("meta-label");

        //Label email = new Label(rec.getUser() != null ? rec.getUser().getEmail() : "");
       // email.getStyleClass().add("meta-label");

        Label reason = new Label(rec.getReason());
        reason.getStyleClass().add("meta-label");
        reason.setWrapText(true);

        VBox body = new VBox(5, destName, country, reason);
        body.getStyleClass().add("card-body");

        // --- Separator ---
        Separator sep = new Separator();
        sep.getStyleClass().add("card-sep");

        // --- Feedback box ---
        Label howRate = new Label("How would you rate this?");
        howRate.getStyleClass().add("fb-title");

        Button likeBtn = new Button("Like");
        likeBtn.getStyleClass().add("btn-like");
        Button dislikeBtn = new Button("Dislike");
        dislikeBtn.getStyleClass().add("btn-dislike");
        HBox likeRow = new HBox(8, likeBtn, dislikeBtn);
        likeBtn.setMaxWidth(Double.MAX_VALUE);
        dislikeBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(likeBtn, Priority.ALWAYS);
        HBox.setHgrow(dislikeBtn, Priority.ALWAYS);

        Label thoughtsLbl = new Label("Share your thoughts");
        thoughtsLbl.getStyleClass().add("thoughts-label");

        TextArea thoughtsArea = new TextArea();
        thoughtsArea.setPromptText("Tell us what you think... (optional)");
        thoughtsArea.setPrefHeight(65);
        thoughtsArea.setWrapText(true);
        thoughtsArea.getStyleClass().add("feedback-textarea");

        Label feedbackStatus = new Label();
        feedbackStatus.getStyleClass().add("meta-label");
        feedbackStatus.setWrapText(true);

        final Boolean[] likedSelection = {null};
        Optional<Boolean> latestReaction = recommendationFeedbackService
                .getLatestReaction(rec.getId(), currentFeedbackUserId);
        latestReaction.ifPresent(reaction -> applyReactionState(reaction, feedbackStatus, likeBtn, dislikeBtn));

        likeBtn.setOnAction(e -> {
            likedSelection[0] = true;
            applyReactionState(true, feedbackStatus, likeBtn, dislikeBtn);
        });

        dislikeBtn.setOnAction(e -> {
            likedSelection[0] = false;
            applyReactionState(false, feedbackStatus, likeBtn, dislikeBtn);
        });

        Button sendBtn = new Button("Send Feedback");
        sendBtn.getStyleClass().add("btn-send");
        sendBtn.setMaxWidth(Double.MAX_VALUE);

        sendBtn.setOnAction(e -> handleSendFeedback(rec, likedSelection[0], thoughtsArea, feedbackStatus, likeBtn, dislikeBtn));

        VBox feedbackBox = new VBox(8, howRate, likeRow, thoughtsLbl, thoughtsArea, sendBtn, feedbackStatus);
        feedbackBox.getStyleClass().add("feedback-box");

        // --- Edit / Delete buttons ---
        Button editBtn = new Button("Edit");
        editBtn.getStyleClass().add("btn-edit");
        Button deleteBtn = new Button("Delete");
        deleteBtn.getStyleClass().add("btn-delete");
        HBox.setHgrow(editBtn, Priority.ALWAYS);
        HBox.setHgrow(deleteBtn, Priority.ALWAYS);
        editBtn.setMaxWidth(Double.MAX_VALUE);
        deleteBtn.setMaxWidth(Double.MAX_VALUE);
        HBox actionRow = new HBox(8, editBtn, deleteBtn);
        actionRow.getStyleClass().add("action-row");

        // Wire buttons
        editBtn.setOnAction(e -> handleEdit(rec));
        deleteBtn.setOnAction(e -> handleDelete(rec));

        // --- Assemble card ---
        VBox card = new VBox();
        card.getStyleClass().add("rec-card");
        card.setPrefWidth(215);

        VBox innerPad = new VBox(sep, feedbackBox);
        innerPad.getStyleClass().add("card-inner-pad");

        card.getChildren().addAll(imgPane, body, innerPad, actionRow);
        return card;
    }

    private String getScoreBadgeStyleClass(double score) {
        if (score >= 60) {
            return "score-badge-high";
        }
        if (score >= 39) {
            return "score-badge-medium";
        }
        return "score-badge-low";
    }

    private void applyReactionState(boolean liked, Label feedbackStatus, Button likeBtn, Button dislikeBtn) {
        if (liked) {
            feedbackStatus.setText("You liked this recommendation.");
            likeBtn.setStyle("-fx-background-color: #dcfce7; -fx-text-fill: #166534;");
            dislikeBtn.setStyle("");
        } else {
            feedbackStatus.setText("You disliked this recommendation.");
            dislikeBtn.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #991b1b;");
            likeBtn.setStyle("");
        }
    }

    private void handleEdit(Recommendation rec) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/tn/esprit/recommendation_edit.fxml"));
            Parent root = loader.load();

            RecommendationEditController controller = loader.getController();
            controller.setRecommendation(rec);

            Stage stage = (Stage) container.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Edit Recommendation");
            stage.show();
        } catch (Exception e) {
            Alert errorAlert = new Alert(Alert.AlertType.ERROR);
            errorAlert.setTitle("Navigation Error");
            errorAlert.setHeaderText("Unable to open edit form");
            errorAlert.setContentText(e.getMessage());
            errorAlert.showAndWait();
        }
    }

    private void handleDelete(Recommendation rec) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete recommendation for " + rec.getDestination().getName() + "?",
                ButtonType.YES, ButtonType.NO);
        alert.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    recommendationService.delete(rec.getId());
                    allRecommendations.remove(rec);
                    loadRecommendations(allRecommendations);
                } catch (RuntimeException e) {
                    Alert errorAlert = new Alert(Alert.AlertType.ERROR);
                    errorAlert.setTitle("Delete Error");
                    errorAlert.setHeaderText("Unable to delete recommendation");
                    errorAlert.setContentText(e.getMessage());
                    errorAlert.showAndWait();
                }
            }
        });
    }

    private void handleSendFeedback(Recommendation recommendation, Boolean liked, TextArea thoughtsArea,
                                    Label feedbackStatus, Button likeBtn, Button dislikeBtn) {
        String comment = thoughtsArea.getText() == null ? "" : thoughtsArea.getText().trim();

        if (liked == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Invalid Feedback");
            alert.setHeaderText("Feedback was not sent");
            alert.setContentText("Please choose Like or Dislike before sending feedback.");
            alert.showAndWait();
            return;
        }

        if (comment.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Invalid Feedback");
            alert.setHeaderText("Feedback was not sent");
            alert.setContentText("Please write your thoughts before sending feedback.");
            alert.showAndWait();
            return;
        }

        if (badWordService.containsProfanity(comment)) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Profanity Detected");
            alert.setHeaderText("Feedback rejected");
            alert.setContentText("Your thoughts contain inappropriate language. Please keep it respectful.");
            alert.showAndWait();
            return;
        }

        RecommendationFeedback feedback = new RecommendationFeedback();
        feedback.setLiked(liked);
        feedback.setComment(comment);
        feedback.setApproved(false);
        feedback.setModerationReason(null);
        feedback.setRecommendationId(recommendation.getId());
        feedback.setUserId(currentFeedbackUserId);

        try {
            recommendationFeedbackService.create(feedback);
            applyReactionState(liked, feedbackStatus, likeBtn, dislikeBtn);
            thoughtsArea.clear();
            refreshRecommendations();
        } catch (RuntimeException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Feedback Error");
            alert.setHeaderText("Unable to send feedback");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }
}
