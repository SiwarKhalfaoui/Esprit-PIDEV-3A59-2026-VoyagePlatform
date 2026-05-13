package tn.esprit.controllers;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import tn.esprit.entities.Destination;
import tn.esprit.entities.Recommendation;
import tn.esprit.services.RecommendationService;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class RecomAdminController {

    @FXML private Label totalRecommendationsLabel;
    @FXML private Label averageScoreLabel;
    @FXML private Label topDestinationLabel;
    @FXML private Label highestScoreLabel;

    @FXML private TableView<Recommendation> recommendationTable;
    @FXML private TableColumn<Recommendation, Number> idColumn;
    @FXML private TableColumn<Recommendation, String> destinationColumn;
    @FXML private TableColumn<Recommendation, String> countryColumn;
    @FXML private TableColumn<Recommendation, Number> scoreColumn;
    @FXML private TableColumn<Recommendation, String> reasonColumn;
    @FXML private TableColumn<Recommendation, Recommendation> actionsColumn;

    @FXML private ComboBox<Destination> destinationBox;
    @FXML private TextField scoreField;
    @FXML private TextArea reasonArea;
    @FXML private Label formTitleLabel;
    @FXML private Button saveButton;

    private final RecommendationService recommendationService = new RecommendationService();
    private final ObservableList<Recommendation> recommendations = FXCollections.observableArrayList();
    private Recommendation selectedRecommendation;

    @FXML
    public void initialize() {
        configureTable();
        loadDestinations();
        refreshRecommendations();
        resetForm();
    }

    private void configureTable() {
        idColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getId()));
        destinationColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getDestination().getName()));
        countryColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getDestination().getCountry()));
        scoreColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getScore()));
        reasonColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getReason()));
        actionsColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        actionsColumn.setCellFactory(column -> new TableCell<>() {
            private final Button editButton = new Button("Edit");
            private final Button deleteButton = new Button("Delete");
            private final HBox actionBox = new HBox(8, editButton, deleteButton);

            {
                editButton.getStyleClass().add("table-edit-button");
                deleteButton.getStyleClass().add("table-delete-button");

                editButton.setOnAction(event -> {
                    Recommendation recommendation = getTableView().getItems().get(getIndex());
                    populateForm(recommendation);
                });

                deleteButton.setOnAction(event -> {
                    Recommendation recommendation = getTableView().getItems().get(getIndex());
                    handleDelete(recommendation);
                });
            }

            @Override
            protected void updateItem(Recommendation item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : actionBox);
            }
        });

        recommendationTable.setItems(recommendations);
        recommendationTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue != null) {
                populateForm(newValue);
            }
        });
    }

    private void loadDestinations() {
        List<Destination> destinations = recommendationService.getAllDestinations();
        destinationBox.setItems(FXCollections.observableArrayList(destinations));
    }

    private void refreshRecommendations() {
        recommendations.setAll(recommendationService.getAll());
        updateStatistics();
    }

    private void updateStatistics() {
        totalRecommendationsLabel.setText(String.valueOf(recommendations.size()));

        double averageScore = recommendations.stream()
                .mapToDouble(Recommendation::getScore)
                .average()
                .orElse(0);
        averageScoreLabel.setText(String.format("%.1f", averageScore));

        String topDestination = recommendations.stream()
                .collect(Collectors.groupingBy(r -> r.getDestination().getName(), Collectors.counting()))
                .entrySet()
                .stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("No data");
        topDestinationLabel.setText(topDestination);

        double highestScore = recommendations.stream()
                .mapToDouble(Recommendation::getScore)
                .max()
                .orElse(0);
        highestScoreLabel.setText(String.format("%.1f", highestScore));
    }

    @FXML
    private void handleNewRecommendation() {
        resetForm();
    }

    @FXML
    private void handleSaveRecommendation() {
        Destination destination = destinationBox.getValue();
        String scoreText = scoreField.getText() == null ? "" : scoreField.getText().trim();
        String reason = reasonArea.getText() == null ? "" : reasonArea.getText().trim();

        if (destination == null) {
            showAlert(Alert.AlertType.WARNING, "Invalid Input", "Please select a destination.");
            return;
        }
        if (reason.length() < 4) {
            showAlert(Alert.AlertType.WARNING, "Invalid Input",
                    "Recommendation reason must contain at least 4 characters.");
            return;
        }

        double score;
        try {
            score = Double.parseDouble(scoreText);
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.WARNING, "Invalid Input", "Score must be a valid number.");
            return;
        }

        if (score < 0 || score > 100) {
            showAlert(Alert.AlertType.WARNING, "Invalid Input", "Score must be between 0 and 100.");
            return;
        }

        try {
            if (selectedRecommendation == null) {
                Recommendation recommendation = new Recommendation();
                recommendation.setDestination(destination);
                recommendation.setScore(score);
                recommendation.setReason(reason);
                recommendationService.create(recommendation);
            } else {
                selectedRecommendation.setDestination(destination);
                selectedRecommendation.setScore(score);
                selectedRecommendation.setReason(reason);
                recommendationService.update(selectedRecommendation);
            }

            refreshRecommendations();
            resetForm();
        } catch (RuntimeException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
        }
    }

    @FXML
    private void handleCancelEdit() {
        resetForm();
    }

    @FXML
    private void handleOpenFeedbackAdmin() {
        try {
            Parent view = FXMLLoader.load(getClass().getResource("/tn/esprit/admin_dashboards/feedBackAdmin.fxml"));
            if (recommendationTable != null && recommendationTable.getScene() != null) {
                Stage stage = (Stage) recommendationTable.getScene().getWindow();
                stage.setScene(new Scene(view, 1200, 700));
                stage.setTitle("Feedback Admin");
            } else {
                showAlert(Alert.AlertType.ERROR, "Navigation Error", "Unable to open feedback admin.");
            }
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Navigation Error", e.getMessage());
        }
    }

    @FXML
    private void handleOpenRecommendationList() {
        try {
            Parent view = FXMLLoader.load(getClass().getResource("/tn/esprit/Main.fxml"));
            if (recommendationTable != null && recommendationTable.getScene() != null) {
                Stage stage = (Stage) recommendationTable.getScene().getWindow();
                stage.setScene(new Scene(view, 1200, 700));
                stage.setTitle("Trava - Main");
            } else {
                showAlert(Alert.AlertType.ERROR, "Navigation Error", "Unable to open main page.");
            }
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Navigation Error", e.getMessage());
        }
    }

    private void populateForm(Recommendation recommendation) {
        selectedRecommendation = recommendation;
        destinationBox.setValue(findDestinationById(recommendation.getDestination().getId(), recommendation));
        scoreField.setText(String.valueOf(recommendation.getScore()));
        reasonArea.setText(recommendation.getReason());
        formTitleLabel.setText("Edit Recommendation");
        saveButton.setText("Update Recommendation");
    }

    private Destination findDestinationById(int destinationId, Recommendation recommendation) {
        return destinationBox.getItems().stream()
                .filter(destination -> destination.getId() == destinationId)
                .findFirst()
                .orElseGet(() -> {
                    Destination fallback = new Destination();
                    fallback.setId(destinationId);
                    fallback.setName(recommendation.getDestination().getName());
                    fallback.setCountry(recommendation.getDestination().getCountry());
                    return fallback;
                });
    }

    private void handleDelete(Recommendation recommendation) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete recommendation for " + recommendation.getDestination().getName() + "?",
                ButtonType.YES, ButtonType.NO);
        confirmation.setHeaderText("Confirm delete");
        confirmation.showAndWait().ifPresent(buttonType -> {
            if (buttonType == ButtonType.YES) {
                try {
                    recommendationService.delete(recommendation.getId());
                    refreshRecommendations();
                    if (selectedRecommendation != null
                            && selectedRecommendation.getId() == recommendation.getId()) {
                        resetForm();
                    }
                } catch (RuntimeException e) {
                    showAlert(Alert.AlertType.ERROR, "Delete Error", e.getMessage());
                }
            }
        });
    }

    private void resetForm() {
        selectedRecommendation = null;
        recommendationTable.getSelectionModel().clearSelection();
        destinationBox.setValue(null);
        scoreField.clear();
        reasonArea.clear();
        formTitleLabel.setText("Add Recommendation");
        saveButton.setText("Save Recommendation");
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
