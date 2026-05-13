package tn.esprit.controllers;

import tn.esprit.entities.Room;
import tn.esprit.entities.Accommodation;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import tn.esprit.services.AccommodationService;
import tn.esprit.services.DestinationService;
import tn.esprit.entities.Destination;
import tn.esprit.services.PriceScraperService;
import tn.esprit.services.RoomService;

import java.math.BigDecimal;
import java.net.URL;
import java.sql.SQLException;
import java.util.List;
import java.util.ResourceBundle;

public class RoomFormController implements Initializable {

    @FXML
    private Label titleLabel;

    @FXML
    private ComboBox<Accommodation> accommodationCombo;

    @FXML
    private TextField roomNumberField;

    @FXML
    private ComboBox<Integer> capacityCombo;

    @FXML
    private TextField priceField;

    @FXML
    private CheckBox availableCheck;

    @FXML
    private Label errorLabel;

    @FXML
    private Button cancelButton;

    @FXML
    private Button saveButton;

    // Price intelligence banner
    @FXML private HBox  priceHintBox;
    @FXML private Label priceHintTitle;
    @FXML private Label priceHintText;

    private RoomService roomService;
    private AccommodationService accommodationService;
    private DestinationService destinationService;
    private final PriceScraperService priceScraperService = new PriceScraperService();
    private Room room;
    private Runnable onSaveCallback;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        roomService = new RoomService();
        accommodationService = new AccommodationService();
        destinationService = new DestinationService();

        // Initialize capacity combo (1-10 guests)
        for (int i = 1; i <= 10; i++) {
            capacityCombo.getItems().add(i);
        }
        capacityCombo.setValue(2); // Default 2 guests

        // Load accommodations
        loadAccommodations();

        // Setup accommodation combo display
        accommodationCombo.setCellFactory(param -> new ListCell<Accommodation>() {
            @Override
            protected void updateItem(Accommodation item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getName() + " (" + item.getType() + ")");
                }
            }
        });

        accommodationCombo.setButtonCell(new ListCell<Accommodation>() {
            @Override
            protected void updateItem(Accommodation item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText("Select accommodation...");
                } else {
                    setText(item.getName() + " (" + item.getType() + ")");
                }
            }
        });

        // Trigger price intelligence when accommodation is selected
        accommodationCombo.valueProperty().addListener((obs, oldVal, newAcc) -> {
            if (newAcc != null) triggerPriceScraping(newAcc);
        });

        // Setup buttons
        cancelButton.setOnAction(e -> closeWindow());
        saveButton.setOnAction(e -> handleSave());

        // Hide error initially
        errorLabel.setVisible(false);
    }

    // ── Price Intelligence ────────────────────────────────────────────────────

    private void triggerPriceScraping(Accommodation acc) {
        priceHintBox.setVisible(true);
        priceHintBox.setManaged(true);
        priceHintTitle.setText("💡 Fetching market prices…");
        priceHintText.setText("Looking up competitor rates for this location…");

        Thread t = new Thread(() -> {
            // Resolve city name from destination
            String cityName = acc.getDestinationName();
            if (cityName == null || cityName.isEmpty()) {
                // Try to load from DB
                try {
                    if (acc.getDestinationId() > 0) {
                        Destination dest = destinationService.getById(acc.getDestinationId());
                        if (dest != null) cityName = dest.getName();
                    }
                } catch (Exception ignored) {}
            }
            if (cityName == null || cityName.isEmpty()) cityName = acc.getName();

            final String city = cityName;
            PriceScraperService.PriceInsight insight = priceScraperService.scrapeAveragePrice(city);

            Platform.runLater(() -> {
                if (insight != null) {
                    priceHintTitle.setText("💡 Market Price Intelligence — " + city);
                    priceHintText.setText(
                        insight.summary() + "\n" +
                        "Set your room price within this range to stay competitive.");
                } else {
                    priceHintTitle.setText("💡 Market Price Intelligence");
                    priceHintText.setText(
                        "Could not retrieve market data. " +
                        "Price your room based on local costs and competition.");
                }
            });
        });
        t.setDaemon(true);
        t.start();
    }

    private void loadAccommodations() {
        try {
            List<Accommodation> accommodations = accommodationService.getAll();
            accommodationCombo.getItems().addAll(accommodations);
        } catch (SQLException e) {
            showError("Error loading accommodations: " + e.getMessage());
        }
    }

    public void setRoom(Room room) {
        this.room = room;

        if (room != null) {
            // Edit mode
            titleLabel.setText("Edit Room");

            // Set accommodation
            if (room.getAccommodationId() != 0) {
                for (Accommodation a : accommodationCombo.getItems()) {
                    if (a.getId() == room.getAccommodationId()) {
                        accommodationCombo.setValue(a);
                        break;
                    }
                }
            }

            roomNumberField.setText(String.valueOf(room.getRoomNumber()));
            capacityCombo.setValue(room.getCapacity());
            priceField.setText(room.getPrice().toString());
            availableCheck.setSelected(room.isAvailable());

            // Trigger price hint for the pre-selected accommodation
            if (accommodationCombo.getValue() != null) {
                triggerPriceScraping(accommodationCombo.getValue());
            }
        } else {
            // Add mode
            titleLabel.setText("Add Room");
            availableCheck.setSelected(true); // Default available
        }
    }

    public void setOnSaveCallback(Runnable callback) {
        this.onSaveCallback = callback;
    }

    private void handleSave() {
        if (!validateForm()) {
            return;
        }

        try {
            // 🔥 FIX: Check for duplicate room number in same accommodation
            int newRoomNumber = Integer.parseInt(roomNumberField.getText().trim());
            int accommodationId = accommodationCombo.getValue().getId();

            // If editing, check if room number changed
            boolean isDuplicate = false;
            if (room != null && room.getId() != 0) {
                // Editing existing room - allow if same room number
                if (room.getRoomNumber() != newRoomNumber || room.getAccommodationId() != accommodationId) {
                    // Room number or accommodation changed - check for duplicates
                    isDuplicate = checkDuplicateRoom(accommodationId, newRoomNumber, room.getId());
                }
            } else {
                // Adding new room - check for any duplicate
                isDuplicate = checkDuplicateRoom(accommodationId, newRoomNumber, 0);
            }

            if (isDuplicate) {
                showError("Room " + newRoomNumber + " already exists in " + accommodationCombo.getValue().getName() + "!\nPlease use a different room number.");
                return;
            }

            if (room == null) {
                room = new Room();
            }

            room.setAccommodationId(accommodationId);
            room.setRoomNumber(newRoomNumber);
            room.setCapacity(capacityCombo.getValue());
            room.setPrice(new BigDecimal(priceField.getText().trim()));
            room.setAvailable(availableCheck.isSelected());

            if (room.getId() == 0) {
                roomService.insert(room);
            } else {
                roomService.update(room);
            }

            if (onSaveCallback != null) {
                onSaveCallback.run();
            }
            closeWindow();

        } catch (NumberFormatException e) {
            showError("Invalid number format. Please check room number and price.");
        } catch (SQLException e) {
            showError("Database error: " + e.getMessage());
        }
    }

    /**
     * 🔥 NEW METHOD: Check if room number already exists in accommodation
     * @param accommodationId The accommodation to check
     * @param roomNumber The room number to check
     * @param excludeRoomId Room ID to exclude (for editing) - 0 means check all
     * @return true if duplicate exists, false if OK
     */
    private boolean checkDuplicateRoom(int accommodationId, int roomNumber, int excludeRoomId) throws SQLException {
        List<Room> allRooms = roomService.getAll();
        for (Room r : allRooms) {
            // Skip the current room when editing
            if (excludeRoomId != 0 && r.getId() == excludeRoomId) {
                continue;
            }
            // Check if same accommodation and same room number
            if (r.getAccommodationId() == accommodationId && r.getRoomNumber() == roomNumber) {
                return true; // Duplicate found!
            }
        }
        return false; // No duplicate
    }

    private boolean validateForm() {
        StringBuilder errors = new StringBuilder();

        if (accommodationCombo.getValue() == null) {
            errors.append("• Accommodation is required\n");
        }

        if (roomNumberField.getText() == null || roomNumberField.getText().trim().isEmpty()) {
            errors.append("• Room number is required\n");
        } else {
            try {
                int roomNum = Integer.parseInt(roomNumberField.getText().trim());
                if (roomNum <= 0) {
                    errors.append("• Room number must be positive\n");
                }
            } catch (NumberFormatException e) {
                errors.append("• Room number must be a valid integer\n");
            }
        }

        if (capacityCombo.getValue() == null) {
            errors.append("• Capacity is required\n");
        }

        if (priceField.getText() == null || priceField.getText().trim().isEmpty()) {
            errors.append("• Price is required\n");
        } else {
            try {
                java.math.BigDecimal price = new BigDecimal(priceField.getText().trim());
                if (price.signum() < 0) {
                    errors.append("• Price cannot be negative\n");
                }
            } catch (NumberFormatException e) {
                errors.append("• Price must be a valid number\n");
            }
        }

        if (errors.length() > 0) {
            showError(errors.toString());
            return false;
        }

        return true;
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }

    private void closeWindow() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }
}