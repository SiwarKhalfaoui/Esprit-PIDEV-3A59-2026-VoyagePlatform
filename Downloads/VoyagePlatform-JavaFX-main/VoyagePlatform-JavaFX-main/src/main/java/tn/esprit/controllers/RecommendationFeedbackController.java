package tn.esprit.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import tn.esprit.entities.RecommendationFeedback;

public class RecommendationFeedbackController {

    @FXML private CheckBox likedCheckBox;
    @FXML private CheckBox approvedCheckBox;
    @FXML private TextArea commentArea;
    @FXML private TextArea moderationReasonArea;
    @FXML private TextField recommendationIdField;
    @FXML private TextField userIdField;

    private RecommendationFeedback feedback;

    @FXML
    public void initialize() {
        resetForm();
    }

    public void setFeedback(RecommendationFeedback feedback) {
        this.feedback = feedback;

        if (feedback == null) {
            resetForm();
            return;
        }

        likedCheckBox.setSelected(feedback.isLiked());
        approvedCheckBox.setSelected(feedback.isApproved());
        commentArea.setText(feedback.getComment());
        moderationReasonArea.setText(feedback.getModerationReason());
        recommendationIdField.setText(feedback.getRecommendationId() == null ? "" : feedback.getRecommendationId().toString());
        userIdField.setText(feedback.getUserId() == null ? "" : feedback.getUserId().toString());
    }

    public RecommendationFeedback buildFeedbackFromForm() {
        RecommendationFeedback value = feedback == null ? new RecommendationFeedback() : feedback;

        value.setLiked(likedCheckBox.isSelected());
        value.setApproved(approvedCheckBox.isSelected());
        value.setComment(commentArea.getText() == null ? "" : commentArea.getText().trim());
        value.setModerationReason(moderationReasonArea.getText() == null ? "" : moderationReasonArea.getText().trim());
        value.setRecommendationId(parseInteger(recommendationIdField.getText()));
        value.setUserId(parseInteger(userIdField.getText()));

        return value;
    }

    @FXML
    private void handleSave() {
        RecommendationFeedback current = buildFeedbackFromForm();
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Recommendation Feedback");
        alert.setHeaderText("Feedback captured");
        alert.setContentText("Recommendation ID: " + current.getRecommendationId());
        alert.showAndWait();
    }

    @FXML
    private void handleReset() {
        resetForm();
    }

    private void resetForm() {
        feedback = null;

        if (likedCheckBox != null) {
            likedCheckBox.setSelected(false);
        }
        if (approvedCheckBox != null) {
            approvedCheckBox.setSelected(false);
        }
        if (commentArea != null) {
            commentArea.clear();
        }
        if (moderationReasonArea != null) {
            moderationReasonArea.clear();
        }
        if (recommendationIdField != null) {
            recommendationIdField.clear();
        }
        if (userIdField != null) {
            userIdField.clear();
        }
    }

    private Integer parseInteger(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Integer.parseInt(value.trim());
    }
}
