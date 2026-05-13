package tn.esprit.controllers;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import tn.esprit.entities.Transport;
import tn.esprit.services.TransportService;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/**
 * Controller for TransportList.fxml
 */
public class TransportController implements Initializable {

    // ── FXML injected fields ──────────────────────────────────────────────
    @FXML private TableView<Transport>          transportTable;
    @FXML private TableColumn<Transport,String> colId;
    @FXML private TableColumn<Transport,String> colType;
    @FXML private TableColumn<Transport,String> colCompany;
    @FXML private TableColumn<Transport,String> colRoute;
    @FXML private TableColumn<Transport,String> colPrice;
    @FXML private TableColumn<Transport,String> colDuration;
    @FXML private TableColumn<Transport,String> colSeats;
    @FXML private TableColumn<Transport,String> colSchedules;
    @FXML private TableColumn<Transport,String> colCreated;
    @FXML private TableColumn<Transport,String> colActions;

    @FXML private TextField  searchField;
    @FXML private ComboBox<String> typeFilter;
    @FXML private TextField  minPriceField;
    @FXML private TextField  maxPriceField;
    @FXML private ComboBox<String> sortField;
    @FXML private ComboBox<String> sortOrder;
    @FXML private Label      countLabel;
    @FXML private Label      statusLabel;

    // ── State ─────────────────────────────────────────────────────────────
    private final TransportService service = new TransportService();
    private final ObservableList<Transport> data = FXCollections.observableArrayList();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // Debounce timer for search field
    private javafx.animation.Timeline searchDelay;

    // ── Init ──────────────────────────────────────────────────────────────
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupFilters();
        setupFilterListeners();  // NEW: Auto-filter on change
        setupColumns();
        loadData();
    }

    private void setupFilters() {
        typeFilter.setItems(FXCollections.observableArrayList(
                "Tous les types", "plane", "train", "bus", "ferry", "car_rental"
        ));
        typeFilter.getSelectionModel().selectFirst();

        // Sort field
        sortField.setItems(FXCollections.observableArrayList(
                "id", "price", "companyName", "createdAt"
        ));
        sortField.getSelectionModel().selectFirst();

        // Sort order
        sortOrder.setItems(FXCollections.observableArrayList("DESC", "ASC"));
        sortOrder.getSelectionModel().selectFirst();
    }

    // ════════════════════════════════════════════════════════════════════
    // NEW: Automatic filter listeners
    // ════════════════════════════════════════════════════════════════════
    private void setupFilterListeners() {
        // Auto-filter when type selection changes
        typeFilter.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                System.out.println("[DEBUG] Type filter changed to: " + newVal);
                handleSearch();
            }
        });

        // Auto-filter when sort field changes
        sortField.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) handleSearch();
        });

        // Auto-filter when sort order changes
        sortOrder.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) handleSearch();
        });

        // Debounced auto-filter for search text field (300ms delay)
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (searchDelay != null) searchDelay.stop();
            searchDelay = new javafx.animation.Timeline(
                    new javafx.animation.KeyFrame(
                            javafx.util.Duration.millis(300),
                            e -> handleSearch()
                    )
            );
            searchDelay.setCycleCount(1);
            searchDelay.play();
        });

        // Auto-filter when price fields lose focus
        minPriceField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal) handleSearch(); // When focus is lost
        });
        maxPriceField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal) handleSearch(); // When focus is lost
        });
    }

    private void setupColumns() {
        colId.setCellValueFactory(c ->
                new SimpleStringProperty(String.valueOf(c.getValue().getId())));

        colType.setCellValueFactory(c ->
                new SimpleStringProperty(
                        c.getValue().getTypeIcon() + "  " + c.getValue().getTypeLabel()));

        colCompany.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getCompanyName()));


        colRoute.setCellValueFactory(c ->
                new SimpleStringProperty(
                        c.getValue().getDepartureCity() + "  →  " + c.getValue().getArrivalCity()));

        colPrice.setCellValueFactory(c ->
                new SimpleStringProperty(
                        String.format("%.2f €", c.getValue().getPrice())));

        colDuration.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getDurationFormatted()));


        colSeats.setCellValueFactory(c ->
                new SimpleStringProperty(String.valueOf(c.getValue().getAvailableSeats())));
        colSeats.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                int seats = Integer.parseInt(item);
                setStyle(seats > 0
                        ? "-fx-text-fill: #065f46; -fx-font-weight: bold;"
                        : "-fx-text-fill: #991b1b; -fx-font-weight: bold;");
            }
        });

        colCreated.setCellValueFactory(c -> {
            var dt = c.getValue().getCreatedAt();
            return new SimpleStringProperty(dt != null ? dt.format(DATE_FMT) : "—");
        });

        // Schedules count column
        colSchedules.setCellValueFactory(c -> {
            try {
                int count = service.findSchedulesByTransport(c.getValue().getId()).size();
                return new SimpleStringProperty(count + " horaire(s)");
            } catch (SQLException e) {
                return new SimpleStringProperty("—");
            }
        });

        // Actions column — View, Edit, Delete buttons
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnView   = new Button("👁");
            private final Button btnEdit   = new Button("✏");
            private final Button btnDelete = new Button("🗑");
            private final HBox   box       = new HBox(6, btnView, btnEdit, btnDelete);

            {
                // Style the action buttons
                btnView.setStyle(
                        "-fx-background-color: #dbeafe; -fx-text-fill: #1e40af;" +
                                "-fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 14px;");
                btnEdit.setStyle(
                        "-fx-background-color: #fef3c7; -fx-text-fill: #92400e;" +
                                "-fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 14px;");
                btnDelete.setStyle(
                        "-fx-background-color: #fee2e2; -fx-text-fill: #991b1b;" +
                                "-fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 14px;");

                btnView.setOnAction(e -> handleView(getTableView().getItems().get(getIndex())));
                btnEdit.setOnAction(e -> handleEdit(getTableView().getItems().get(getIndex())));
                btnDelete.setOnAction(e -> handleDelete(getTableView().getItems().get(getIndex())));
            }

            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        transportTable.setItems(data);
    }

    // ── Data loading ──────────────────────────────────────────────────────
    private void loadData() {
        loadData(null, null, null, null, "id", "DESC");
    }

    private void loadData(String query, String type,
                          Double minPrice, Double maxPrice,
                          String sort, String order) {
        try {
            List<Transport> results;

            // Check if all filters are at default values
            boolean hasFilters = (query != null && !query.isBlank())
                    || (type != null && !type.isBlank())
                    || minPrice != null
                    || maxPrice != null;

            if (!hasFilters) {
                results = service.findAll();
                System.out.println("[DEBUG] Loading all transports: " + results.size() + " found");
            } else {
                System.out.println("[DEBUG] Searching with filters - query: " + query
                        + ", type: " + type + ", minPrice: " + minPrice + ", maxPrice: " + maxPrice);
                results = service.search(query, type, minPrice, maxPrice, sort, order);
                System.out.println("[DEBUG] Search results: " + results.size() + " found");
            }

            data.setAll(results);

            // Force the schedule count column to re-query the DB for every row
            transportTable.refresh();

            countLabel.setText(results.size() + " transport(s) trouvé(s)");
            statusLabel.setText("Données chargées avec succès.");
        } catch (SQLException e) {
            System.err.println("[ERROR] loadData failed: " + e.getMessage());
            e.printStackTrace();
            showError("Erreur de chargement: " + e.getMessage());
        }
    }

    // ── FXML action handlers ──────────────────────────────────────────────
    @FXML
    private void handleNew() {
        openForm(null);
    }

    @FXML
    private void handleRefresh() {
        searchField.clear();
        typeFilter.getSelectionModel().selectFirst();
        minPriceField.clear();
        maxPriceField.clear();
        loadData();
        statusLabel.setText("Liste actualisée.");
    }

    @FXML
    private void handleSearch() {
        String query    = searchField.getText().isBlank() ? null : searchField.getText().trim();
        String selected = typeFilter.getValue();
        String type     = (selected == null || selected.equals("Tous les types")) ? null : selected;
        Double minPrice = parseDouble(minPriceField.getText());
        Double maxPrice = parseDouble(maxPriceField.getText());
        String sort     = sortField.getValue() != null ? sortField.getValue() : "id";
        String order    = sortOrder.getValue() != null ? sortOrder.getValue() : "DESC";

        System.out.println("[DEBUG] handleSearch called - query: '" + query
                + "', type: '" + type + "', min: " + minPrice + ", max: " + maxPrice);

        loadData(query, type, minPrice, maxPrice, sort, order);
    }

    @FXML
    private void handleReset() {
        searchField.clear();
        typeFilter.getSelectionModel().selectFirst();
        minPriceField.clear();
        maxPriceField.clear();
        sortField.getSelectionModel().selectFirst();
        sortOrder.getSelectionModel().selectFirst();
        loadData();
    }

    // ── Statistics handler ───────────────────────────────────────────────
    @FXML
    private void handleStats() {
        StatsDialog.show();
    }

    private void handleView(Transport t) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Détails du transport");
        alert.setHeaderText(t.getTypeIcon() + "  " + t.getCompanyName());
        alert.setContentText(
                "Type       : " + t.getTypeLabel()        + "\n" +
                        "Trajet     : " + t.getDepartureCity() + " → " + t.getArrivalCity() + "\n" +
                        "Prix       : " + String.format("%.2f €", t.getPrice()) + "\n" +
                        "Durée      : " + t.getDurationFormatted() + "\n" +
                        "Places     : " + t.getAvailableSeats()   + "\n" +
                        "Créé le    : " + (t.getCreatedAt() != null ? t.getCreatedAt().format(DATE_FMT) : "—") + "\n\n" +
                        (t.getDescription() != null ? t.getDescription() : "")
        );
        alert.showAndWait();
    }

    private void handleEdit(Transport t) {
        openForm(t);
    }

    private void handleDelete(Transport t) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmer la suppression");
        confirm.setHeaderText("Supprimer ce transport ?");
        confirm.setContentText(
                "Compagnie : " + t.getCompanyName() + "\n" +
                        "Trajet    : " + t.getDepartureCity() + " → " + t.getArrivalCity() + "\n\n" +
                        "⚠ Tous les horaires associés seront également supprimés.\n" +
                        "Cette action est irréversible."
        );
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                service.delete(t.getId());
                data.remove(t);
                countLabel.setText(data.size() + " transport(s) trouvé(s)");
                statusLabel.setText("Transport supprimé avec succès.");
                showSuccess("Transport \"" + t.getCompanyName() + "\" supprimé.");
            } catch (SQLException e) {
                showError("Erreur lors de la suppression: " + e.getMessage());
            }
        }
    }

    // ── Form navigation ───────────────────────────────────────────────────
    private void openForm(Transport transport) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/tn/esprit/TransportForm.fxml"));
            Parent root = loader.load();

            TransportFormController formCtrl = loader.getController();
            formCtrl.setTransport(transport);
            formCtrl.setOnSaved(this::loadData);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(transport == null ? "Nouveau transport" : "Modifier le transport");
            stage.setScene(new Scene(root, 840, 700));
            stage.setResizable(true);
            stage.showAndWait();

        } catch (IOException e) {
            showError("Impossible d'ouvrir le formulaire: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────
    private Double parseDouble(String s) {
        if (s == null || s.isBlank()) return null;
        try { return Double.parseDouble(s.trim()); }
        catch (NumberFormatException e) { return null; }
    }

    private void showError(String msg) {
        statusLabel.setText("❌ " + msg);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Erreur");
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    private void showSuccess(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Succès");
        alert.setHeaderText(null);
        alert.setContentText("✅  " + msg);
        alert.showAndWait();
    }
}