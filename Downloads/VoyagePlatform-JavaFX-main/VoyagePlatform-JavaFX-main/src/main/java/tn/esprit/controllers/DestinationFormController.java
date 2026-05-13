package tn.esprit.controllers;

import tn.esprit.entities.Destination;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import tn.esprit.services.DestinationService;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

public class DestinationFormController {

    @FXML private Label titleLabel;
    @FXML private TextField nameField;
    @FXML private ComboBox<String> countryCombo;
    @FXML private TextArea descriptionArea;
    @FXML private Label imageLabel;
    @FXML private ImageView imagePreview;
    @FXML private Button browseButton;
    @FXML private Label errorLabel;
    @FXML private Button saveButton;

    private DestinationService destinationService;
    private DestinationsListController listController;
    private Destination currentDestination;
    private File selectedImageFile;

    private ObservableList<String> allCountries;
    private static final String UPLOAD_DIR = "src/main/resources/images/destinations/";

    private static final List<String> COUNTRIES = Arrays.asList(
            "Afghanistan", "Albania", "Algeria", "Andorra", "Angola", "Antigua and Barbuda",
            "Argentina", "Armenia", "Australia", "Austria", "Azerbaijan", "Bahamas", "Bahrain",
            "Bangladesh", "Barbados", "Belarus", "Belgium", "Belize", "Benin", "Bhutan",
            "Bolivia", "Bosnia and Herzegovina", "Botswana", "Brazil", "Brunei", "Bulgaria",
            "Burkina Faso", "Burundi", "Cambodia", "Cameroon", "Canada", "Cape Verde",
            "Central African Republic", "Chad", "Chile", "China", "Colombia", "Comoros",
            "Congo", "Costa Rica", "Croatia", "Cuba", "Cyprus", "Czech Republic",
            "Denmark", "Djibouti", "Dominica", "Dominican Republic", "Ecuador", "Egypt",
            "El Salvador", "Equatorial Guinea", "Eritrea", "Estonia", "Ethiopia", "Fiji",
            "Finland", "France", "Gabon", "Gambia", "Georgia", "Germany", "Ghana",
            "Greece", "Grenada", "Guatemala", "Guinea", "Guinea-Bissau", "Guyana", "Haiti",
            "Honduras", "Hungary", "Iceland", "India", "Indonesia", "Iran", "Iraq",
            "Ireland", "Israel", "Italy", "Jamaica", "Japan", "Jordan", "Kazakhstan",
            "Kenya", "Kiribati", "Korea, North", "Korea, South", "Kosovo", "Kuwait",
            "Kyrgyzstan", "Laos", "Latvia", "Lebanon", "Lesotho", "Liberia", "Libya",
            "Liechtenstein", "Lithuania", "Luxembourg", "Madagascar", "Malawi", "Malaysia",
            "Maldives", "Mali", "Malta", "Marshall Islands", "Mauritania", "Mauritius",
            "Mexico", "Micronesia", "Moldova", "Monaco", "Mongolia", "Montenegro",
            "Morocco", "Mozambique", "Myanmar", "Namibia", "Nauru", "Nepal", "Netherlands",
            "New Zealand", "Nicaragua", "Niger", "Nigeria", "North Macedonia", "Norway",
            "Oman", "Pakistan", "Palau", "Palestine", "Panama", "Papua New Guinea",
            "Paraguay", "Peru", "Philippines", "Poland", "Portugal", "Qatar", "Romania",
            "Russia", "Rwanda", "Saint Kitts and Nevis", "Saint Lucia",
            "Saint Vincent and the Grenadines", "Samoa", "San Marino", "Sao Tome and Principe",
            "Saudi Arabia", "Senegal", "Serbia", "Seychelles", "Sierra Leone", "Singapore",
            "Slovakia", "Slovenia", "Solomon Islands", "Somalia", "South Africa",
            "South Sudan", "Spain", "Sri Lanka", "Sudan", "Suriname", "Sweden",
            "Switzerland", "Syria", "Taiwan", "Tajikistan", "Tanzania", "Thailand",
            "Timor-Leste", "Togo", "Tonga", "Trinidad and Tobago", "Tunisia", "Turkey",
            "Turkmenistan", "Tuvalu", "Uganda", "Ukraine", "United Arab Emirates",
            "United Kingdom", "United States", "Uruguay", "Uzbekistan", "Vanuatu",
            "Vatican City", "Venezuela", "Vietnam", "Yemen", "Zambia", "Zimbabwe"
    );

    public DestinationFormController() {
        this.destinationService = new DestinationService();
    }

    @FXML
    public void initialize() {
        allCountries = FXCollections.observableArrayList(COUNTRIES);
        countryCombo.setItems(allCountries);
        countryCombo.setPromptText("Select or type country...");
        countryCombo.setEditable(true);

        TextField editor = countryCombo.getEditor();
        editor.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.isEmpty()) {
                countryCombo.setItems(allCountries);
            } else {
                List<String> filtered = allCountries.stream()
                        .filter(c -> c.toLowerCase().contains(newVal.toLowerCase()))
                        .collect(Collectors.toList());
                countryCombo.setItems(FXCollections.observableArrayList(filtered));
                if (!filtered.isEmpty()) {
                    countryCombo.show();
                }
                Optional<String> exact = allCountries.stream()
                        .filter(c -> c.equalsIgnoreCase(newVal.trim()))
                        .findFirst();
                exact.ifPresent(s -> countryCombo.getSelectionModel().select(s));
            }
        });

        countryCombo.setOnAction(e -> {
            String selected = countryCombo.getSelectionModel().getSelectedItem();
            if (selected != null) {
                countryCombo.getEditor().setText(selected);
            }
        });

        setupDragAndDrop();
        saveButton.setOnAction(this::handleSave);
        browseButton.setOnAction(this::handleBrowse);
    }

    public void setListController(DestinationsListController controller) {
        this.listController = controller;
    }

    public void setDestination(Destination destination) {
        this.currentDestination = destination;
        titleLabel.setText("Edit Destination");
        nameField.setText(destination.getName());
        countryCombo.getEditor().setText(destination.getCountry());
        descriptionArea.setText(destination.getDescription());
        if (destination.getImageName() != null && !destination.getImageName().isEmpty()) {
            imageLabel.setText(destination.getImageName());
            loadImagePreview(destination.getImageName());
        }
    }

    @FXML
    public void handleSave(ActionEvent event) {
        if (!validateInputs()) return;

        try {
            String imageName = null;
            if (selectedImageFile != null) {
                imageName = saveImageFile(selectedImageFile);
            } else if (currentDestination != null) {
                imageName = currentDestination.getImageName();
            }

            String selectedCountry = countryCombo.getEditor().getText().trim();

            if (currentDestination == null) {
                Destination newDest = new Destination();
                newDest.setName(nameField.getText().trim());
                newDest.setCountry(selectedCountry);
                newDest.setDescription(descriptionArea.getText().trim());
                newDest.setImageName(imageName);
                destinationService.insert(newDest);
                showSuccess("Destination added successfully!");
            } else {
                currentDestination.setName(nameField.getText().trim());
                currentDestination.setCountry(selectedCountry);
                currentDestination.setDescription(descriptionArea.getText().trim());
                currentDestination.setImageName(imageName);
                destinationService.update(currentDestination);
                showSuccess("Destination updated successfully!");
            }

            if (listController != null) listController.refreshTable();
            closeForm();

        } catch (SQLException e) {
            showError("Database error: " + e.getMessage());
        } catch (IOException e) {
            showError("Error saving image: " + e.getMessage());
        }
    }

    @FXML
    public void handleBrowse(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Choose Image");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.jpg", "*.jpeg", "*.png", "*.gif", "*.webp"));
        File file = fileChooser.showOpenDialog(saveButton.getScene().getWindow());
        if (file != null) setSelectedImage(file);
    }

    private void setupDragAndDrop() {
        imagePreview.setOnDragOver(event -> {
            if (event.getGestureSource() != imagePreview && event.getDragboard().hasFiles()) {
                event.acceptTransferModes(TransferMode.COPY);
            }
            event.consume();
        });
        imagePreview.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            if (db.hasFiles()) {
                File file = db.getFiles().get(0);
                if (isImageFile(file)) {
                    setSelectedImage(file);
                    success = true;
                } else {
                    showError("Please drop an image file (jpg, png, gif, webp)");
                }
            }
            event.setDropCompleted(success);
            event.consume();
        });
    }

    private void setSelectedImage(File file) {
        this.selectedImageFile = file;
        imageLabel.setText(file.getName());
        try {
            Image image = new Image(file.toURI().toString(), 200, 150, true, true);
            imagePreview.setImage(image);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private boolean isImageFile(File file) {
        String name = file.getName().toLowerCase();
        return name.endsWith(".jpg") || name.endsWith(".jpeg") ||
                name.endsWith(".png") || name.endsWith(".gif") || name.endsWith(".webp");
    }

    private String saveImageFile(File sourceFile) throws IOException {
        Path uploadPath = Paths.get(UPLOAD_DIR);
        if (!Files.exists(uploadPath)) Files.createDirectories(uploadPath);
        String originalName = sourceFile.getName();
        String extension = originalName.substring(originalName.lastIndexOf("."));
        String newName = System.currentTimeMillis() + "_" + originalName;
        Path targetPath = uploadPath.resolve(newName);
        Files.copy(sourceFile.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        return newName;
    }

    private void loadImagePreview(String imageName) {
        try {
            Path imagePath = Paths.get(UPLOAD_DIR, imageName);
            if (Files.exists(imagePath)) {
                Image image = new Image(imagePath.toUri().toString(), 200, 150, true, true);
                imagePreview.setImage(image);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private boolean validateInputs() {
        String name = nameField.getText().trim();
        String countryInput = countryCombo.getEditor().getText().trim();

        if (name.isEmpty()) {
            showError("Name is required!");
            nameField.requestFocus();
            return false;
        }
        if (countryInput.isEmpty()) {
            showError("Country is required!");
            countryCombo.requestFocus();
            return false;
        }
        Optional<String> matched = allCountries.stream()
                .filter(c -> c.equalsIgnoreCase(countryInput))
                .findFirst();
        if (!matched.isPresent()) {
            showError("Please choose a country from the list.");
            countryCombo.requestFocus();
            return false;
        }
        countryCombo.getEditor().setText(matched.get());
        return true;
    }

    private void showError(String message) {
        errorLabel.setText("⚠️ " + message);
        errorLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 13px;");
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void showSuccess(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Success");
        alert.setHeaderText(null);
        alert.setContentText("✅ " + message);
        alert.showAndWait();
    }

    private void closeForm() {
        Stage stage = (Stage) saveButton.getScene().getWindow();
        stage.close();
    }
}