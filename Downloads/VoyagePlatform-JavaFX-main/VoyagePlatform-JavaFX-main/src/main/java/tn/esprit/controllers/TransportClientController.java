package tn.esprit.controllers;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import tn.esprit.entities.Transport;
import tn.esprit.services.TransportService;

import java.net.URL;
import java.sql.SQLException;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Consumer;

/**
 * Front-office list controller — read-only, card-based.
 * Only shows active transports (status = 'actif').
 */
public class TransportClientController implements Initializable {

    @FXML private VBox          cardsContainer;
    @FXML private ScrollPane    cardsScrollPane;
    @FXML private TextField     searchField;
    @FXML private ComboBox<String> typeFilter;
    @FXML private ComboBox<String> departureCityFilter;
    @FXML private ComboBox<String> arrivalCityFilter;
    @FXML private TextField     maxPriceField;
    @FXML private Label         countLabel;
    @FXML private Label         statusLabel;

    private final TransportService    service = new TransportService();
    private Consumer<Transport>       onTransportSelected;

    // Debounce timer for search fields
    private javafx.animation.Timeline searchDelay;

    /** Called by ClientDashboardController to wire navigation */
    public void setOnTransportSelected(Consumer<Transport> callback) {
        this.onTransportSelected = callback;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupFilters();
        setupFilterListeners();  // NEW: Auto-filter on any change
        loadAll();
    }

    private void setupFilters() {
        typeFilter.setItems(FXCollections.observableArrayList(
                "Tous les types", "plane", "train", "bus", "ferry", "car_rental"));
        typeFilter.getSelectionModel().selectFirst();

        try {
            List<String> departures = service.findDistinctCities("departure_city");
            departures.add(0, "Toutes les villes");
            departureCityFilter.setItems(FXCollections.observableArrayList(departures));
            departureCityFilter.getSelectionModel().selectFirst();

            List<String> arrivals = service.findDistinctCities("arrival_city");
            arrivals.add(0, "Toutes les villes");
            arrivalCityFilter.setItems(FXCollections.observableArrayList(arrivals));
            arrivalCityFilter.getSelectionModel().selectFirst();
        } catch (SQLException e) {
            statusLabel.setText("Erreur chargement villes : " + e.getMessage());
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // NEW: Automatic filter listeners — triggers search on ANY change
    // ════════════════════════════════════════════════════════════════════
    private void setupFilterListeners() {

        // Auto-filter when TYPE changes
        typeFilter.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                System.out.println("[CLIENT-DEBUG] Type filter → " + newVal);
                handleSearch();
            }
        });

        // Auto-filter when DEPARTURE CITY changes
        departureCityFilter.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                System.out.println("[CLIENT-DEBUG] Departure filter → " + newVal);
                handleSearch();
            }
        });

        // Auto-filter when ARRIVAL CITY changes
        arrivalCityFilter.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                System.out.println("[CLIENT-DEBUG] Arrival filter → " + newVal);
                handleSearch();
            }
        });

        // Debounced auto-filter for SEARCH TEXT field (400ms delay)
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (searchDelay != null) searchDelay.stop();
            searchDelay = new javafx.animation.Timeline(
                    new javafx.animation.KeyFrame(
                            javafx.util.Duration.millis(400),
                            e -> {
                                System.out.println("[CLIENT-DEBUG] Search text → '" + newVal + "'");
                                handleSearch();
                            }
                    )
            );
            searchDelay.setCycleCount(1);
            searchDelay.play();
        });

        // Auto-filter when MAX PRICE field loses focus
        maxPriceField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal) {
                System.out.println("[CLIENT-DEBUG] Max price → " + maxPriceField.getText());
                handleSearch();
            }
        });
    }

    private void loadAll() {
        try {
            List<Transport> all = service.searchClient(null, null, null, null, null);
            System.out.println("[CLIENT-DEBUG] loadAll → " + all.size() + " transports");
            renderCards(all);
            countLabel.setText(all.size() + " transport(s) disponible(s)");
            statusLabel.setText("Données chargées.");
        } catch (SQLException e) {
            statusLabel.setText("Erreur : " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleSearch() {
        String query    = searchField.getText().isBlank() ? null : searchField.getText().trim();
        String selType  = typeFilter.getValue();
        String type     = (selType == null || selType.equals("Tous les types")) ? null : selType;
        String depCity  = departureCityFilter.getValue();
        String dep      = (depCity == null || depCity.equals("Toutes les villes")) ? null : depCity;
        String arrCity  = arrivalCityFilter.getValue();
        String arr      = (arrCity == null || arrCity.equals("Toutes les villes")) ? null : arrCity;
        Double maxPrice = parseDouble(maxPriceField.getText());

        System.out.println("[CLIENT-DEBUG] handleSearch → query='" + query
                + "', type='" + type + "', dep='" + dep + "', arr='" + arr + "', max=" + maxPrice);

        try {
            List<Transport> results = service.searchClient(query, type, dep, arr, maxPrice);
            System.out.println("[CLIENT-DEBUG] Results → " + results.size() + " transports");
            renderCards(results);
            countLabel.setText(results.size() + " transport(s) trouvé(s)");

            if (results.isEmpty()) {
                statusLabel.setText("Aucun transport ne correspond à ces critères.");
            } else {
                statusLabel.setText("Recherche effectuée.");
            }
        } catch (SQLException e) {
            statusLabel.setText("Erreur recherche : " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleReset() {
        searchField.clear();
        maxPriceField.clear();
        typeFilter.getSelectionModel().selectFirst();
        departureCityFilter.getSelectionModel().selectFirst();
        arrivalCityFilter.getSelectionModel().selectFirst();
        loadAll();
    }

    // ── Card rendering ────────────────────────────────────────────────────

    private void renderCards(List<Transport> transports) {
        cardsContainer.getChildren().clear();

        if (transports.isEmpty()) {
            VBox emptyBox = new VBox();
            emptyBox.setStyle("-fx-alignment: CENTER; -fx-padding: 60 20;");

            Label emptyIcon = new Label("🔍");
            emptyIcon.setStyle("-fx-font-size: 48px;");

            Label empty = new Label("Aucun transport disponible pour ces critères.");
            empty.setStyle("-fx-text-fill: #9ca3af; -fx-font-size: 14px;");

            Label hint = new Label("Essayez de modifier vos filtres ou de réinitialiser la recherche.");
            hint.setStyle("-fx-text-fill: #d1d5db; -fx-font-size: 12px; -fx-padding: 8 0 0 0;");

            emptyBox.getChildren().addAll(emptyIcon, empty, hint);
            cardsContainer.getChildren().add(emptyBox);
            return;
        }

        for (Transport t : transports) {
            cardsContainer.getChildren().add(buildCard(t));
        }
    }

    private VBox buildCard(Transport t) {
        VBox card = new VBox(0);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 12; " +
                "-fx-border-color: #d1fae5; -fx-border-radius: 12; " +
                "-fx-effect: dropshadow(gaussian,rgba(0,0,0,0.06),8,0,0,2);");

        // ── Top section: type badge + price ──────────────────────────────
        HBox topRow = new HBox();
        topRow.setStyle("-fx-padding: 14 16 8 16; -fx-alignment: CENTER_LEFT;");

        Label typeBadge = new Label(t.getTypeIcon() + "  " + t.getTypeLabel());
        typeBadge.setStyle("-fx-background-color: #ecfdf5; -fx-text-fill: #065f46; " +
                "-fx-background-radius: 20; -fx-padding: 4 12 4 12; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label price = new Label(String.format("%.0f TND", t.getPrice()));
        price.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #0f766e;");

        topRow.getChildren().addAll(typeBadge, spacer, price);

        // ── Company name ─────────────────────────────────────────────────
        Label company = new Label(t.getCompanyName());
        company.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; " +
                "-fx-text-fill: #111827; -fx-padding: 0 16 4 16;");

        // ── Route ────────────────────────────────────────────────────────
        Label route = new Label(
                " " + t.getDepartureCity() + "   →   " + t.getArrivalCity());
        route.setStyle("-fx-font-size: 13px; -fx-text-fill: #6b7280; -fx-padding: 0 16 8 16;");

        // ── Info row: duration + seats ────────────────────────────────────
        HBox infoRow = new HBox(20);
        infoRow.setStyle("-fx-padding: 0 16 12 16; -fx-alignment: CENTER_LEFT;");

        Label duration = new Label("⏱  " + t.getDurationFormatted());
        duration.setStyle("-fx-font-size: 12px; -fx-text-fill: #9ca3af;");

        boolean hasSeats = t.getAvailableSeats() > 0;
        Label seats = new Label(" " + t.getAvailableSeats() + " places");
        seats.setStyle("-fx-font-size: 12px; -fx-text-fill: " +
                (hasSeats ? "#059669" : "#dc2626") + "; -fx-font-weight: bold;");

        infoRow.getChildren().addAll(duration, seats);

        // ── Divider ───────────────────────────────────────────────────────
        Separator sep = new Separator();

        // ── Bottom row: details button ────────────────────────────────────
        HBox bottomRow = new HBox();
        bottomRow.setStyle("-fx-padding: 10 16 10 16; -fx-alignment: CENTER_RIGHT;");

        Button btnDetails = new Button("Voir les détails  →");
        btnDetails.setStyle("-fx-background-color: #0f766e; -fx-text-fill: white; " +
                "-fx-background-radius: 8; -fx-padding: 8 18 8 18; " +
                "-fx-cursor: hand; -fx-font-size: 13px;");
        btnDetails.setOnMouseEntered(e ->
                btnDetails.setStyle("-fx-background-color: #0d6b61; -fx-text-fill: white; " +
                        "-fx-background-radius: 8; -fx-padding: 8 18 8 18; " +
                        "-fx-cursor: hand; -fx-font-size: 13px;"));
        btnDetails.setOnMouseExited(e ->
                btnDetails.setStyle("-fx-background-color: #0f766e; -fx-text-fill: white; " +
                        "-fx-background-radius: 8; -fx-padding: 8 18 8 18; " +
                        "-fx-cursor: hand; -fx-font-size: 13px;"));
        btnDetails.setOnAction(e -> {
            if (onTransportSelected != null) onTransportSelected.accept(t);
        });

        bottomRow.getChildren().add(btnDetails);

        card.getChildren().addAll(topRow, company, route, infoRow, sep, bottomRow);
        return card;
    }

    private Double parseDouble(String s) {
        if (s == null || s.isBlank()) return null;
        try { return Double.parseDouble(s.trim()); }
        catch (NumberFormatException e) { return null; }
    }
}