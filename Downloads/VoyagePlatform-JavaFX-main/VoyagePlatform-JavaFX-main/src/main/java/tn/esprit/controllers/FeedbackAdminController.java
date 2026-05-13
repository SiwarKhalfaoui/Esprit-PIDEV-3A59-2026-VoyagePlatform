package tn.esprit.controllers;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import tn.esprit.entities.RecommendationFeedback;
import tn.esprit.services.RecommendationFeedbackService;

import java.io.IOException;
import java.time.format.DateTimeFormatter;

public class FeedbackAdminController {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML private Label totalFeedbacksLabel;
    @FXML private Label likedFeedbacksLabel;
    @FXML private Label dislikedFeedbacksLabel;
    @FXML private Label pendingFeedbacksLabel;

    @FXML private PieChart reactionPieChart;
    @FXML private BarChart<String, Number> approvalBarChart;

    @FXML private TableView<RecommendationFeedback> feedbackTable;
    @FXML private TableColumn<RecommendationFeedback, Number> idColumn;
    @FXML private TableColumn<RecommendationFeedback, String> reactionColumn;
    @FXML private TableColumn<RecommendationFeedback, String> commentColumn;
    @FXML private TableColumn<RecommendationFeedback, String> approvalColumn;
    @FXML private TableColumn<RecommendationFeedback, String> moderationReasonColumn;
    @FXML private TableColumn<RecommendationFeedback, Number> recommendationIdColumn;
    @FXML private TableColumn<RecommendationFeedback, Number> userIdColumn;
    @FXML private TableColumn<RecommendationFeedback, String> createdAtColumn;
    @FXML private TableColumn<RecommendationFeedback, RecommendationFeedback> actionsColumn;

    private final RecommendationFeedbackService recommendationFeedbackService = new RecommendationFeedbackService();
    private final ObservableList<RecommendationFeedback> feedbacks = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        configureTable();
        refreshFeedbacks();
    }

    @FXML
    private void handleOpenRecommendationAdmin() {
        try {
            Parent view = FXMLLoader.load(getClass().getResource("/tn/esprit/admin_dashboards/recomAdmin.fxml"));
            if (feedbackTable != null && feedbackTable.getScene() != null) {
                Stage stage = (Stage) feedbackTable.getScene().getWindow();
                stage.setScene(new Scene(view, 1200, 700));
                stage.setTitle("Recommendation Admin");
            } else {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Navigation Error");
                alert.setHeaderText("Unable to open recommendation admin");
                alert.setContentText("The current window is not available.");
                alert.showAndWait();
            }
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Navigation Error");
            alert.setHeaderText("Unable to open recommendation admin");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private void configureTable() {
        idColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getId()));
        reactionColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().isLiked() ? "👍 Liked" : "👎 Disliked"));
        reactionColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                if (item.contains("Liked")) {
                    setStyle("-fx-text-fill: #065f46; -fx-font-weight: bold;");
                } else {
                    setStyle("-fx-text-fill: #991b1b; -fx-font-weight: bold;");
                }
            }
        });
        commentColumn.setCellValueFactory(data ->
                new SimpleStringProperty(nullSafe(data.getValue().getComment())));
        approvalColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().isApproved() ? "✅ Approved" : "⏳ Pending"));
        approvalColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                if (item.contains("Approved")) {
                    setStyle("-fx-text-fill: #065f46; -fx-font-weight: bold;");
                } else {
                    setStyle("-fx-text-fill: #92400e; -fx-font-weight: bold;");
                }
            }
        });
        moderationReasonColumn.setCellValueFactory(data ->
                new SimpleStringProperty(nullSafe(data.getValue().getModerationReason())));
        recommendationIdColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getRecommendationId()));
        userIdColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getUserId()));
        createdAtColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getCreatedAt() == null
                        ? ""
                        : data.getValue().getCreatedAt().format(DATE_TIME_FORMATTER)));
        actionsColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        actionsColumn.setCellFactory(column -> new TableCell<>() {
            private final Button deleteButton = new Button("🗑  Delete");
            private final HBox actionBox = new HBox(deleteButton);

            {
                deleteButton.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #991b1b;" +
                        "-fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 12px; -fx-font-weight: bold; -fx-padding: 6 12 6 12;");
                deleteButton.setOnAction(event -> {
                    RecommendationFeedback feedback = getTableView().getItems().get(getIndex());
                    handleDelete(feedback);
                });
            }

            @Override
            protected void updateItem(RecommendationFeedback item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : actionBox);
            }
        });

        feedbackTable.setItems(feedbacks);
    }

    private void refreshFeedbacks() {
        feedbacks.setAll(recommendationFeedbackService.getAll());
        updateStatistics();
        updateCharts();
    }

    private void updateStatistics() {
        totalFeedbacksLabel.setText(String.valueOf(feedbacks.size()));
        likedFeedbacksLabel.setText(String.valueOf(feedbacks.stream().filter(RecommendationFeedback::isLiked).count()));
        dislikedFeedbacksLabel.setText(String.valueOf(feedbacks.stream().filter(feedback -> !feedback.isLiked()).count()));
        pendingFeedbacksLabel.setText(String.valueOf(feedbacks.stream().filter(feedback -> !feedback.isApproved()).count()));
    }

    private void updateCharts() {
        // Pie Chart: Reactions
        long liked = feedbacks.stream().filter(RecommendationFeedback::isLiked).count();
        long disliked = feedbacks.size() - liked;

        reactionPieChart.getData().clear();
        if (liked > 0) reactionPieChart.getData().add(new PieChart.Data("Liked (" + liked + ")", liked));
        if (disliked > 0) reactionPieChart.getData().add(new PieChart.Data("Disliked (" + disliked + ")", disliked));
        if (liked == 0 && disliked == 0) {
            reactionPieChart.getData().add(new PieChart.Data("No data", 1));
        }

        // Bar Chart: Approval Status
        long approved = feedbacks.stream().filter(RecommendationFeedback::isApproved).count();
        long pending = feedbacks.size() - approved;

        approvalBarChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.getData().add(new XYChart.Data<>("Approved", approved));
        series.getData().add(new XYChart.Data<>("Pending", pending));
        approvalBarChart.getData().add(series);
    }

    private void handleDelete(RecommendationFeedback feedback) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete feedback #" + feedback.getId() + "?",
                ButtonType.YES, ButtonType.NO);
        confirmation.setHeaderText("Confirm delete");
        confirmation.showAndWait().ifPresent(buttonType -> {
            if (buttonType == ButtonType.YES) {
                try {
                    recommendationFeedbackService.delete(feedback.getId());
                    refreshFeedbacks();
                } catch (RuntimeException e) {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Delete Error");
                    alert.setHeaderText("Unable to delete feedback");
                    alert.setContentText(e.getMessage());
                    alert.showAndWait();
                }
            }
        });
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }
}