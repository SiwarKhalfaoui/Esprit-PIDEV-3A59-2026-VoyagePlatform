package tn.esprit.controllers;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import tn.esprit.entities.Destination;
import tn.esprit.entities.Recommendation;
import tn.esprit.services.RecommendationService;
import tn.esprit.services.SpellCheckService;
import tn.esprit.utils.DatabaseConnection;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RecommendationFormController {

    @FXML private ComboBox<Destination> destinationBox;
    @FXML private TextArea reasonArea;
    @FXML private Button autoCorrectBtn;
    @FXML private Label previewDestination;
    @FXML private Label previewReason;

    private final RecommendationService recommendationService = new RecommendationService();
    private final SpellCheckService spellCheckService = new SpellCheckService();

    public void initialize() {
        loadDestinations();

        reasonArea.textProperty().addListener((obs, oldVal, newVal) -> {
            if (previewReason != null) {
                previewReason.setText(newVal);
            }
        });

        destinationBox.setOnAction(e -> {
            Destination d = destinationBox.getValue();
            if (d != null && previewDestination != null) {
                previewDestination.setText(d.getName());
            }
        });
    }

    private void loadDestinations() {
        List<Destination> destinations = fetchDestinationsFromDatabase();
        destinationBox.setItems(FXCollections.observableArrayList(destinations));
    }

    private List<Destination> fetchDestinationsFromDatabase() {
        List<Destination> destinations = new ArrayList<>();
        String query = "SELECT id, name, country FROM destination ORDER BY name";

        try {
            Connection connection = DatabaseConnection.getInstance().getConnection();
            try (PreparedStatement statement = connection.prepareStatement(query);
                 ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Destination destination = new Destination();
                    destination.setId(rs.getInt("id"));
                    destination.setName(rs.getString("name"));
                    destination.setCountry(rs.getString("country"));
                    destinations.add(destination);
                }
            }
        } catch (SQLException e) {
            showLoadError(e);
        }

        return destinations;
    }

    private void showLoadError(SQLException e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Database Error");
        alert.setHeaderText("Unable to load destinations");
        alert.setContentText(e.getMessage());
        alert.showAndWait();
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
    private void handleCreate() {
        Destination destination = destinationBox.getValue();
        String reason = reasonArea.getText() == null ? "" : reasonArea.getText().trim();

        if (destination == null) {
            showValidationError("Please select a destination.");
            return;
        }
        if (reason.length() < 4) {
            showValidationError("Recommendation reason must contain at least 4 characters.");
            return;
        }

        Recommendation recommendation = new Recommendation();
        recommendation.setDestination(destination);
        recommendation.setScore(0.0);
        recommendation.setReason(reason);

        try {
            recommendationService.create(recommendation);

            // Show success message
            Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
            successAlert.setTitle("Success");
            successAlert.setHeaderText("Recommendation Added");
            successAlert.setContentText("Your recommendation has been successfully added!");
            successAlert.showAndWait();

            navigateToRecommendationList();
        } catch (RuntimeException e) {
            showRuntimeError("Unable to create recommendation", e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        navigateToRecommendationList();
    }

    private void navigateToRecommendationList() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/tn/esprit/recommendation_list.fxml")); // ✅ Corrected
            Parent root = loader.load();
            Stage stage = (Stage) destinationBox.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Recommendations List");
            stage.show();
        } catch (IOException e) {
            showRuntimeError("Navigation Error", e.getMessage());
        }
    }

    private void showValidationError(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Invalid Input");
        alert.setHeaderText("Recommendation was not created");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showRuntimeError(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
    }
}