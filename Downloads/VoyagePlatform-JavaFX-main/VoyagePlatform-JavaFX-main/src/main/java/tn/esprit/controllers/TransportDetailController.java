package tn.esprit.controllers;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import tn.esprit.entities.Transport;
import tn.esprit.entities.TransportSchedule;
import tn.esprit.services.ApiService;
import tn.esprit.services.TransportService;

import java.io.File;
import java.net.URL;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;

public class TransportDetailController implements Initializable {

    @FXML private Label lblTypeBadge;
    @FXML private Label lblCompany;
    @FXML private Label lblRoute;
    @FXML private Label lblPrice;
    @FXML private Label lblDuration;
    @FXML private Label lblSeats;
    @FXML private VBox  descSection;
    @FXML private Label lblDescription;
    @FXML private Label statusLabel;

    @FXML private TableView<TransportSchedule>          schedulesTable;
    @FXML private TableColumn<TransportSchedule,String> schDate;
    @FXML private TableColumn<TransportSchedule,String> schDep;
    @FXML private TableColumn<TransportSchedule,String> schArr;
    @FXML private TableColumn<TransportSchedule,String> schSeats;
    @FXML private TableColumn<TransportSchedule,String> schStatus;

    @FXML private VBox    apiLoadingBox;
    @FXML private Label   apiLoadingLabel;

    @FXML private VBox    currencySection;
    @FXML private Label   currencyEur;
    @FXML private Label   currencyUsd;
    @FXML private Label   currencyGbp;

    @FXML private VBox    weatherSection;
    @FXML private Label   weatherDesc;
    @FXML private Label   weatherTemp;
    @FXML private Label   weatherFeels;
    @FXML private Label   weatherHumidity;
    @FXML private Label   weatherWind;

    @FXML private VBox    countrySection;
    @FXML private Label   countryName;
    @FXML private Label   countryRegion;
    @FXML private Label   countryPopulation;
    @FXML private Label   countryLanguages;
    @FXML private ImageView countryFlag;

    @FXML private ImageView transportImage;

    private final TransportService service = new TransportService();
    private Runnable               onBack;
    private Transport              currentTransport;

    private static final DateTimeFormatter D_FMT  = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter T_FMT  = DateTimeFormatter.ofPattern("HH:mm");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupScheduleTable();
    }

    public void setTransport(Transport t) {
        this.currentTransport = t;

        lblTypeBadge.setText(t.getTypeIcon() + "  " + t.getTypeLabel());
        lblCompany.setText(t.getCompanyName());
        lblRoute.setText(" " + t.getDepartureCity() + "   →   " + t.getArrivalCity());
        lblPrice.setText(String.format("%.0f TND", t.getPrice()));
        lblDuration.setText(t.getDurationFormatted());
        lblSeats.setText(t.getAvailableSeats() + " places");

        if (t.getDescription() != null && !t.getDescription().isBlank()) {
            lblDescription.setText(t.getDescription());
            descSection.setVisible(true);
            descSection.setManaged(true);
        } else {
            descSection.setVisible(false);
            descSection.setManaged(false);
        }

        loadTransportImage(t.getImageName());
        loadAvailableSchedules(t.getId());
        loadApiData(t);
    }

    public void setOnBack(Runnable callback) {
        this.onBack = callback;
    }

    // ── UPDATED: Stripe Booking Trigger ────────────────────────────────
    @FXML
    private void handleBook() {
        if (currentTransport == null) return;

        try {
            // Set the transport in the booking controller (Triggers Transport Mode)
            ClientBookingController.setTransport(currentTransport);

            // Load the exact same Stripe checkout view used for Tours
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/views/ClientCheckout.fxml"));
            Node content = loader.load();

            swapCenter(content);
        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Could not load payment page: " + e.getMessage()).showAndWait();
        }
    }

    private void loadTransportImage(String imageName) {
        if (imageName == null || imageName.isBlank()) {
            transportImage.setVisible(false);
            transportImage.setManaged(false);
            return;
        }

        String filePath = System.getProperty("user.dir") + "/uploads/transports/" + imageName;
        File file = new File(filePath);

        if (file.exists()) {
            try {
                Image img = new Image(file.toURI().toString(), true);
                transportImage.setImage(img);
                transportImage.setVisible(true);
                transportImage.setManaged(true);
                transportImage.setFitWidth(500);
                transportImage.setPreserveRatio(true);
            } catch (Exception e) {
                transportImage.setVisible(false);
                transportImage.setManaged(false);
            }
        } else {
            transportImage.setVisible(false);
            transportImage.setManaged(false);
        }
    }

    private void loadAvailableSchedules(int transportId) {
        try {
            List<TransportSchedule> available =
                    service.findAvailableSchedules(transportId);
            schedulesTable.setItems(FXCollections.observableArrayList(available));
            statusLabel.setText(available.isEmpty()
                    ? "Aucun horaire disponible pour ce transport."
                    : available.size() + " horaire(s) disponible(s).");
        } catch (SQLException e) {
            statusLabel.setText("Erreur chargement horaires : " + e.getMessage());
        }
    }

    private void setupScheduleTable() {
        schDate.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDepartureDate() != null
                        ? c.getValue().getDepartureDate().format(D_FMT) : ""));

        schDep.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDepartureTime() != null
                        ? c.getValue().getDepartureTime().format(T_FMT) : ""));

        schArr.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getArrivalTime() != null
                        ? c.getValue().getArrivalTime().format(T_FMT) : ""));

        schSeats.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getAvailableSeats() + " places"));
        schSeats.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                int s = Integer.parseInt(item.replace(" places", ""));
                if (s > 10)
                    setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
                else if (s > 0)
                    setStyle("-fx-text-fill: #d97706; -fx-font-weight: bold;");
                else
                    setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
            }
        });

        schStatus.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getStatusLabel()));
    }

    private void loadApiData(Transport t) {
        apiLoadingBox.setVisible(true);
        apiLoadingBox.setManaged(true);
        currencySection.setVisible(false);
        currencySection.setManaged(false);
        weatherSection.setVisible(false);
        weatherSection.setManaged(false);
        countrySection.setVisible(false);
        countrySection.setManaged(false);

        String arrivalCity = t.getArrivalCity();
        double priceTnd = t.getPrice();

        ApiService.convertCurrency(priceTnd).thenAccept(rates -> {
            Platform.runLater(() -> {
                apiLoadingBox.setVisible(false);
                apiLoadingBox.setManaged(false);
                if (rates.containsKey("error")) {
                    currencyEur.setText("—");
                    currencyUsd.setText("—");
                    currencyGbp.setText("—");
                } else {
                    currencyEur.setText(rates.getOrDefault("EUR", "—") + " EUR");
                    currencyUsd.setText(rates.getOrDefault("USD", "—") + " USD");
                    currencyGbp.setText(rates.getOrDefault("GBP", "—") + " GBP");
                }
                currencySection.setVisible(true);
                currencySection.setManaged(true);
            });
        });

        ApiService.getWeather(arrivalCity).thenAccept(weather -> {
            Platform.runLater(() -> {
                if (weather.containsKey("error")) {
                    weatherDesc.setText("Météo indisponible");
                    weatherTemp.setText("—");
                    weatherFeels.setText("—");
                    weatherHumidity.setText("—");
                    weatherWind.setText("—");
                } else {
                    weatherDesc.setText("🌤  " + weather.getOrDefault("description", "—"));
                    weatherTemp.setText("🌡  Température : " + weather.getOrDefault("temp_C", "—"));
                    weatherFeels.setText("🤒  Ressentie : " + weather.getOrDefault("feelsLike", "—"));
                    weatherHumidity.setText("💧  Humidité : " + weather.getOrDefault("humidity", "—"));
                    weatherWind.setText("💨  Vent : " + weather.getOrDefault("wind_kph", "—"));
                }
                weatherSection.setVisible(true);
                weatherSection.setManaged(true);
            });
        });

        ApiService.getCountryInfo(arrivalCity).thenApply(info -> {
            Platform.runLater(() -> {
                if (info.containsKey("error")) {
                    countryName.setText("Informations indisponibles");
                    countryRegion.setText("—");
                    countryPopulation.setText("—");
                    countryLanguages.setText("—");
                } else {
                    countryName.setText("🌍  " + info.getOrDefault("countryName", "—"));
                    countryRegion.setText("📍  " + info.getOrDefault("region", "—")
                            + " — " + info.getOrDefault("subregion", "—"));
                    countryPopulation.setText("👥  Population : " + info.getOrDefault("population", "—"));
                    countryLanguages.setText("🗣  Langues : " + info.getOrDefault("languages", "—"));
                    String flagUrl = info.get("flagEmoji");
                    if (flagUrl != null && !flagUrl.equals("—")) {
                        try {
                            Image flag = new Image(flagUrl, true);
                            countryFlag.setImage(flag);
                            countryFlag.setVisible(true);
                            countryFlag.setManaged(true);
                        } catch (Exception e) {
                            countryFlag.setVisible(false);
                            countryFlag.setManaged(false);
                        }
                    }
                }
                countrySection.setVisible(true);
                countrySection.setManaged(true);
            });
            return info;
        });
    }

    @FXML
    private void handleBack() {
        if (onBack != null) onBack.run();
    }

    // ── NEW: Navigation Helper ────────────────────────────────────────
    private void swapCenter(Node content) {
        Node root = lblTypeBadge.getScene().getRoot();
        if (root instanceof BorderPane) {
            BorderPane bp = (BorderPane) root;
            bp.setCenter(content);
        }
    }
}