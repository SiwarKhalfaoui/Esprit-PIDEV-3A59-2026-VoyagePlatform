package tn.esprit.controllers;

import tn.esprit.entities.Accommodation;
import tn.esprit.entities.Amenity;
import tn.esprit.entities.Destination;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import tn.esprit.services.*;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.util.List;
import java.util.ResourceBundle;
import java.util.UUID;

public class AccommodationFormController implements Initializable {

    @FXML
    private Label titleLabel;

    @FXML
    private TextField nameField;

    @FXML
    private ComboBox<String> typeCombo;

    @FXML
    private ComboBox<Destination> destinationCombo;

    @FXML
    private TextField addressField;


    @FXML
    private TextField latitudeField;

    @FXML
    private TextField longitudeField;

    @FXML
    private ImageView imagePreview;

    @FXML
    private Label imageLabel;

    @FXML
    private Button browseButton;

    @FXML
    private Label errorLabel;

    @FXML
    private Button cancelButton;

    @FXML
    private Button saveButton;

    @FXML
    private Button btnPickMap;

    @FXML
    private FlowPane amenitiesFlowPane;

    // Price intelligence banner
    @FXML private HBox  priceHintBox;
    @FXML private Label priceHintTitle;
    @FXML private Label priceHintText;

    private AccommodationService accommodationService;
    private DestinationService destinationService;
    private AmenityService amenityService;
    private AccommodationAmenityService accommodationAmenityService;
    private final PriceScraperService priceScraperService = new PriceScraperService();

    private Accommodation accommodation;
    private Runnable onSaveCallback;
    private File selectedImageFile;
    private String existingImageName;
    private java.util.List<javafx.scene.control.CheckBox> amenityCheckBoxes = new java.util.ArrayList<>();

    // Accommodation types
    private static final String[] ACCOMMODATION_TYPES = {
            "Hotel", "Hostel", "Resort", "Boutique Hotel", "Motel",
            "Guest House", "Apartment", "Villa", "Cottage", "Camping"
    };

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        accommodationService = new AccommodationService();
        destinationService = new DestinationService();
        amenityService = new AmenityService();
        accommodationAmenityService = new AccommodationAmenityService();

        // Initialize type combo
        typeCombo.getItems().addAll(ACCOMMODATION_TYPES);

        // Load destinations
        loadDestinations();

        // Load amenities into FlowPane
        loadAmenities();

        // Setup destination combo display
        destinationCombo.setCellFactory(param -> new ListCell<Destination>() {
            @Override
            protected void updateItem(Destination item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getName() + " (" + item.getCountry() + ")");
                }
            }
        });

        destinationCombo.setButtonCell(new ListCell<Destination>() {
            @Override
            protected void updateItem(Destination item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText("Select destination...");
                } else {
                    setText(item.getName() + " (" + item.getCountry() + ")");
                }
            }
        });

        // Setup browse button
        browseButton.setOnAction(e -> handleBrowse());

        // Setup cancel button
        cancelButton.setOnAction(e -> closeWindow());

        // Setup save button
        saveButton.setOnAction(e -> handleSave());

        // Hide error initially
        errorLabel.setVisible(false);

        // Trigger price intelligence when destination is selected
        destinationCombo.valueProperty().addListener((obs, oldVal, newDest) -> {
            if (newDest != null) {
                triggerPriceScraping(newDest);
            }
        });
    }

    // ── Price Intelligence ────────────────────────────────────────────────────

    private void triggerPriceScraping(Destination dest) {
        // Show loading state
        priceHintBox.setVisible(true);
        priceHintBox.setManaged(true);
        priceHintTitle.setText("💡 Fetching market prices for " + dest.getName() + "…");
        priceHintText.setText("Scanning competitor listings, please wait…");

        // Run on background thread — never block the UI
        Thread t = new Thread(() -> {
            PriceScraperService.PriceInsight insight =
                    priceScraperService.scrapeAveragePrice(dest.getName());

            Platform.runLater(() -> {
                if (insight != null) {
                    priceHintTitle.setText("💡 Market Price Intelligence — " + dest.getName());
                    priceHintText.setText(
                        insight.summary() + "\n" +
                        "We recommend pricing your rooms in this range to stay competitive.");
                } else {
                    priceHintTitle.setText("💡 Market Price Intelligence");
                    priceHintText.setText(
                        "Could not retrieve live market data for " + dest.getName() +
                        ". Set your price based on your room costs and local knowledge.");
                }
            });
        });
        t.setDaemon(true);
        t.start();
    }

    private void loadAmenities() {
        try {
            java.util.List<Amenity> allAmenities = amenityService.getAll();
            for (Amenity a : allAmenities) {
                CheckBox cb = new CheckBox(a.getName());
                cb.setUserData(a);
                amenityCheckBoxes.add(cb);
                amenitiesFlowPane.getChildren().add(cb);
            }
        } catch (SQLException e) {
            e.printStackTrace(); // Handle error gracefully
        }
    }

    private void loadDestinations() {
        try {
            List<Destination> destinations = destinationService.getAll();
            destinationCombo.getItems().addAll(destinations);
        } catch (SQLException e) {
            showError("Error loading destinations: " + e.getMessage());
        }
    }

    public void setAccommodation(Accommodation accommodation) {
        this.accommodation = accommodation;

        if (accommodation != null) {
            // Edit mode
            titleLabel.setText("Edit Accommodation");

            nameField.setText(accommodation.getName());
            typeCombo.setValue(accommodation.getType());
            addressField.setText(accommodation.getAddress());


            // Set destination by ID - LOOKUP in combo
            if (accommodation.getDestinationId() != 0) {
                for (Destination d : destinationCombo.getItems()) {
                    if (d.getId() == accommodation.getDestinationId()) {
                        destinationCombo.setValue(d);
                        break;
                    }
                }
            }

            // Set coordinates - ROBUST CHECKING
            if (accommodation.getLatitude() != 0.0f) {
                latitudeField.setText(String.valueOf(accommodation.getLatitude()));
            }
            if (accommodation.getLongitude() != 0.0f) {
                longitudeField.setText(String.valueOf(accommodation.getLongitude()));
            }

            // Load existing image
            existingImageName = accommodation.getImageName();
            if (existingImageName != null && !existingImageName.isEmpty()) {
                imageLabel.setText(existingImageName);
                loadImagePreview("uploads/accommodations/" + existingImageName);
            }

            // Check selected amenities
            try {
                java.util.List<Amenity> accAmenities = accommodationAmenityService.getAmenitiesForAccommodation(accommodation.getId());
                java.util.Set<Integer> amIds = new java.util.HashSet<>();
                for (Amenity a : accAmenities) amIds.add(a.getId());
                for (CheckBox cb : amenityCheckBoxes) {
                    Amenity a = (Amenity) cb.getUserData();
                    if (amIds.contains(a.getId())) {
                        cb.setSelected(true);
                    }
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        } else {
            // Add mode
            titleLabel.setText("Add Accommodation");
            for (CheckBox cb : amenityCheckBoxes) cb.setSelected(false);
        }
    }

    public void setOnSaveCallback(Runnable callback) {
        this.onSaveCallback = callback;
    }

    // ── Map Picker ────────────────────────────────────────────────────────

    @FXML
    private void handlePickFromMap() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/tn/esprit/fxml/MapPicker.fxml"));
            Parent root = loader.load();
            MapPickerController mapCtrl = loader.getController();

            // Pre-center the map if coordinates already exist
            String latText = latitudeField.getText();
            String lonText = longitudeField.getText();
            if (latText != null && !latText.isBlank()
                    && lonText != null && !lonText.isBlank()) {
                try {
                    double lat = Double.parseDouble(latText.trim());
                    double lon = Double.parseDouble(lonText.trim());
                    mapCtrl.setInitialCoordinates(lat, lon);
                } catch (NumberFormatException ignored) {}
            }

            // Callback: when user confirms, fill the fields
            mapCtrl.setOnConfirm((lat, lon) -> {
                latitudeField.setText(String.format(java.util.Locale.US, "%.6f", lat));
                longitudeField.setText(String.format(java.util.Locale.US, "%.6f", lon));
            });

            Stage mapStage = new Stage(StageStyle.DECORATED);
            mapStage.setTitle("Pick Location — OpenStreetMap");
            mapStage.setScene(new Scene(root));
            mapStage.initModality(Modality.WINDOW_MODAL);
            mapStage.initOwner(btnPickMap.getScene().getWindow());
            mapStage.setResizable(true);
            mapStage.show();

        } catch (Exception e) {
            e.printStackTrace();
            showError("Could not open map picker: " + e.getMessage());
        }
    }

    private void handleBrowse() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Accommodation Image");

        // Filter for images
        FileChooser.ExtensionFilter extFilter = new FileChooser.ExtensionFilter(
                "Image files (*.jpg, *.jpeg, *.png, *.gif)",
                "*.jpg", "*.jpeg", "*.png", "*.gif"
        );
        fileChooser.getExtensionFilters().add(extFilter);

        Stage stage = (Stage) browseButton.getScene().getWindow();
        File file = fileChooser.showOpenDialog(stage);

        if (file != null) {
            selectedImageFile = file;
            imageLabel.setText(file.getName());
            loadImagePreview(file.getAbsolutePath());
        }
    }

    private void loadImagePreview(String path) {
        try {
            Image image = new Image("file:" + path, 200, 120, true, true);
            if (!image.isError()) {
                imagePreview.setImage(image);
            }
        } catch (Exception e) {
            // Image failed to load, ignore
        }
    }

    private void handleSave() {
        // Validation
        if (!validateForm()) {
            return;
        }

        try {
            // Handle image upload first
            String imageName = existingImageName;
            if (selectedImageFile != null) {
                imageName = saveImage(selectedImageFile);
            }

            // Create or update accommodation
            if (accommodation == null) {
                accommodation = new Accommodation();
            }

            accommodation.setName(nameField.getText().trim());
            accommodation.setType(typeCombo.getValue());
            accommodation.setAddress(addressField.getText().trim());
            accommodation.setPrice(BigDecimal.ZERO); // Dynamically updated by rooms
            accommodation.setDestinationId(destinationCombo.getValue().getId());
            accommodation.setImageName(imageName);

            // Generate slug from name
            String slug = nameField.getText().trim().toLowerCase()
                    .replaceAll("[^a-z0-9\\s-]", "")
                    .replaceAll("\\s+", "-")
                    .replaceAll("-+", "-");
            accommodation.setSlug(slug);

            // Coordinates (optional) - ROBUST PARSING WITH NULL/EMPTY CHECKS
            String latText = latitudeField.getText();
            String lonText = longitudeField.getText();

            // Parse latitude if not empty
            if (latText != null && !latText.trim().isEmpty()) {
                try {
                    float lat = Float.parseFloat(latText.trim());
                    accommodation.setLatitude((double) lat);
                } catch (NumberFormatException e) {
                    showError("Invalid latitude format. Please enter a valid number.");
                    return;
                }
            } else {
                accommodation.setLatitude(0.0); // Default value
            }

            // Parse longitude if not empty
            if (lonText != null && !lonText.trim().isEmpty()) {
                try {
                    float lon = Float.parseFloat(lonText.trim());
                    accommodation.setLongitude((double) lon);
                } catch (NumberFormatException e) {
                    showError("Invalid longitude format. Please enter a valid number.");
                    return;
                }
            } else {
                accommodation.setLongitude(0.0); // Default value
            }

            // Save to database
            if (accommodation.getId() == 0) {
                accommodationService.insert(accommodation);
            } else {
                accommodationService.update(accommodation);
            }

            // Save amenities relationship
            accommodationAmenityService.clearAmenitiesForAccommodation(accommodation.getId());
            for (CheckBox cb : amenityCheckBoxes) {
                if (cb.isSelected()) {
                    Amenity a = (Amenity) cb.getUserData();
                    accommodationAmenityService.addAmenityToAccommodation(accommodation.getId(), a.getId());
                }
            }

            // Callback and close
            if (onSaveCallback != null) {
                onSaveCallback.run();
            }
            closeWindow();

        } catch (NumberFormatException e) {
            showError("Invalid number format for price.");
        } catch (SQLException e) {
            showError("Database error: " + e.getMessage());
        } catch (IOException e) {
            showError("Error saving image: " + e.getMessage());
        }
    }

    private boolean validateForm() {
        StringBuilder errors = new StringBuilder();

        if (nameField.getText() == null || nameField.getText().trim().isEmpty()) {
            errors.append("• Name is required\n");
        }

        if (typeCombo.getValue() == null) {
            errors.append("• Type is required\n");
        }

        if (destinationCombo.getValue() == null) {
            errors.append("• Destination is required\n");
        }

        if (addressField.getText() == null || addressField.getText().trim().isEmpty()) {
            errors.append("• Address is required\n");
        }


        // Validate coordinates if provided (optional fields)
        String latText = latitudeField.getText();
        if (latText != null && !latText.trim().isEmpty()) {
            try {
                float lat = Float.parseFloat(latText.trim());
                if (lat < -90 || lat > 90) {
                    errors.append("• Latitude must be between -90 and 90\n");
                }
            } catch (NumberFormatException e) {
                errors.append("• Latitude must be a valid number\n");
            }
        }

        String lonText = longitudeField.getText();
        if (lonText != null && !lonText.trim().isEmpty()) {
            try {
                float lon = Float.parseFloat(lonText.trim());
                if (lon < -180 || lon > 180) {
                    errors.append("• Longitude must be between -180 and 180\n");
                }
            } catch (NumberFormatException e) {
                errors.append("• Longitude must be a valid number\n");
            }
        }

        if (errors.length() > 0) {
            showError(errors.toString());
            return false;
        }

        return true;
    }

    private String saveImage(File sourceFile) throws IOException {
        // Create uploads directory if not exists
        Path uploadDir = Paths.get("uploads/accommodations");
        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }

        // Generate unique filename
        String extension = sourceFile.getName().substring(sourceFile.getName().lastIndexOf("."));
        String newFileName = UUID.randomUUID().toString() + extension;

        Path targetPath = uploadDir.resolve(newFileName);
        Files.copy(sourceFile.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        return newFileName;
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