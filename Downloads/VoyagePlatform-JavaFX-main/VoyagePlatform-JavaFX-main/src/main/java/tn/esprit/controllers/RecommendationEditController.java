package tn.esprit.controllers;



import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import tn.esprit.entities.Recommendation;
import tn.esprit.services.RecommendationService;
import tn.esprit.services.SpellCheckService;

import java.io.IOException;

public class RecommendationEditController {

    @FXML private TextField destinationField;
    @FXML private TextField userField;
    @FXML private TextArea reasonArea;
    @FXML private Button autoCorrectBtn;

    @FXML private Label previewReason;

    private Recommendation rec;
    private final RecommendationService recommendationService = new RecommendationService();
    private final SpellCheckService spellCheckService = new SpellCheckService();

    public void setRecommendation(Recommendation rec) {
        this.rec = rec;

        destinationField.setText(rec.getDestination().getName());
        //userField.setText(rec.getUser().getEmail());
        reasonArea.setText(rec.getReason());
        if (previewReason != null) {
            previewReason.setText(rec.getReason());
        }
    }

    @FXML
    public void initialize() {

        reasonArea.textProperty().addListener((obs, oldVal, newVal) -> {
            if (previewReason != null) {
                previewReason.setText(newVal);
            }
        });
    }

    @FXML
    private void handleAutoCorrect() {
        String text = reasonArea.getText();
        if (text != null && !text.trim().isEmpty()) {
            autoCorrectBtn.setDisable(true);
            autoCorrectBtn.setText("Correcting...");
            
            new Thread(() -> {
                String corrected = spellCheckService.autoCorrect(text);
                javafx.application.Platform.runLater(() -> {
                    reasonArea.setText(corrected);
                    autoCorrectBtn.setDisable(false);
                    autoCorrectBtn.setText("Auto-correct");
                });
            }).start();
        }
    }

    @FXML
    private void handleUpdate() {
        String reason = reasonArea.getText() == null ? "" : reasonArea.getText().trim();

        if (reason.length() < 4) {
            showAlert(Alert.AlertType.WARNING, "Invalid Input", "Recommendation was not updated",
                    "Recommendation reason must contain at least 4 characters.");
            return;
        }

        rec.setReason(reason);

        try {
            recommendationService.update(rec);
            navigateToRecommendationList();
        } catch (RuntimeException e) {
            showAlert(Alert.AlertType.ERROR, "Update Error", "Unable to update recommendation",
                    e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        navigateToRecommendationList();
    }

    private void navigateToRecommendationList() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/tn/esprit/Main.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) userField.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Trava - Main");
            stage.show();
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Navigation Error", "Unable to open main page",
                    e.getMessage());
        }
    }

    private void showAlert(Alert.AlertType alertType, String title, String header, String content) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
