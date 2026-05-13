package tn.esprit.controllers;

import tn.esprit.entities.Accommodation;
import tn.esprit.entities.Destination;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import tn.esprit.services.AccommodationService;
import tn.esprit.services.DestinationService;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class AccommodationsListController {

    @FXML
    private Label statusLabel;

    @FXML
    private TextField searchField;

    @FXML
    private FlowPane cardsContainer;

    @FXML
    private ScrollPane scrollPane;

    @FXML
    private ComboBox<String> sortCombo;

    private AccommodationService accommodationService;
    private DestinationService destinationService;
    private List<Accommodation> allAccommodations;

    public void initialize() {
        accommodationService = new AccommodationService();
        destinationService = new DestinationService();

        // Setup sort options
        sortCombo.getItems().addAll("Default", "Name: A to Z", "Name: Z to A", "Type: A to Z");
        sortCombo.setValue("Default");
        sortCombo.setOnAction(e -> filterAccommodations(searchField.getText()));

        // Setup search listener
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filterAccommodations(newValue);
        });

        // Load data
        loadAccommodations();

        // Make cardsContainer wrap to the available width of the scroll pane
        // so cards expand across the full screen instead of being squashed.
        cardsContainer.setPadding(new Insets(10));
        cardsContainer.setAlignment(Pos.TOP_LEFT);
        // Bind prefWrapLength to the scrollPane width minus padding
        cardsContainer.prefWrapLengthProperty().bind(scrollPane.widthProperty().subtract(40));
    }

    private void loadAccommodations() {
        try {
            allAccommodations = accommodationService.getAll();
            displayAccommodations(allAccommodations);
            updateStatusLabel(allAccommodations.size());
        } catch (SQLException e) {
            showError("Error loading accommodations: " + e.getMessage());
        }
    }

    private void displayAccommodations(List<Accommodation> accommodations) {
        cardsContainer.getChildren().clear();

        for (Accommodation accommodation : accommodations) {
            VBox card = createAccommodationCard(accommodation);
            cardsContainer.getChildren().add(card);
        }
    }

    private VBox createAccommodationCard(Accommodation accommodation) {
        // Card container
        VBox card = new VBox();
        card.setSpacing(10);
        card.setPadding(new Insets(15));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8px; " +
                "-fx-border-color: #dee2e6; -fx-border-radius: 8px; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 4, 0, 0, 2);");
        card.setPrefWidth(280);
        card.setMinWidth(280);
        card.setMaxWidth(280);

        // Image
        ImageView imageView = new ImageView();
        imageView.setFitWidth(250);
        imageView.setFitHeight(150);
        imageView.setPreserveRatio(true);

        // Try to load image
        if (accommodation.getImageName() != null && !accommodation.getImageName().isEmpty()) {
            try {
                Image image = new Image("file:uploads/accommodations/" + accommodation.getImageName(),
                        250, 150, true, true);
                if (!image.isError()) {
                    imageView.setImage(image);
                } else {
                    loadDefaultImage(imageView);
                }
            } catch (Exception e) {
                loadDefaultImage(imageView);
            }
        } else {
            loadDefaultImage(imageView);
        }

        // Name
        Label nameLabel = new Label(accommodation.getName());
        nameLabel.setFont(Font.font("System", FontWeight.BOLD, 16));
        nameLabel.setTextFill(Color.web("#343a40"));
        nameLabel.setWrapText(true);

        // Type badge
        Label typeLabel = new Label("🏷️ " + accommodation.getType());
        typeLabel.setFont(Font.font("System", 12));
        typeLabel.setTextFill(Color.web("#007bff"));
        typeLabel.setStyle("-fx-background-color: #e7f3ff; -fx-padding: 4px 8px; -fx-background-radius: 4px;");

        // Destination - LOOKUP BY ID since Accommodation only has destinationId
        String destinationName = "Unknown";
        if (accommodation.getDestinationId() != 0) {
            try {
                Destination dest = destinationService.getById(accommodation.getDestinationId());
                if (dest != null) {
                    destinationName = dest.getName() + ", " + dest.getCountry();
                }
            } catch (SQLException e) {
                // Ignore, keep "Unknown"
            }
        }
        Label destinationLabel = new Label("📍 " + destinationName);
        destinationLabel.setFont(Font.font("System", 12));
        destinationLabel.setTextFill(Color.web("#6c757d"));
        destinationLabel.setWrapText(true);

        // Address
        Label addressLabel = new Label("🏠 " + accommodation.getAddress());
        addressLabel.setFont(Font.font("System", 11));
        addressLabel.setTextFill(Color.web("#6c757d"));
        addressLabel.setWrapText(true);

        // Price
        Label priceLabel = new Label("💰 $" + accommodation.getPrice().toString() + "/night");
        priceLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        priceLabel.setTextFill(Color.web("#28a745"));

        // Action buttons
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);

        Button editBtn = new Button("✏️");
        editBtn.setStyle("-fx-background-color: #ffc107; -fx-text-fill: #212529; -fx-font-weight: bold; " +
                "-fx-padding: 6px 12px; -fx-background-radius: 4px; -fx-cursor: hand;");
        editBtn.setOnAction(e -> handleEdit(accommodation));

        Button deleteBtn = new Button("🗑️");
        deleteBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-font-weight: bold; " +
                "-fx-padding: 6px 12px; -fx-background-radius: 4px; -fx-cursor: hand;");
        deleteBtn.setOnAction(e -> handleDelete(accommodation));

        buttonBox.getChildren().addAll(editBtn, deleteBtn);

        // Add all to card
        card.getChildren().addAll(imageView, nameLabel, typeLabel, destinationLabel,
                addressLabel, priceLabel, buttonBox);

        return card;
    }

    private void loadDefaultImage(ImageView imageView) {
        // Create a placeholder colored rectangle
        Region placeholder = new Region();
        placeholder.setStyle("-fx-background-color: #e9ecef; -fx-background-radius: 4px;");
        placeholder.setPrefWidth(250);
        placeholder.setPrefHeight(150);
    }

    private void filterAccommodations(String searchText) {
        if (searchText == null || searchText.isEmpty()) {
            displayAccommodations(allAccommodations);
            updateStatusLabel(allAccommodations.size());
            return;
        }

        String lowerSearch = searchText == null ? "" : searchText.toLowerCase();
        List<Accommodation> filtered = allAccommodations.stream()
                .filter(a -> {
                    if (lowerSearch.isEmpty()) return true;
                    String destinationInfo = "";
                    if (a.getDestinationId() != 0) {
                        try {
                            Destination dest = destinationService.getById(a.getDestinationId());
                            if (dest != null) {
                                destinationInfo = dest.getName().toLowerCase() + " " +
                                        dest.getCountry().toLowerCase();
                            }
                        } catch (SQLException e) {
                            // Ignore
                        }
                    }
                    return a.getName().toLowerCase().contains(lowerSearch) ||
                            a.getType().toLowerCase().contains(lowerSearch) ||
                            a.getAddress().toLowerCase().contains(lowerSearch) ||
                            destinationInfo.contains(lowerSearch);
                })
                .collect(Collectors.toList());

        String sortOpt = sortCombo.getValue();
        if (sortOpt != null) {
            switch (sortOpt) {
                case "Name: A to Z":
                    filtered.sort(java.util.Comparator.comparing(Accommodation::getName, String.CASE_INSENSITIVE_ORDER));
                    break;
                case "Name: Z to A":
                    filtered.sort((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(b.getName(), a.getName()));
                    break;
                case "Type: A to Z":
                    filtered.sort(java.util.Comparator.comparing(Accommodation::getType, String.CASE_INSENSITIVE_ORDER));
                    break;
            }
        }

        displayAccommodations(filtered);
        updateStatusLabel(filtered.size());
    }

    private void updateStatusLabel(int count) {
        statusLabel.setText("Total: " + count + " accommodation" + (count != 1 ? "s" : ""));
    }

    @FXML
    private void handleRefresh() {
        searchField.clear();
        loadAccommodations();
    }

    @FXML
    private void handleAdd() {
        openForm(null);
    }

    private void handleEdit(Accommodation accommodation) {
        openForm(accommodation);
    }

    private void openForm(Accommodation accommodation) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/fxml/AccommodationForm.fxml"));
            Parent root = loader.load();

            AccommodationFormController controller = loader.getController();
            controller.setAccommodation(accommodation);
            controller.setOnSaveCallback(this::handleRefresh);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(accommodation == null ? "Add Accommodation" : "Edit Accommodation");
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.showAndWait();

        } catch (IOException e) {
            showError("Error opening form: " + e.getMessage());
        }
    }

    private void handleDelete(Accommodation accommodation) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText("Delete Accommodation");
        alert.setContentText("Are you sure you want to delete \"" + accommodation.getName() + "\"?\n\n" +
                "This will also delete all associated rooms and reservations!");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                // FIX: Use delete(int id) instead of delete(Accommodation)
                accommodationService.delete(accommodation.getId());
                loadAccommodations();
                showInfo("Accommodation deleted successfully!");
            } catch (SQLException e) {
                showError("Error deleting accommodation: " + e.getMessage());
            }
        }
    }

    private void showError(String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    private void showInfo(String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Success");
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
}