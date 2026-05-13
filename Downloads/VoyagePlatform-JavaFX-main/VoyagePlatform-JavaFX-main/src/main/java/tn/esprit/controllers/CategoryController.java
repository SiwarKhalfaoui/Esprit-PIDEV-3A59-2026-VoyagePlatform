package tn.esprit.controllers;

import tn.esprit.entities.TourCategory;
import tn.esprit.services.CategoryService;
import tn.esprit.utils.ValidationUtil;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;

import java.sql.SQLException;
import java.util.List;

public class CategoryController {

    // ── TableView ──────────────────────────────────────────────────────────
    @FXML private TableView<TourCategory>            tableView;
    @FXML private TableColumn<TourCategory, Integer> colId;
    @FXML private TableColumn<TourCategory, String>  colName;
    @FXML private TableColumn<TourCategory, Double>  colMin;
    @FXML private TableColumn<TourCategory, Double>  colMax;

    // ── Search ─────────────────────────────────────────────────────────────
    @FXML private TextField tfSearch;

    // ── Form fields ────────────────────────────────────────────────────────
    @FXML private TextField tfName;
    @FXML private TextField tfMin;
    @FXML private TextField tfMax;
    @FXML private Label     lblError;

    // ── State ──────────────────────────────────────────────────────────────
    private final CategoryService              service  = new CategoryService();
    private final ObservableList<TourCategory> catData  = FXCollections.observableArrayList();
    private       FilteredList<TourCategory>   filtered;
    private       TourCategory                 selected = null;

    // ── Navigation (no SceneManager — walks up to BorderPane) ───────────────
    @FXML private void goToDashboard()  { loadView("/tn/esprit/views/DashboardTour.fxml", tableView); }
    @FXML private void goToTours()      { loadView("/tn/esprit/views/Tour.fxml",          tableView); }
    @FXML private void goToGuides()     { loadView("/tn/esprit/views/Guide.fxml",         tableView); }
    @FXML private void handleRefresh()  { loadCategories(); tableView.getSelectionModel().clearSelection(); clearForm(); }

    // ── Init ───────────────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        setupColumns();
        loadCategories();
        setupSearch();

        tableView.getSelectionModel().selectedItemProperty().addListener(
                (obs, o, n) -> { if (n != null) populateForm(n); });
    }

    private void setupColumns() {
        colId.setCellValueFactory  (c -> new SimpleIntegerProperty(c.getValue().getId()).asObject());
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colMin.setCellValueFactory (c -> new SimpleDoubleProperty(c.getValue().getMinPrice()).asObject());
        colMax.setCellValueFactory (c -> new SimpleDoubleProperty(c.getValue().getMaxPrice()).asObject());
    }

    // ── Search ─────────────────────────────────────────────────────────────

    /**
     * Live search — filters by name, min price, max price.
     * Updates as user types — no button needed.
     */
    private void setupSearch() {
        filtered = new FilteredList<>(catData, p -> true);
        tableView.setItems(filtered);

        if (tfSearch == null) return;

        tfSearch.textProperty().addListener((obs, oldVal, query) -> {
            filtered.setPredicate(cat -> {
                if (query == null || query.trim().isEmpty()) return true;
                String q = query.trim().toLowerCase();

                // Search by name
                if (cat.getName().toLowerCase().contains(q)) return true;

                // Search by price range (e.g. user types "50" → shows categories where 50 fits)
                try {
                    double val = Double.parseDouble(q);
                    if (val >= cat.getMinPrice() && val <= cat.getMaxPrice()) return true;
                } catch (NumberFormatException ignored) {}

                // Search by min or max price string
                return String.valueOf(cat.getMinPrice()).contains(q)
                        || String.valueOf(cat.getMaxPrice()).contains(q);
            });
        });
    }

    // ── CRUD ───────────────────────────────────────────────────────────────

    @FXML
    private void handleAdd() {
        lblError.setText("");
        List<String> errors = ValidationUtil.validateCategory(
                tfName.getText(), tfMin.getText(), tfMax.getText());
        if (!errors.isEmpty()) { lblError.setText(ValidationUtil.formatErrors(errors)); return; }

        TourCategory cat = buildFromForm();
        try {
            service.add(cat);
            catData.add(cat);
            clearForm();
            showInfo("Category added successfully! ✅");
        } catch (IllegalArgumentException e) {
            showWarning("Category Already Exists", e.getMessage());
        } catch (SQLException e) {
            showError("Database error: " + e.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        if (selected == null) { showError("Select a category from the table first."); return; }
        lblError.setText("");
        List<String> errors = ValidationUtil.validateCategory(
                tfName.getText(), tfMin.getText(), tfMax.getText());
        if (!errors.isEmpty()) { lblError.setText(ValidationUtil.formatErrors(errors)); return; }

        TourCategory cat = buildFromForm();
        cat.setId(selected.getId());
        try {
            service.update(cat);
            loadCategories();
            clearForm();
            showInfo("Category updated successfully! ✅");
        } catch (IllegalArgumentException e) {
            showWarning("Category Already Exists", e.getMessage());
        } catch (SQLException e) {
            showError("Database error: " + e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        if (selected == null) { showError("Select a category to delete."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete \"" + selected.getName() + "\"?\nThis will also delete all tours in this category.",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("⚠️ This action cannot be undone.");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    service.delete(selected.getId());
                    catData.remove(selected);
                    clearForm();
                    showInfo("Category deleted.");
                } catch (SQLException e) {
                    showError("Database error: " + e.getMessage());
                }
            }
        });
    }

    @FXML private void handleClear() { clearForm(); }

    // ── Data ───────────────────────────────────────────────────────────────

    private void loadCategories() {
        try { catData.setAll(service.findAll()); }
        catch (SQLException e) { showError("Could not load categories: " + e.getMessage()); }
    }

    private TourCategory buildFromForm() {
        TourCategory c = new TourCategory();
        c.setName    (tfName.getText().trim());
        c.setMinPrice(Double.parseDouble(tfMin.getText().trim()));
        c.setMaxPrice(Double.parseDouble(tfMax.getText().trim()));
        return c;
    }

    private void populateForm(TourCategory c) {
        selected = c;
        tfName.setText(c.getName());
        tfMin.setText (String.valueOf(c.getMinPrice()));
        tfMax.setText (String.valueOf(c.getMaxPrice()));
        lblError.setText("");
    }

    private void clearForm() {
        selected = null;
        tfName.clear(); tfMin.clear(); tfMax.clear();
        lblError.setText("");
        tableView.getSelectionModel().clearSelection();
    }

    // ── Navigation helper ──────────────────────────────────────────────────

    private void loadView(String path, Node ref) {
        try {
            java.net.URL url = getClass().getResource(path);
            if (url == null) { System.err.println("❌ FXML not found: " + path); return; }
            Node content = FXMLLoader.load(url);
            if (ref != null && ref.getScene() != null) {
                Node center = ref.getScene().lookup("#centerPane");
                if (center instanceof StackPane) {
                    StackPane sp = (StackPane) center;
                    if (content instanceof javafx.scene.layout.Region) {
                        javafx.scene.layout.Region r = (javafx.scene.layout.Region) content;
                        r.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                        r.prefWidthProperty().bind(sp.widthProperty());
                        r.prefHeightProperty().bind(sp.heightProperty());
                    }
                    sp.getChildren().setAll(content);
                    return;
                }
            }
            Node current = ref;
            BorderPane outerBorderPane = null;
            while (current != null) {
                if (current instanceof StackPane) {
                    StackPane sp = (StackPane) current;
                    if (content instanceof javafx.scene.layout.Region) {
                        javafx.scene.layout.Region r = (javafx.scene.layout.Region) content;
                        r.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                        r.prefWidthProperty().bind(sp.widthProperty());
                        r.prefHeightProperty().bind(sp.heightProperty());
                    }
                    sp.getChildren().setAll(content);
                    return;
                }
                if (current instanceof BorderPane) {
                    outerBorderPane = (BorderPane) current;
                }
                current = current.getParent();
            }
            if (outerBorderPane != null) {
                outerBorderPane.setCenter(content);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ── Alerts ─────────────────────────────────────────────────────────────

    private void showError(String msg)   { new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK).showAndWait(); }
    private void showInfo(String msg)    { new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK).showAndWait(); }
    private void showWarning(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        a.setTitle(title); a.setHeaderText("⚠️ " + title); a.showAndWait();
    }
}
