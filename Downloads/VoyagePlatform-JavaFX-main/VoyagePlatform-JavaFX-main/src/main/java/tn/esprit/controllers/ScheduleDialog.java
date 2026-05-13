package tn.esprit.controllers;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import tn.esprit.entities.TransportSchedule;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Dialog for adding a TransportSchedule.
 * User types hour/minute directly.
 * departureDate is derived from departureTime — no separate field needed.
 */
public class ScheduleDialog {

    public static Optional<TransportSchedule> show(List<TransportSchedule> existing) {
        Dialog<TransportSchedule> dialog = new Dialog<>();
        dialog.setTitle("Ajouter un horaire");
        dialog.setHeaderText("Saisissez la date et les heures du trajet");
        dialog.setResizable(true);

        ButtonType addBtn = new ButtonType("  Ajouter", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(addBtn, ButtonType.CANCEL);
        dialog.getDialogPane().setMinWidth(440);
        dialog.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);

        // ── Date picker ──────────────────────────────────────────────────
        DatePicker datePicker = new DatePicker(LocalDate.now().plusDays(1));
        datePicker.setMaxWidth(Double.MAX_VALUE);
        datePicker.setDayCellFactory(picker -> new DateCell() {
            @Override public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                boolean past = date.isBefore(LocalDate.now());
                setDisable(empty || past);
                setStyle(past ? "-fx-background-color: #fecaca;" : "");
            }
        });

        // ── Hour/minute text fields ───────────────────────────────────────
        TextField depHourField = timeField("08");
        TextField depMinField  = timeField("00");
        TextField arrHourField = timeField("10");
        TextField arrMinField  = timeField("00");

        // ── Seats ────────────────────────────────────────────────────────
        TextField seatsField = new TextField("50");
        seatsField.setPrefWidth(80);

        // ── Status ───────────────────────────────────────────────────────
        ComboBox<String> statusBox = new ComboBox<>(FXCollections.observableArrayList(
                "scheduled", "delayed", "cancelled", "completed"));
        statusBox.setValue("scheduled");
        statusBox.setMaxWidth(Double.MAX_VALUE);

        // ── Error label ──────────────────────────────────────────────────
        Label errorLbl = new Label();
        errorLbl.setStyle("-fx-text-fill:#dc2626;-fx-font-size:12px;");
        errorLbl.setWrapText(true);
        errorLbl.setMaxWidth(380);

        // ── Layout ───────────────────────────────────────────────────────
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(14);
        grid.setPadding(new Insets(20, 24, 10, 24));

        // Row 0: date
        grid.add(label(" Date de départ"), 0, 0);
        grid.add(datePicker, 1, 0);

        // Row 1: departure time
        grid.add(label("  Heure de départ"), 0, 1);
        grid.add(timeRow(depHourField, depMinField), 1, 1);

        // Row 2: arrival time
        grid.add(label("  Heure d'arrivée"), 0, 2);
        grid.add(timeRow(arrHourField, arrMinField), 1, 2);

        // Row 3: seats
        grid.add(label("  Places disponibles"), 0, 3);
        grid.add(seatsField, 1, 3);

        // Row 4: status
        grid.add(label("  Statut"), 0, 4);
        grid.add(statusBox, 1, 4);

        // Row 5: error message
        grid.add(errorLbl, 0, 5, 2, 1);

        dialog.getDialogPane().setContent(grid);

        // ── Block close until valid ───────────────────────────────────────
        javafx.scene.Node okBtn = dialog.getDialogPane().lookupButton(addBtn);
        okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            errorLbl.setText("");
            resetBorders(depHourField, depMinField, arrHourField, arrMinField, seatsField);

            int depH, depM, arrH, arrM, seats;
            try {
                depH  = parseTime(depHourField.getText(), 0, 23);
                depM  = parseTime(depMinField.getText(),  0, 59);
                arrH  = parseTime(arrHourField.getText(), 0, 23);
                arrM  = parseTime(arrMinField.getText(),  0, 59);
                seats = Integer.parseInt(seatsField.getText().trim());
            } catch (IllegalArgumentException e) {
                errorLbl.setText("⚠  " + e.getMessage());
                event.consume();
                return;
            }

            LocalDate date = datePicker.getValue();
            if (date == null) {
                errorLbl.setText("⚠  Veuillez sélectionner une date.");
                event.consume();
                return;
            }
            if (date.isBefore(LocalDate.now())) {
                errorLbl.setText("⚠  La date ne peut pas être dans le passé.");
                event.consume();
                return;
            }

            // Arrival must be after departure
            LocalDateTime dep = date.atTime(depH, depM);
            LocalDateTime arr = date.atTime(arrH, arrM);
            if (!arr.isAfter(dep)) {
                markRed(arrHourField);
                markRed(arrMinField);
                errorLbl.setText("⚠  L'heure d'arrivée doit être après l'heure de départ.");
                event.consume();
                return;
            }

            if (seats < 1 || seats > 500) {
                markRed(seatsField);
                errorLbl.setText("⚠  Le nombre de places doit être entre 1 et 500.");
                event.consume();
                return;
            }

            // ── Duplicate check (compare full LocalDateTime) ─────────────
            boolean duplicate = existing.stream().anyMatch(s ->
                    s.getDepartureTime() != null && s.getDepartureTime().equals(dep)
            );
            if (duplicate) {
                errorLbl.setText(
                        "⚠  Un horaire avec la même date et heure de départ existe déjà.");
                event.consume();
            }
        });

        // ── Build result ─────────────────────────────────────────────────
        dialog.setResultConverter(btn -> {
            if (btn != addBtn) return null;
            try {
                int depH = parseTime(depHourField.getText(), 0, 23);
                int depM = parseTime(depMinField.getText(),  0, 59);
                int arrH = parseTime(arrHourField.getText(), 0, 23);
                int arrM = parseTime(arrMinField.getText(),  0, 59);

                TransportSchedule s = new TransportSchedule();
                // departureTime includes the date — no separate departureDate setter
                s.setDepartureTime(datePicker.getValue().atTime(depH, depM));
                s.setArrivalTime(datePicker.getValue().atTime(arrH, arrM));
                s.setAvailableSeats(Integer.parseInt(seatsField.getText().trim()));
                s.setStatus(statusBox.getValue());
                return s;
            } catch (Exception e) {
                return null;
            }
        });

        return dialog.showAndWait();
    }

    // ── Private helpers ───────────────────────────────────────────────────

    private static HBox timeRow(TextField hourField, TextField minField) {
        HBox row = new HBox(6,
                new Label("H:"),   hourField,
                new Label("min:"), minField
        );
        row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        return row;
    }

    private static TextField timeField(String defaultValue) {
        TextField f = new TextField(defaultValue);
        f.setPrefWidth(52);
        f.setMaxWidth(52);
        f.setStyle("-fx-font-size:13px;");
        f.textProperty().addListener((obs, old, val) -> {
            if (!val.matches("\\d{0,2}")) f.setText(old);
        });
        return f;
    }

    private static int parseTime(String raw, int min, int max) {
        try {
            int val = Integer.parseInt(raw.trim());
            if (val < min || val > max)
                throw new IllegalArgumentException(
                        "Valeur invalide : " + raw + " (attendu entre " + min + " et " + max + ")");
            return val;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "\"" + raw + "\" n'est pas un nombre valide.");
        }
    }

    private static Label label(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill:#374151;-fx-font-size:13px;");
        return l;
    }

    private static void markRed(TextField f) {
        f.setStyle("-fx-border-color:#ef4444;-fx-border-width:2;" +
                "-fx-border-radius:4;-fx-font-size:13px;");
    }

    private static void resetBorders(TextField... fields) {
        for (TextField f : fields)
            f.setStyle("-fx-font-size:13px;");
    }
}