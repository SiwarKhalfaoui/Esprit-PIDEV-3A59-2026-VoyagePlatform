package tn.esprit.controllers;

import tn.esprit.entities.Destination;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Modality;
import javafx.stage.Stage;
import tn.esprit.services.DestinationService;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class DestinationsListController {

    @FXML private TextField searchField;
    @FXML private Label statusLabel;
    @FXML private FlowPane cardsContainer;

    private DestinationService destinationService;
    private ObservableList<Destination> destinationsList;
    private FilteredList<Destination> filteredList;

    public DestinationsListController() {
        this.destinationService = new DestinationService();
        this.destinationsList = FXCollections.observableArrayList();
    }

    @FXML
    public void initialize() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> filterDestinations());
        loadDestinations();
    }

    private void loadDestinations() {
        try {
            List<Destination> destinations = destinationService.getAll();
            destinationsList.clear();
            destinationsList.addAll(destinations);
            filteredList = new FilteredList<>(destinationsList, p -> true);
            refreshCards();
            statusLabel.setText(destinations.size() + " destination(s)");
        } catch (SQLException e) {
            statusLabel.setText("Erreur de chargement");
            e.printStackTrace();
        }
    }

    private void refreshCards() {
        cardsContainer.getChildren().clear();
        for (Destination dest : filteredList) {
            cardsContainer.getChildren().add(createDestinationCard(dest));
        }
    }

    private VBox createDestinationCard(Destination destination) {
        VBox card = new VBox(0);
        card.setPrefWidth(290);
        card.setStyle("-fx-background-color:white;-fx-background-radius:14;" +
                "-fx-border-color:#E4E7EC;-fx-border-radius:14;-fx-border-width:1;" +
                "-fx-cursor:hand;" +
                "-fx-effect:dropshadow(gaussian,rgba(16,24,40,0.05),10,0,0,3);");

        // Image
        StackPane imageArea = new StackPane();
        imageArea.setPrefHeight(180);
        imageArea.setStyle("-fx-background-color:#E8E4DC;-fx-background-radius:14 14 0 0;");

        boolean hasImage = false;
        String imagePath = destination.getImagePath();
        if (imagePath != null) {
            File f = new File(imagePath);
            if (f.exists()) {
                ImageView iv = new ImageView(new Image(f.toURI().toString()));
                iv.setFitWidth(290); iv.setFitHeight(180);
                iv.setPreserveRatio(false);
                Rectangle clip = new Rectangle(290, 180);
                clip.setArcWidth(14); clip.setArcHeight(14);
                iv.setClip(clip);
                imageArea.getChildren().add(iv);
                hasImage = true;
            }
        }
        if (!hasImage) {
            Label placeholder = new Label("🏔️");
            placeholder.setStyle("-fx-font-size:48px;-fx-text-fill:#ccc;");
            imageArea.getChildren().add(placeholder);
        }

        // Country badge
        Label countryBadge = new Label("📍 " + destination.getCountry());
        countryBadge.setStyle("-fx-background-color:rgba(79,70,229,0.85);-fx-text-fill:white;" +
                "-fx-font-size:10px;-fx-font-weight:bold;-fx-background-radius:6;-fx-padding:4 10 4 10;");
        StackPane.setAlignment(countryBadge, Pos.TOP_LEFT);
        StackPane.setMargin(countryBadge, new Insets(12, 0, 0, 12));
        imageArea.getChildren().add(countryBadge);

        // Content
        VBox content = new VBox(10);
        content.setStyle("-fx-padding:16 16 18 16;");

        Label nameLabel = new Label(destination.getName());
        nameLabel.setStyle("-fx-font-size:16px;-fx-font-weight:bold;-fx-font-family:Georgia;-fx-text-fill:#101828;");
        nameLabel.setWrapText(true);

        String desc = destination.getDescription();
        if (desc == null) desc = "";
        if (desc.length() > 80) desc = desc.substring(0, 80) + "...";
        Label descLabel = new Label(desc);
        descLabel.setWrapText(true);
        descLabel.setStyle("-fx-text-fill:#667085;-fx-font-size:13px;");
        descLabel.setPrefHeight(40);

        // Actions
        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button viewBtn = new Button("👁 View");
        viewBtn.setStyle("-fx-background-color:#EEF2FF;-fx-text-fill:#4f46e5;-fx-font-weight:bold;" +
                "-fx-font-size:12px;-fx-cursor:hand;-fx-background-radius:8;-fx-padding:7 14 7 14;");
        viewBtn.setOnAction(e -> handleView(destination));

        Button editBtn = new Button("✏️ Edit");
        editBtn.setStyle("-fx-background-color:#FEF3C7;-fx-text-fill:#92400e;-fx-font-weight:bold;" +
                "-fx-font-size:12px;-fx-cursor:hand;-fx-background-radius:8;-fx-padding:7 14 7 14;");
        editBtn.setOnAction(e -> handleEdit(destination));

        Button deleteBtn = new Button("🗑 Delete");
        deleteBtn.setStyle("-fx-background-color:#FEE2E2;-fx-text-fill:#991b1b;-fx-font-weight:bold;" +
                "-fx-font-size:12px;-fx-cursor:hand;-fx-background-radius:8;-fx-padding:7 14 7 14;");
        deleteBtn.setOnAction(e -> handleDelete(destination));

        actions.getChildren().addAll(spacer, viewBtn, editBtn, deleteBtn);
        content.getChildren().addAll(nameLabel, descLabel, actions);
        card.getChildren().addAll(imageArea, content);

        // Hover
        card.setOnMouseEntered(e -> card.setStyle(card.getStyle() +
                "-fx-effect:dropshadow(gaussian,rgba(79,70,229,0.15),12,0,0,4);"));
        card.setOnMouseExited(e -> card.setStyle(
                "-fx-background-color:white;-fx-background-radius:14;" +
                        "-fx-border-color:#E4E7EC;-fx-border-radius:14;-fx-border-width:1;" +
                        "-fx-cursor:hand;" +
                        "-fx-effect:dropshadow(gaussian,rgba(16,24,40,0.05),10,0,0,3);"));

        return card;
    }

    private void filterDestinations() {
        String searchText = searchField.getText().toLowerCase().trim();
        if (filteredList != null) {
            filteredList.setPredicate(dest -> {
                if (searchText.isEmpty()) return true;
                return dest.getName().toLowerCase().contains(searchText) ||
                        dest.getCountry().toLowerCase().contains(searchText) ||
                        (dest.getDescription() != null && dest.getDescription().toLowerCase().contains(searchText));
            });
            statusLabel.setText(filteredList.size() + " destination(s) trouvés");
            refreshCards();
        }
    }

    @FXML
    public void handleAdd() {
        openForm(null);
    }

    private void handleEdit(Destination destination) {
        openForm(destination);
    }

    private void openForm(Destination destination) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/DestinationForm.fxml"));
            Parent root = loader.load();
            DestinationFormController controller = loader.getController();
            controller.setListController(this);
            if (destination != null) controller.setDestination(destination);
            Stage stage = new Stage();
            stage.setTitle(destination == null ? "Add Destination" : "Edit Destination");
            stage.setScene(new Scene(root, 540, 620));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setResizable(true);
            stage.setMinHeight(500);
            stage.showAndWait();
        } catch (IOException e) {
            showError("Error opening form: " + e.getMessage());
        }
    }

    private void handleDelete(Destination destination) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Destination");
        alert.setHeaderText("⚠️ Confirm Deletion");
        alert.setContentText("Are you sure you want to delete '" + destination.getName() + "'?");
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                destinationService.delete(destination.getId());
                loadDestinations();
            } catch (SQLException e) {
                showError("Error deleting: " + e.getMessage());
            }
        }
    }

    private void handleView(Destination destination) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(destination.getName());
        alert.setHeaderText("📍 " + destination.getCountry());
        alert.setContentText(destination.getDescription() != null ? destination.getDescription() : "No description available.");
        alert.showAndWait();
    }

    @FXML
    public void handleRefresh() {
        loadDestinations();
    }

    public void refreshTable() {
        loadDestinations();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}