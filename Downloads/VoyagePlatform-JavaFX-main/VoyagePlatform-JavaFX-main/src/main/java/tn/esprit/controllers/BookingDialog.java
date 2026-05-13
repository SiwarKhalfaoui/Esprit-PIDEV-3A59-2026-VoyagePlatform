package tn.esprit.controllers;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import tn.esprit.entities.Reservation;
import tn.esprit.entities.TransportSchedule;
import tn.esprit.services.ReservationService;
import tn.esprit.services.TransportService;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Dialog for booking a transport schedule.
 * Shows available schedules, lets user pick seats, calculates total.
 */
public class BookingDialog {

    private static final DateTimeFormatter D_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter T_FMT = DateTimeFormatter.ofPattern("HH:mm");

    /**
     * Opens the booking dialog.
     * @param transportId The ID of the transport being booked
     * @param pricePerSeat The price per seat to calculate total
     * @return Optional.empty() if cancelled, Optional.of(reservation) if successful
     */
    public static Optional<Reservation> show(int transportId, double pricePerSeat) {
        Dialog<Reservation> dialog = new Dialog<>();
        dialog.setTitle("Réserver un transport");
        dialog.setHeaderText("Choisissez un horaire et le nombre de places");
        dialog.setResizable(true);

        ButtonType bookBtn = new ButtonType("  Confirmer la réservation", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(bookBtn, ButtonType.CANCEL);
        dialog.getDialogPane().setMinWidth(500);
        dialog.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);

        // ── Fetch schedules ───────────────────────────────────────────────
        List<TransportSchedule> availableSchedules;
        try {
            TransportService transportService = new TransportService();
            availableSchedules = transportService.findAvailableSchedules(transportId);
        } catch (SQLException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Erreur");
            alert.setHeaderText("Impossible de charger les horaires");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
            return Optional.empty();
        }

        if (availableSchedules.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Aucun horaire");
            alert.setHeaderText("Aucun horaire disponible pour ce transport.");
            alert.setContentText("Les horaires futurs avec des places disponibles s'affichent ici.");
            alert.showAndWait();
            return Optional.empty();
        }

        // ── Schedule ComboBox
        ComboBox<TransportSchedule> scheduleCombo = new ComboBox<>();
        scheduleCombo.setItems(FXCollections.observableArrayList(availableSchedules));
        scheduleCombo.setMaxWidth(Double.MAX_VALUE);

        // Custom string representation for the combo box
        scheduleCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(TransportSchedule s, boolean empty) {
                super.updateItem(s, empty);
                if (empty || s == null) {
                    setText(null);
                } else {
                    String date = s.getDepartureDate() != null ? s.getDepartureDate().format(D_FMT) : "";
                    String depTime = s.getDepartureTime() != null ? s.getDepartureTime().format(T_FMT) : "";
                    String arrTime = s.getArrivalTime() != null ? s.getArrivalTime().format(T_FMT) : "";
                    setText(String.format(" %s  |   %s → %s  |   %d places",
                            date, depTime, arrTime, s.getAvailableSeats()));
                }
            }
        });
        scheduleCombo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(TransportSchedule s, boolean empty) {
                super.updateItem(s, empty);
                if (empty || s == null) {
                    setText(null);
                } else {
                    String date = s.getDepartureDate() != null ? s.getDepartureDate().format(D_FMT) : "";
                    String depTime = s.getDepartureTime() != null ? s.getDepartureTime().format(T_FMT) : "";
                    setText(String.format("📅 %s à %s", date, depTime));
                }
            }
        });
        scheduleCombo.getSelectionModel().selectFirst();

        // ── Number of seats
        TextField seatsField = new TextField("1");
        seatsField.setPrefWidth(100);
        seatsField.textProperty().addListener((obs, old, val) -> {
            if (!val.matches("\\d{0,3}")) seatsField.setText(old);
        });

        // ── Info labels
        Label priceLabel = new Label(String.format("Prix unitaire : %.2f TND", pricePerSeat));
        priceLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f766e;");

        Label totalLabel = new Label(String.format("Total : %.2f TND", pricePerSeat));
        totalLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #1e1b4b;");

        Label availableLabel = new Label();
        availableLabel.setStyle("-fx-text-fill: #6b7280; -fx-font-size: 12px;");

        // Update total and available seats when selection changes
        Runnable updateInfo = () -> {
            TransportSchedule selected = scheduleCombo.getValue();
            if (selected != null) {
                availableLabel.setText("Places disponibles pour cet horaire : " + selected.getAvailableSeats());
            }
            try {
                int seats = Integer.parseInt(seatsField.getText().trim());
                if (seats > 0) {
                    totalLabel.setText(String.format("Total : %.2f TND", pricePerSeat * seats));
                } else {
                    totalLabel.setText("Total : 0.00 TND");
                }
            } catch (NumberFormatException e) {
                totalLabel.setText("Total : — TND");
            }
        };

        scheduleCombo.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> updateInfo.run());
        seatsField.textProperty().addListener((obs, o, n) -> updateInfo.run());
        updateInfo.run();

        // ── Error label
        Label errorLbl = new Label();
        errorLbl.setStyle("-fx-text-fill:#dc2626;-fx-font-size:12px;");
        errorLbl.setWrapText(true);
        errorLbl.setMaxWidth(460);

        // ── Layout
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(14);
        grid.setPadding(new Insets(20, 24, 10, 24));

        grid.add(new Label("  Choisir un horaire"), 0, 0);
        grid.add(scheduleCombo, 1, 0);

        grid.add(new Label("  Nombre de places"), 0, 1);
        grid.add(seatsField, 1, 1);

        grid.add(priceLabel, 0, 2, 2, 1);
        grid.add(totalLabel, 0, 3, 2, 1);
        grid.add(availableLabel, 0, 4, 2, 1);
        grid.add(errorLbl, 0, 5, 2, 1);

        // Style labels
        for (int i = 0; i < 5; i++) {
            if (grid.getChildren().get(i) instanceof Label lbl && i != 2 && i != 3) {
                lbl.setStyle("-fx-text-fill:#374151;-fx-font-size:13px;");
            }
        }

        dialog.getDialogPane().setContent(grid);

        // ── Validation on OK click ────────────────────────────────────────
        javafx.scene.Node okButton = dialog.getDialogPane().lookupButton(bookBtn);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            errorLbl.setText("");
            seatsField.setStyle("");

            TransportSchedule selected = scheduleCombo.getValue();
            if (selected == null) {
                errorLbl.setText("⚠  Veuillez sélectionner un horaire.");
                event.consume();
                return;
            }

            int seats;
            try {
                seats = Integer.parseInt(seatsField.getText().trim());
                if (seats < 1) {
                    errorLbl.setText("⚠  Vous devez réserver au moins 1 place.");
                    seatsField.setStyle("-fx-border-color:#ef4444;-fx-border-width:2;-fx-border-radius:6;");
                    event.consume();
                    return;
                }
            } catch (NumberFormatException e) {
                errorLbl.setText("⚠  Nombre de places invalide.");
                seatsField.setStyle("-fx-border-color:#ef4444;-fx-border-width:2;-fx-border-radius:6;");
                event.consume();
                return;
            }

            if (seats > selected.getAvailableSeats()) {
                errorLbl.setText("⚠  Seulement " + selected.getAvailableSeats() + " place(s) disponible(s) pour cet horaire.");
                seatsField.setStyle("-fx-border-color:#ef4444;-fx-border-width:2;-fx-border-radius:6;");
                event.consume();
            }
        });

        // ── Result converter (calls the service)
        dialog.setResultConverter(btn -> {
            if (btn != bookBtn) return null;

            TransportSchedule selected = scheduleCombo.getValue();
            if (selected == null) return null;

            int seats = Integer.parseInt(seatsField.getText().trim());

            Reservation r = new Reservation();
            r.setTransportId(transportId);
            r.setScheduleId(selected.getId());
            r.setUserId(1);
            r.setNbPlaces(seats);

            // Execute the booking transaction
            try {
                ReservationService service = new ReservationService();
                service.book(r); // This checks seats, decrements, and inserts
                return r;        // Return only if successful
            } catch (IllegalArgumentException e) {
                // Show service-level validation errors (e.g., race condition on seats)
                Platform.runLater(() -> {
                    Alert alert = new Alert(Alert.AlertType.WARNING);
                    alert.setTitle("Réservation échouée");
                    alert.setHeaderText("Impossible de réserver");
                    alert.setContentText(e.getMessage());
                    alert.showAndWait();
                });
                return null;
            } catch (SQLException e) {
                Platform.runLater(() -> {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Erreur base de données");
                    alert.setHeaderText("La réservation a échoué");
                    alert.setContentText(e.getMessage());
                    alert.showAndWait();
                });
                return null;
            }
        });

        return dialog.showAndWait();
    }
}