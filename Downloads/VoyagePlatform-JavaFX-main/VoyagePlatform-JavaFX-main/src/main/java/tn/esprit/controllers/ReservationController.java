package tn.esprit.controllers;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import tn.esprit.entities.Reservation;
import tn.esprit.services.ReservationService;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class ReservationController {

    // ===== TABLE =====
    @FXML private TableView<Reservation> reservationTable;

    @FXML private TableColumn<Reservation, Integer> colId;
    @FXML private TableColumn<Reservation, Integer> colVoyageId;
    @FXML private TableColumn<Reservation, LocalDate> colDate;
    @FXML private TableColumn<Reservation, Integer> colNbPersonnes;
    @FXML private TableColumn<Reservation, String> colStatus;
    @FXML private TableColumn<Reservation, String> colPaiement;
    @FXML private TableColumn<Reservation, Double> colTotal;

    // ===== UI =====
    @FXML private Label countLabel;
    @FXML private TextField searchField;

    // ===== SERVICE =====
    private ReservationService reservationService;

    // ===== INITIALIZATION =====
    @FXML
    public void initialize() {
        reservationService = new ReservationService();

        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colVoyageId.setCellValueFactory(new PropertyValueFactory<>("voyageId"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colNbPersonnes.setCellValueFactory(new PropertyValueFactory<>("nbPersonnes"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("statut"));
        colPaiement.setCellValueFactory(new PropertyValueFactory<>("paiement"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));

        loadReservations();
    }

    private void loadReservations() {
        try {
            List<Reservation> list = reservationService.findAll();
            reservationTable.setItems(FXCollections.observableArrayList(list));
            countLabel.setText(reservationService.getStatsSummary());
        } catch (SQLException e) {
            e.printStackTrace();
            String columns = "Erreur SQL.\n";
            try {
                java.sql.Connection c = tn.esprit.utils.DatabaseConnection.getInstance().getConnection();
                java.sql.DatabaseMetaData meta = c.getMetaData();
                java.sql.ResultSet rs = meta.getColumns(null, null, "reservation", null);
                columns += "Colonnes trouvées dans la BD:\n";
                while(rs.next()) {
                    columns += "- " + rs.getString("COLUMN_NAME") + "\n";
                }
            } catch (Exception ex) {}

            showError("Erreur SQL", e.getMessage() + "\n\n" + columns);
        }
    }

    public void refreshTable() {
        loadReservations();
    }

    // ===== ACTIONS =====

    @FXML
    private void handleRefresh() {
        searchField.clear();
        loadReservations();
    }

    @FXML
    private void handleNew() {
        openForm(null);
    }

    @FXML
    private void handleEdit() {
        Reservation selected = reservationTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showWarning("Sélection requise", "Veuillez sélectionner une réservation à modifier.");
            return;
        }
        openForm(selected);
    }

    @FXML
    private void handleDelete() {
        Reservation selected = reservationTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showWarning("Sélection requise", "Veuillez sélectionner une réservation à supprimer.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmation");
        confirm.setHeaderText(null);
        confirm.setContentText("Êtes-vous sûr de vouloir supprimer cette réservation ?");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                reservationService.delete(selected.getId());
                loadReservations();
            } catch (SQLException e) {
                showError("Erreur", "Impossible de supprimer la réservation.");
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void handleSearch() {
        String query = searchField.getText();
        if (query == null || query.isBlank()) {
            loadReservations();
            return;
        }

        try {
            List<Reservation> list = reservationService.search(query);
            reservationTable.setItems(FXCollections.observableArrayList(list));
            countLabel.setText(list.size() + " réservation(s) trouvée(s)");
        } catch (SQLException e) {
            showError("Erreur", "Recherche échouée.");
        }
    }

    // ===== UI HELPERS =====

    private void openForm(Reservation r) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/ReservationForm.fxml"));
            Parent root = loader.load();

            ReservationFormController formCtrl = loader.getController();
            formCtrl.setParentController(this);
            formCtrl.setReservation(r);

            Stage stage = new Stage();
            stage.setTitle(r == null ? "Nouvelle Réservation" : "Modifier Réservation");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root, 500, 400));
            stage.showAndWait();

        } catch (IOException e) {
            showError("Erreur FXML", "Impossible d'ouvrir le formulaire.");
            e.printStackTrace();
        }
    }

    private void showWarning(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}