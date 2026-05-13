package tn.esprit.controllers;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import tn.esprit.entities.Transport;
import tn.esprit.entities.TransportSchedule;
import tn.esprit.services.TransportService;
import tn.esprit.services.TransportValidator;

import java.io.File;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

public class TransportFormController implements Initializable {

    @FXML private ComboBox<String> typeField;
    @FXML private TextField        companyField;
    @FXML private TextField        departureCityField;
    @FXML private TextField        arrivalCityField;
    @FXML private TextField        priceField;
    @FXML private TextField        durationField;
    @FXML private TextField        seatsField;
    @FXML private TextArea         descriptionField;
    @FXML private TextField        imageUrlField;
    @FXML private Label            headerLabel;
    @FXML private HBox             errorBox;
    @FXML private Label            errorLabel;
    @FXML private Button           btnSave;
    @FXML private Button           btnCancel;
    @FXML private Button           btnChooseImage;
    @FXML private Label            imageFileLabel;
    @FXML private Label            imagePreviewLabel;

    @FXML private TableView<TransportSchedule>          schedulesTable;
    @FXML private TableColumn<TransportSchedule,String> schColDate;
    @FXML private TableColumn<TransportSchedule,String> schColDeparture;
    @FXML private TableColumn<TransportSchedule,String> schColArrival;
    @FXML private TableColumn<TransportSchedule,String> schColSeats;
    @FXML private TableColumn<TransportSchedule,String> schColStatus;
    @FXML private TableColumn<TransportSchedule,String> schColActions;

    private Transport              transport;
    private Runnable               onSaved;
    private File                   selectedImageFile;
    private final TransportService service   = new TransportService();
    private final List<TransportSchedule> schedules = new ArrayList<>();

    private static final DateTimeFormatter DT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter D  =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        typeField.setItems(FXCollections.observableArrayList(
                "plane", "train", "bus", "ferry", "car_rental"));
        setupScheduleTable();
    }

    public void setTransport(Transport t) {
        this.transport = t;
        if (t == null) return;

        headerLabel.setText("Modifier le transport #" + t.getId());
        btnSave.setText("💾  Mettre à jour");
        typeField.setValue(t.getType());
        companyField.setText(t.getCompanyName());
        departureCityField.setText(t.getDepartureCity());
        arrivalCityField.setText(t.getArrivalCity());
        priceField.setText(String.valueOf(t.getPrice()));
        durationField.setText(
                t.getDurationMinutes() != null
                        ? String.valueOf(t.getDurationMinutes()) : "");
        seatsField.setText(String.valueOf(t.getAvailableSeats()));
        descriptionField.setText(
                t.getDescription() != null ? t.getDescription() : "");
        imageUrlField.setText(
                t.getImageUrl() != null ? t.getImageUrl() : "");

        try {
            schedules.addAll(service.findSchedulesByTransport(t.getId()));
            refreshScheduleTable();
        } catch (SQLException e) {
            showError("Impossible de charger les horaires : " + e.getMessage());
        }
    }

    public void setOnSaved(Runnable cb) { this.onSaved = cb; }

    // ── Schedule table — uses getDepartureTime() for both date and time columns
    private void setupScheduleTable() {
        schColDate.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDepartureTime() != null
                        ? c.getValue().getDepartureTime().format(D) : ""));
        schColDeparture.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDepartureTime() != null
                        ? c.getValue().getDepartureTime().format(DT) : ""));
        schColArrival.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getArrivalTime() != null
                        ? c.getValue().getArrivalTime().format(DT) : ""));
        schColSeats.setCellValueFactory(c -> new SimpleStringProperty(
                String.valueOf(c.getValue().getAvailableSeats())));
        schColStatus.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getStatusLabel()));

        schColActions.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("🗑");
            {
                btn.setStyle("-fx-background-color:#fee2e2;-fx-text-fill:#991b1b;" +
                        "-fx-background-radius:6;-fx-cursor:hand;");
                btn.setOnAction(e -> {
                    schedules.remove(getTableView().getItems().get(getIndex()));
                    refreshScheduleTable();
                });
            }
            @Override protected void updateItem(String i, boolean empty) {
                super.updateItem(i, empty);
                setGraphic(empty ? null : btn);
            }
        });
    }

    private void refreshScheduleTable() {
        schedulesTable.setItems(FXCollections.observableArrayList(schedules));
    }

    @FXML
    private void handleAddSchedule() {
        ScheduleDialog.show(schedules).ifPresent(s -> {
            schedules.add(s);
            refreshScheduleTable();
        });
    }

    @FXML
    private void handleChooseImage() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Choisir une image");
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Images", "*.png","*.jpg","*.jpeg","*.gif","*.webp"));
        File file = fc.showOpenDialog(btnChooseImage.getScene().getWindow());
        if (file != null) {
            selectedImageFile = file;
            imageFileLabel.setText(file.getName());
            imageFileLabel.setStyle("-fx-text-fill:#059669;-fx-font-size:12px;");
            imagePreviewLabel.setText("✅ " + file.getAbsolutePath());
        }
    }

    @FXML
    private void handleSave() {
        hideError();
        clearFieldStyles();

        double price;
        int seats;
        Integer duration;
        try {
            price    = TransportValidator.parsePrice(priceField.getText());
            seats    = TransportValidator.parseSeats(seatsField.getText());
            duration = TransportValidator.parseDuration(durationField.getText());
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
            return;
        }

        Transport t = transport != null ? transport : new Transport();
        t.setType(typeField.getValue());
        t.setCompanyName(companyField.getText().trim());
        t.setDepartureCity(departureCityField.getText().trim());
        t.setArrivalCity(arrivalCityField.getText().trim());
        t.setPrice(price);
        t.setAvailableSeats(seats);
        t.setDurationMinutes(duration);
        t.setDescription(descriptionField.getText().trim());
        t.setImageUrl(imageUrlField.getText().trim());

        Map<String, String> errors = TransportValidator.validate(t);
        if (!errors.isEmpty()) {
            applyFieldErrors(errors);
            showError(String.join("\n", errors.values()));
            return;
        }

        try {
            if (service.isDuplicate(t)) {
                showError("Un transport avec la même compagnie et le même trajet existe déjà.\n"
                        + "(" + t.getCompanyName() + " : "
                        + t.getDepartureCity() + " → " + t.getArrivalCity() + ")");
                markRed(companyField, "Doublon détecté");
                markRed(departureCityField, "Doublon détecté");
                markRed(arrivalCityField, "Doublon détecté");
                return;
            }
        } catch (SQLException e) {
            showError("Erreur vérification unicité : " + e.getMessage());
            return;
        }

        if (selectedImageFile != null) {
            String saved = saveImageFile(selectedImageFile);
            if (saved != null) {
                t.setImageName(saved);
                t.setImageUrl("");
            }
        }

        try {
            if (transport == null) {
                service.create(t);
                for (TransportSchedule s : schedules) {
                    s.setTransportId(t.getId());
                    service.createSchedule(s);
                }
                System.out.println("[SAVE] Created transport #" + t.getId()
                        + " with " + schedules.size() + " schedule(s).");
            } else {
                service.update(t);
                for (TransportSchedule existing :
                        service.findSchedulesByTransport(t.getId())) {
                    service.deleteSchedule(existing.getId());
                }
                for (TransportSchedule s : schedules) {
                    s.setTransportId(t.getId());
                    s.setId(0);
                    service.createSchedule(s);
                }
                System.out.println("[SAVE] Updated transport #" + t.getId()
                        + " with " + schedules.size() + " schedule(s).");
            }

            if (onSaved != null) onSaved.run();
            String msg = transport == null
                    ? "Transport créé avec succès !"
                    : "Transport mis à jour avec succès !";
            closeWindow();
            new Alert(Alert.AlertType.INFORMATION, "✅  " + msg).showAndWait();

        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (SQLException e) {
            showError("Erreur base de données : " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML private void handleCancel() { closeWindow(); }

    private String saveImageFile(File source) {
        try {
            String dir = System.getProperty("user.dir") + "/uploads/transports/";
            Files.createDirectories(Paths.get(dir));
            String name = System.currentTimeMillis() + "_" + source.getName();
            Path target = Paths.get(dir + name);
            Files.copy(source.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
            return name;
        } catch (Exception e) {
            System.err.println("[IMAGE] Copy failed: " + e.getMessage());
            return null;
        }
    }

    private void applyFieldErrors(Map<String, String> errors) {
        String redBorder = "-fx-border-color:#ef4444;-fx-border-width:2;" +
                "-fx-border-radius:6;-fx-background-radius:6;";
        if (errors.containsKey("type"))
            typeField.setStyle(redBorder);
        if (errors.containsKey("companyName"))
            markRed(companyField, errors.get("companyName"));
        if (errors.containsKey("departureCity"))
            markRed(departureCityField, errors.get("departureCity"));
        if (errors.containsKey("arrivalCity"))
            markRed(arrivalCityField, errors.get("arrivalCity"));
        if (errors.containsKey("price"))
            markRed(priceField, errors.get("price"));
        if (errors.containsKey("availableSeats"))
            markRed(seatsField, errors.get("availableSeats"));
        if (errors.containsKey("durationMinutes"))
            markRed(durationField, errors.get("durationMinutes"));
    }

    private void markRed(TextField f, String tooltip) {
        f.setStyle("-fx-border-color:#ef4444;-fx-border-width:2;" +
                "-fx-border-radius:6;-fx-background-radius:6;");
        f.setTooltip(new Tooltip("⚠  " + tooltip));
    }

    private void clearFieldStyles() {
        String normal = "-fx-border-color:#d1d5db;-fx-border-radius:6;" +
                "-fx-background-radius:6;";
        companyField.setStyle(normal);
        departureCityField.setStyle(normal);
        arrivalCityField.setStyle(normal);
        priceField.setStyle(normal);
        seatsField.setStyle(normal);
        durationField.setStyle(normal);
        typeField.setStyle(normal);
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