package tn.esprit.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox; // MISSING IMPORT ADDED
import javafx.stage.Stage;       // MISSING IMPORT ADDED
import tn.esprit.entities.Voyage;
import tn.esprit.services.VoyageService;
import tn.esprit.services.VoyageValidator;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class VoyageFormController {

    @FXML private Label headerLabel;
    @FXML private Label errorLabel;
    @FXML private HBox errorBox; // Now recognized

    @FXML private TextField destinationField;
    @FXML private TextField priceField;
    @FXML private ComboBox<String> deviseField;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private TextArea descriptionField;

    @FXML private Button btnSave;
    @FXML private Button btnCancel;

    private Voyage voyage;
    private VoyageService voyageService;
    private VoyageController parentController;

    @FXML
    public void initialize() {
        voyageService = new VoyageService();
        deviseField.getItems().addAll("TND", "EUR", "USD", "GBP", "CAD");
        deviseField.setValue("TND");
    }

    public void setVoyage(Voyage v) {
        this.voyage = v;
        if (v == null) return;

        headerLabel.setText("Modifier le voyage #" + v.getId());
        btnSave.setText("💾  Mettre à jour");

        destinationField.setText(v.getDestination());
        priceField.setText(String.valueOf(v.getPrice()));
        deviseField.setValue(v.getDeviseCible());
        startDatePicker.setValue(v.getStartDate() != null ? v.getStartDate().toLocalDate() : null);
        endDatePicker.setValue(v.getEndDate() != null ? v.getEndDate().toLocalDate() : null);
        descriptionField.setText(v.getDescription());
    }

    public void setParentController(VoyageController controller) {
        this.parentController = controller;
    }

    @FXML
    private void handleSave() {
        hideError();

        // 1. Basic Parsing
        String dest = destinationField.getText();
        String desc = descriptionField.getText();
        double price;
        try {
            price = Double.parseDouble(priceField.getText());
        } catch (NumberFormatException e) {
            showError("Le prix doit être un nombre valide.");
            return;
        }

        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();
        String devise = deviseField.getValue();

        // 2. Validations
        if (dest == null || dest.trim().isEmpty()) {
            showError("La destination est obligatoire.");
            return;
        }
        if (start == null) {
            showError("La date de début est obligatoire.");
            return;
        }
        if (end == null) {
            showError("La date de fin est obligatoire.");
            return;
        }
        if (end.isBefore(start)) {
            showError("La date de fin doit être après la date de début.");
            return;
        }
        if (price <= 0) {
            showError("Le prix doit être supérieur à 0.");
            return;
        }

        // 3. Build Object
        Voyage v = (voyage != null) ? voyage : new Voyage();
        v.setDestination(dest.trim());
        v.setPrice(price);
        v.setDeviseCible(devise != null ? devise : "TND");
        v.setStartDate(start.atStartOfDay());
        v.setEndDate(end.atTime(23, 59));
        v.setDescription(desc);

        // 4. Service Layer (Business Logic + DB)
        try {
            if (voyage == null) {
                // CREATE
                voyageService.create(v);
            } else {
                // UPDATE
                voyageService.update(v);
            }

            // Refresh parent list and close
            if (parentController != null) {
                parentController.loadVoyages();
            }
            closeWindow();

        } catch (SQLException e) {
            showError("Erreur base de données : " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private void showError(String msg) {
        errorLabel.setText("⚠  " + msg);
        errorBox.setVisible(true);
        errorBox.setManaged(true);
    }

    private void hideError() {
        errorBox.setVisible(false);
        errorBox.setManaged(false);
    }

    private void closeWindow() {
        ((Stage) btnCancel.getScene().getWindow()).close();
    }
}