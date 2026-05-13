package tn.esprit.controllers;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import tn.esprit.entities.Reservation;
import tn.esprit.entities.Voyage;
import tn.esprit.services.ReservationService;
import tn.esprit.services.ReservationValidator;
import tn.esprit.services.VoyageService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class ReservationFormController {

    @FXML private Label titleLabel;
    @FXML private VBox errorBox;
    @FXML private VBox errorMessagesContainer;

    @FXML private ComboBox<Voyage> voyageCombo;
    @FXML private Label voyageError;

    @FXML private TextField nbPersonnesField;
    @FXML private Label nbPersonnesError;

    @FXML private ComboBox<String> paiementCombo;
    @FXML private Label paiementError;

    private ReservationService reservationService;
    private VoyageService voyageService;
    private Reservation currentReservation;
    private ReservationController parentController;

    @FXML
    public void initialize() {
        reservationService = new ReservationService();
        voyageService = new VoyageService();

        paiementCombo.setItems(FXCollections.observableArrayList(
                "Cash",
                "Carte bancaire",
                "Chèque",
                "En ligne"
        ));

        loadVoyages();
    }

    public void setParentController(ReservationController parent) {
        this.parentController = parent;
    }

    public void setReservation(Reservation r) {
        this.currentReservation = r;
        if (r == null) {
            titleLabel.setText("Créer une réservation");
        } else {
            titleLabel.setText("Modifier la réservation #" + r.getId());
            nbPersonnesField.setText(String.valueOf(r.getNbPersonnes()));
            paiementCombo.setValue(r.getPaiement());
            
            // Select the voyage
            for (Voyage v : voyageCombo.getItems()) {
                if (v.getId() == r.getVoyageId()) {
                    voyageCombo.setValue(v);
                    break;
                }
            }
        }
    }

    private void loadVoyages() {
        try {
            List<Voyage> voyages = voyageService.findAll();
            voyageCombo.setItems(FXCollections.observableArrayList(voyages));

            voyageCombo.setConverter(new StringConverter<Voyage>() {
                @Override
                public String toString(Voyage v) {
                    return v != null ? (v.getDestination() + " — " + v.getPrice() + " DT") : "Choisissez un voyage";
                }

                @Override
                public Voyage fromString(String string) {
                    return null;
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleSave() {
        clearErrors();

        Reservation r = (currentReservation == null) ? new Reservation() : currentReservation;

        // Auto-fields
        if (currentReservation == null) {
            r.setDate(LocalDate.now());
            r.setStatut("En attente");
        }

        Voyage selectedVoyage = voyageCombo.getValue();
        r.setVoyageId(selectedVoyage != null ? selectedVoyage.getId() : 0);
        r.setPaiement(paiementCombo.getValue() != null ? paiementCombo.getValue() : "");

        int nbPersonnes = 0;
        try {
            nbPersonnes = ReservationValidator.parseNbPersonnes(nbPersonnesField.getText());
            r.setNbPersonnes(nbPersonnes);
        } catch (IllegalArgumentException e) {
            r.setNbPersonnes(0); // Will trigger Validator error
        }

        // Calculate total
        if (selectedVoyage != null && r.getNbPersonnes() > 0) {
            double basePrice = selectedVoyage.getPrice();
            double total = basePrice * r.getNbPersonnes();

            // --- MÉTIER AVANCÉ : Algorithme de promotion & Yield Management ---
            // 1. Réduction de 15% pour les grands groupes (>= 4 personnes)
            if (r.getNbPersonnes() >= 4) {
                total = total * 0.85;
            }
            // 2. Majoration de 20% "Dernière minute" si le voyage est dans moins de 5 jours
            if (selectedVoyage.getStartDate() != null) {
                LocalDateTime fiveDaysFromNow = LocalDateTime.now().plusDays(5);
                if (fiveDaysFromNow.isAfter(selectedVoyage.getStartDate())) {
                    total = total * 1.20; 
                }
            }
            r.setTotal(total);
        }

        Map<String, String> errors = ReservationValidator.validate(r);
        if (!errors.isEmpty()) {
            showErrors(errors);
            return;
        }

        try {
            if (reservationService.isDuplicate(r)) {
                // If it is a duplicate, add an error programmatically and return
                errors.put("global", "Une réservation identique (même voyage, même date, même nombre de personnes) existe déjà.");
                showErrors(errors);
                return;
            }

            if (currentReservation == null) {
                reservationService.create(r);
            } else {
                reservationService.update(r);
            }
            if (parentController != null) {
                parentController.refreshTable();
            }
            closeWindow();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private void closeWindow() {
        Stage stage = (Stage) nbPersonnesField.getScene().getWindow();
        stage.close();
    }

    private void clearErrors() {
        errorBox.setVisible(false);
        errorBox.setManaged(false);
        errorMessagesContainer.getChildren().clear();

        voyageError.setVisible(false);
        nbPersonnesError.setVisible(false);
        paiementError.setVisible(false);
        
        voyageError.setManaged(false);
        nbPersonnesError.setManaged(false);
        paiementError.setManaged(false);
    }

    private void showErrors(Map<String, String> errors) {
        errorBox.setVisible(true);
        errorBox.setManaged(true);

        for (Map.Entry<String, String> entry : errors.entrySet()) {
            Label errLabel = new Label("• " + entry.getValue());
            errLabel.setStyle("-fx-text-fill: #b91c1c;");
            errorMessagesContainer.getChildren().add(errLabel);

            switch (entry.getKey()) {
                case "voyageId":
                    voyageError.setText(entry.getValue());
                    voyageError.setVisible(true);
                    voyageError.setManaged(true);
                    break;
                case "nbPersonnes":
                    nbPersonnesError.setText(entry.getValue());
                    nbPersonnesError.setVisible(true);
                    nbPersonnesError.setManaged(true);
                    break;
                case "paiement":
                    paiementError.setText(entry.getValue());
                    paiementError.setVisible(true);
                    paiementError.setManaged(true);
                    break;
            }
        }
    }
}
