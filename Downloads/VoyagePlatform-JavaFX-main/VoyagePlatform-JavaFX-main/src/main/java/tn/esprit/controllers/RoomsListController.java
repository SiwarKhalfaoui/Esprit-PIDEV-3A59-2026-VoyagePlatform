package tn.esprit.controllers;

import tn.esprit.entities.Room;
import tn.esprit.entities.Accommodation;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import tn.esprit.services.RoomService;
import tn.esprit.services.AccommodationService;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class RoomsListController {

    @FXML
    private Label statusLabel;

    @FXML
    private TextField searchField;

    @FXML
    private FlowPane cardsContainer;

    @FXML
    private ScrollPane scrollPane;

    private RoomService roomService;
    private AccommodationService accommodationService;
    private List<Room> allRooms;

    public void initialize() {
        roomService = new RoomService();
        accommodationService = new AccommodationService();

        // Setup search listener
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filterRooms(newValue);
        });

        // Load data
        loadRooms();
    }

    private void loadRooms() {
        try {
            allRooms = roomService.getAll();
            displayRooms(allRooms);
            updateStatusLabel(allRooms.size());
        } catch (SQLException e) {
            showError("Error loading rooms: " + e.getMessage());
        }
    }

    private void displayRooms(List<Room> rooms) {
        cardsContainer.getChildren().clear();

        for (Room room : rooms) {
            VBox card = createRoomCard(room);
            cardsContainer.getChildren().add(card);
        }
    }

    private VBox createRoomCard(Room room) {
        // Card container
        VBox card = new VBox();
        card.setSpacing(10);
        card.setPadding(new Insets(15));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8px; " +
                "-fx-border-color: #dee2e6; -fx-border-radius: 8px; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 4, 0, 0, 2);");
        card.setPrefWidth(260);
        card.setMinWidth(260);
        card.setMaxWidth(260);

        // Room Number (Big)
        Label roomNumberLabel = new Label("Room " + room.getRoomNumber());
        roomNumberLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
        roomNumberLabel.setTextFill(Color.web("#007bff"));

        // Accommodation name - LOOKUP BY ID
        String accommodationName = "Unknown";
        if (room.getAccommodationId() != 0) {
            try {
                Accommodation acc = accommodationService.getById(room.getAccommodationId());
                if (acc != null) {
                    accommodationName = acc.getName();
                }
            } catch (SQLException e) {
                // Ignore
            }
        }
        Label accommodationLabel = new Label("🏨 " + accommodationName);
        accommodationLabel.setFont(Font.font("System", 12));
        accommodationLabel.setTextFill(Color.web("#6c757d"));
        accommodationLabel.setWrapText(true);

        // Capacity
        Label capacityLabel = new Label("👥 Capacity: " + room.getCapacity() + " guests");
        capacityLabel.setFont(Font.font("System", 12));
        capacityLabel.setTextFill(Color.web("#495057"));

        // Price
        Label priceLabel = new Label("💰 $" + room.getPrice().toString() + "/night");
        priceLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        priceLabel.setTextFill(Color.web("#28a745"));

        // Availability badge
        Label availabilityLabel;
        if (room.isAvailable()) {
            availabilityLabel = new Label("✅ Available");
            availabilityLabel.setStyle("-fx-background-color: #d4edda; -fx-text-fill: #155724; " +
                    "-fx-padding: 4px 8px; -fx-background-radius: 4px; -fx-font-size: 11px;");
        } else {
            availabilityLabel = new Label("❌ Occupied");
            availabilityLabel.setStyle("-fx-background-color: #f8d7da; -fx-text-fill: #721c24; " +
                    "-fx-padding: 4px 8px; -fx-background-radius: 4px; -fx-font-size: 11px;");
        }

        // Action buttons
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);

        Button editBtn = new Button("✏️");
        editBtn.setStyle("-fx-background-color: #ffc107; -fx-text-fill: #212529; -fx-font-weight: bold; " +
                "-fx-padding: 6px 12px; -fx-background-radius: 4px; -fx-cursor: hand;");
        editBtn.setOnAction(e -> handleEdit(room));

        Button deleteBtn = new Button("🗑️");
        deleteBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-font-weight: bold; " +
                "-fx-padding: 6px 12px; -fx-background-radius: 4px; -fx-cursor: hand;");
        deleteBtn.setOnAction(e -> handleDelete(room));

        buttonBox.getChildren().addAll(editBtn, deleteBtn);

        // Add all to card
        card.getChildren().addAll(roomNumberLabel, accommodationLabel, capacityLabel,
                priceLabel, availabilityLabel, buttonBox);

        return card;
    }

    private void filterRooms(String searchText) {
        if (searchText == null || searchText.isEmpty()) {
            displayRooms(allRooms);
            updateStatusLabel(allRooms.size());
            return;
        }

        String lowerSearch = searchText.toLowerCase();
        List<Room> filtered = allRooms.stream()
                .filter(r -> {
                    String accInfo = "";
                    if (r.getAccommodationId() != 0) {
                        try {
                            Accommodation acc = accommodationService.getById(r.getAccommodationId());
                            if (acc != null) {
                                accInfo = acc.getName().toLowerCase();
                            }
                        } catch (SQLException e) {
                            // Ignore
                        }
                    }
                    return String.valueOf(r.getRoomNumber()).contains(lowerSearch) ||
                            accInfo.contains(lowerSearch);
                })
                .collect(Collectors.toList());

        displayRooms(filtered);
        updateStatusLabel(filtered.size());
    }

    private void updateStatusLabel(int count) {
        statusLabel.setText("Total: " + count + " room" + (count != 1 ? "s" : ""));
    }

    @FXML
    private void handleRefresh() {
        searchField.clear();
        loadRooms();
    }

    @FXML
    private void handleAdd() {
        openForm(null);
    }

    private void handleEdit(Room room) {
        openForm(room);
    }

    private void openForm(Room room) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/fxml/RoomForm.fxml"));
            Parent root = loader.load();

            RoomFormController controller = loader.getController();
            controller.setRoom(room);
            controller.setOnSaveCallback(this::handleRefresh);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(room == null ? "Add Room" : "Edit Room");
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.showAndWait();

        } catch (IOException e) {
            showError("Error opening form: " + e.getMessage());
        }
    }

    private void handleDelete(Room room) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText("Delete Room");
        alert.setContentText("Are you sure you want to delete Room " + room.getRoomNumber() + "?\n\n" +
                "This will also delete all associated reservations!");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                roomService.delete(room.getId());
                loadRooms();
                showInfo("Room deleted successfully!");
            } catch (SQLException e) {
                showError("Error deleting room: " + e.getMessage());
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