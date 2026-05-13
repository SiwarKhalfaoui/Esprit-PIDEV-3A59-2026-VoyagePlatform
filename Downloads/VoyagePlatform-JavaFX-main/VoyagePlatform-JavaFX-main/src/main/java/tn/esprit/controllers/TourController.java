package tn.esprit.controllers;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.FileChooser;

import tn.esprit.entities.Guide;
import tn.esprit.entities.Tour;
import tn.esprit.entities.TourCategory;
import tn.esprit.entities.TourPhoto;
import tn.esprit.entities.TourSchedule;
import tn.esprit.services.TourService;
import tn.esprit.services.TourPhotoService;
import tn.esprit.services.ScheduleService;
import tn.esprit.utils.ImageCellFactory;
import tn.esprit.utils.ValidationUtil;

import javafx.scene.control.DatePicker;

import java.io.File;
import java.sql.SQLException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TourController {

    // ── TableView ──────────────────────────────────────────────────────────
    @FXML private TableView<Tour>            tableView;
    @FXML private TableColumn<Tour, String>  colPhoto;
    @FXML private TableColumn<Tour, Integer> colId;
    @FXML private TableColumn<Tour, String>  colTitle;
    @FXML private TableColumn<Tour, String>  colLocation;
    @FXML private TableColumn<Tour, Double>  colPrice;
    @FXML private TableColumn<Tour, Integer> colDuration;
    @FXML private TableColumn<Tour, String>  colCategory;
    @FXML private TableColumn<Tour, String>  colGuide;
    @FXML private TableColumn<Tour, Boolean> colActive;

    // ── Search ─────────────────────────────────────────────────────────────
    @FXML private TextField        tfSearch;
    @FXML private ComboBox<String> cbSearchFilter;

    // ── Form fields ────────────────────────────────────────────────────────
    @FXML private TextField              tfTitle;
    @FXML private TextArea               taDescription;
    @FXML private TextField              tfPrice;
    @FXML private TextField              tfDuration;
    @FXML private TextField              tfLocation;
    @FXML private ComboBox<TourCategory> cbCategory;
    @FXML private ComboBox<Guide>        cbGuide;
    @FXML private CheckBox               chkActive;
    @FXML private Label                  lblError;

    // Per-field inline error labels
    @FXML private Label errTitle;
    @FXML private Label errLocation;
    @FXML private Label errPrice;
    @FXML private Label errDuration;
    @FXML private Label errCategory;
    @FXML private Label errGuide;
    @FXML private Label errDescription;
    @FXML private Label errScheduleDate;
    @FXML private Label errScheduleTime;
    @FXML private Label errScheduleLocation;

    // ── Schedule fields ────────────────────────────────────────────────────
    @FXML private DatePicker dpScheduleDate;
    @FXML private TextField  tfScheduleTime;
    @FXML private TextField  tfScheduleLocation;
    @FXML private TextField  tfScheduleNotes;

    // ── Map ────────────────────────────────────────────────────────────────
    @FXML private WebView   mapView;
    private       WebEngine webEngine;

    // ── Photos ─────────────────────────────────────────────────────────────
    @FXML private HBox         photoStrip;
    private final List<String> pendingPhotos = new ArrayList<>();

    // ── Form container + ScrollPane references ─────────────────────────────
    @FXML private VBox        formContainer;
    @FXML private Label       formTitleLabel;
    @FXML private ScrollPane  mainScrollPane;

    // ── Symfony uploads base paths ─────────────────────────────────────────
    private static final String SYMFONY_TOURS_PATH =
            "C:\\Users\\YatoSama\\Desktop\\projet Pi\\TestClone\\public\\uploads\\tours\\";

    // ── State ──────────────────────────────────────────────────────────────
    private final TourService          service         = new TourService();
    private final TourPhotoService     photoService    = new TourPhotoService();
    private final ScheduleService      scheduleService = new ScheduleService();
    private final ObservableList<Tour> tourData        = FXCollections.observableArrayList();
    private       FilteredList<Tour>   filtered;
    private       Tour                 selectedTour    = null;
    private       TourSchedule         selectedSchedule = null;

    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "tour-worker");
        t.setDaemon(true);
        return t;
    });

    // ── Navigation ─────────────────────────────────────────────────────────
    @FXML private void goToDashboard()    { loadView("/tn/esprit/views/DashboardTour.fxml", tableView); }
    @FXML private void goToGuides()       { loadView("/tn/esprit/views/Guide.fxml",         tableView); }
    @FXML private void goToCategories()   { loadView("/tn/esprit/views/Category.fxml",      tableView); }
    @FXML private void handleRefresh()    { refreshView(); }
    @FXML private void refreshDashboard() { refreshView(); }

    @FXML
    private void handleNewTour() {
        clearForm();
        tableView.getSelectionModel().clearSelection();
        if (formTitleLabel != null) {
            formTitleLabel.setText("✏  New Tour — Fill in the details below");
        }
        scrollToForm();
        highlightForm();
    }

    private void scrollToForm() {
        if (mainScrollPane != null && formContainer != null) {
            javafx.animation.Timeline scrollAnim = new javafx.animation.Timeline(
                    new javafx.animation.KeyFrame(
                            javafx.util.Duration.millis(300),
                            e -> {
                                double formY = formContainer.getBoundsInParent().getMinY();
                                double viewportHeight = mainScrollPane.getViewportBounds().getHeight();
                                double targetVvalue = (formY - 20) / (mainScrollPane.getContent().getBoundsInParent().getHeight() - viewportHeight);
                                targetVvalue = Math.max(0, Math.min(1, targetVvalue));
                                mainScrollPane.setVvalue(targetVvalue);
                            }
                    )
            );
            scrollAnim.setCycleCount(1);
            scrollAnim.play();
        }
    }

    private void highlightForm() {
        if (formContainer == null) return;
        String normalStyle = "-fx-background-color: white; -fx-background-radius: 12;" +
                "-fx-border-color: #E4E7EC; -fx-border-radius: 12;" +
                "-fx-border-width: 2; -fx-padding: 16 20 18 20;";
        String highlightStyle = "-fx-background-color: #F6FEF9; -fx-background-radius: 12;" +
                "-fx-border-color: #12B76A; -fx-border-radius: 12;" +
                "-fx-border-width: 3; -fx-padding: 16 20 18 20;";
        formContainer.setStyle(highlightStyle);
        javafx.animation.Timeline revertAnim = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(
                        javafx.util.Duration.millis(2000),
                        e -> formContainer.setStyle(normalStyle)
                )
        );
        revertAnim.setCycleCount(1);
        revertAnim.play();
    }

    // ── Init ───────────────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        setupTableColumns();
        setupSearchFilter();
        loadComboBoxes();
        loadTours();
        setupSearch();
        setupMap();
        setupLocationAutoMap();
        setupGuideFiltering();

        tableView.getSelectionModel().selectedItemProperty().addListener(
                (obs, o, n) -> {
                    if (n != null) {
                        populateForm(n);
                        if (formTitleLabel != null) {
                            formTitleLabel.setText("✏  Editing: " + n.getTitle());
                        }
                    }
                });

        if (lblError != null) {
            lblError.setVisible(false);
            lblError.setManaged(false);
            lblError.textProperty().addListener((obs, o, n) -> {
                boolean hasText = n != null && !n.trim().isEmpty();
                lblError.setVisible(hasText);
                lblError.setManaged(hasText);
            });
        }
    }

    // ── COLUMNS ────────────────────────────────────────────────────────────
    private void setupTableColumns() {
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        colPhoto.setCellValueFactory(new PropertyValueFactory<>("imagePath"));
        colPhoto.setCellFactory(col -> new TableCell<Tour, String>() {
            private final ImageView iv = new ImageView();
            { iv.setFitWidth(62); iv.setFitHeight(54); iv.setPreserveRatio(true); }
            @Override protected void updateItem(String path, boolean empty) {
                super.updateItem(path, empty);
                if (empty || path == null) { setGraphic(null); return; }
                File f = resolveImageFile(path);
                if (f != null && f.exists()) {
                    iv.setImage(new Image(f.toURI().toString(), true));
                    setGraphic(iv);
                } else {
                    setGraphic(null);
                }
            }
        });
        colId.setCellValueFactory      (new PropertyValueFactory<>("id"));
        colTitle.setCellValueFactory   (new PropertyValueFactory<>("title"));
        colLocation.setCellValueFactory(new PropertyValueFactory<>("location"));
        colPrice.setCellValueFactory   (new PropertyValueFactory<>("price"));
        colDuration.setCellValueFactory(new PropertyValueFactory<>("duration"));
        colActive.setCellValueFactory  (new PropertyValueFactory<>("active"));
        colCategory.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategoryName()));
        colGuide.setCellValueFactory   (c -> new SimpleStringProperty(c.getValue().getGuideName()));
        tableView.setItems(tourData);
    }

    // ── SEARCH ─────────────────────────────────────────────────────────────
    private void setupSearchFilter() {
        if (cbSearchFilter != null) {
            cbSearchFilter.setItems(FXCollections.observableArrayList(
                    "All Fields", "Title", "Location", "Guide", "Category"));
            cbSearchFilter.setValue("All Fields");
        }
    }

    private void setupSearch() {
        filtered = new FilteredList<>(tourData, p -> true);
        tableView.setItems(filtered);

        Runnable applyFilter = () -> {
            String query = tfSearch != null ? tfSearch.getText().trim().toLowerCase() : "";
            String field = cbSearchFilter != null ? cbSearchFilter.getValue() : "All Fields";

            filtered.setPredicate(tour -> {
                if (query.trim().isEmpty()) return true;
                if (query.contains("-")) {
                    try {
                        String[] parts = query.split("-");
                        double min = Double.parseDouble(parts[0].trim());
                        double max = Double.parseDouble(parts[1].trim());
                        return tour.getPrice() >= min && tour.getPrice() <= max;
                    } catch (Exception ignored) {}
                }
                switch (field) {
                    case "Title":    return tour.getTitle().toLowerCase().contains(query);
                    case "Location": return tour.getLocation().toLowerCase().contains(query);
                    case "Guide":    return tour.getGuideName().toLowerCase().contains(query);
                    case "Category": return tour.getCategoryName().toLowerCase().contains(query);
                    default:
                        return tour.getTitle().toLowerCase().contains(query)
                                || tour.getLocation().toLowerCase().contains(query)
                                || tour.getGuideName().toLowerCase().contains(query)
                                || tour.getCategoryName().toLowerCase().contains(query)
                                || String.valueOf(tour.getPrice()).contains(query);
                }
            });
        };

        if (tfSearch      != null) tfSearch.textProperty().addListener((obs, o, n) -> applyFilter.run());
        if (cbSearchFilter != null) cbSearchFilter.valueProperty().addListener((obs, o, n) -> applyFilter.run());
    }

    // ── MAP ────────────────────────────────────────────────────────────────
    private void setupMap() {
        webEngine = mapView.getEngine();
        webEngine.loadContent(buildLeafletHtml("Tunisia", 33.8869, 9.5375, 6));
    }

    private void setupLocationAutoMap() {
        tfLocation.focusedProperty().addListener((obs, wasFocused, isNow) -> {
            if (!isNow) searchLocationOnMap(tfLocation.getText());
        });
        tfLocation.setOnAction(e -> searchLocationOnMap(tfLocation.getText()));
    }

    private void searchLocationOnMap(String location) {
        if (location == null || location.trim().isEmpty()) return;
        String encoded = URLEncoder.encode(location.trim(), StandardCharsets.UTF_8);
        String geocodeUrl = "https://nominatim.openstreetmap.org/search?format=json&limit=1&q=" + encoded;
        webEngine.executeScript(
                "fetch('" + geocodeUrl + "')" +
                        ".then(r=>r.json())" +
                        ".then(d=>{ if(d&&d.length>0){ flyTo(parseFloat(d[0].lat),parseFloat(d[0].lon),'" +
                        location.replace("'", "\\'") + "'); }})" +
                        ".catch(e=>console.log('geocode err',e));"
        );
    }

    private String buildLeafletHtml(String label, double lat, double lng, int zoom) {
        String esc = label.replace("'", "\\'");
        return String.format(
                "<!DOCTYPE html><html><head>" +
                        "<meta charset='utf-8'/>" +
                        "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>" +
                        "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>" +
                        "<style>*{margin:0;padding:0;box-sizing:border-box}html,body,#map{width:100%%;height:100%%}</style>" +
                        "</head><body>" +
                        "<div id='map'></div>" +
                        "<script>" +
                        "var map=L.map('map').setView([%f,%f],%d);" +
                        "L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png'," +
                        "  {attribution:'\u00a9 OpenStreetMap',maxZoom:19}).addTo(map);" +
                        "var marker=L.marker([%f,%f]).addTo(map).bindPopup('%s').openPopup();" +
                        "function flyTo(lat,lng,lbl){" +
                        "  map.flyTo([lat,lng],12,{animate:true,duration:1.2});" +
                        "  marker.setLatLng([lat,lng]).setPopupContent(lbl).openPopup();}" +
                        "</script></body></html>",
                lat, lng, zoom, lat, lng, esc);
    }

    // ── PHOTOS ─────────────────────────────────────────────────────────────
    @FXML
    private void handleAddPhotos() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Tour Photos");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        List<File> files = chooser.showOpenMultipleDialog(tfTitle.getScene().getWindow());
        if (files != null) {
            for (File file : files) {
                try {
                    // Copy into Symfony uploads/tours/ and store only the filename
                    File dest = new File(SYMFONY_TOURS_PATH + file.getName());
                    java.nio.file.Files.copy(
                            file.toPath(), dest.toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    pendingPhotos.add(file.getName());   // ← filename only
                    addPhotoThumb(file.getName());
                } catch (Exception e) {
                    showError("Could not copy image \"" + file.getName() + "\": " + e.getMessage());
                }
            }
        }
    }

    /**
     * Resolves a tour image path stored in DB.
     * Tries Symfony uploads/tours/ folder first (just filename),
     * then falls back to treating it as an absolute path (legacy).
     */
    private File resolveImageFile(String imagePath) {
        if (imagePath == null || imagePath.trim().isEmpty()) return null;
        // 1. Try Symfony tours folder
        File f = new File(SYMFONY_TOURS_PATH + imagePath);
        if (f.exists()) return f;
        // 2. Fallback: absolute path
        f = new File(imagePath);
        if (f.exists()) return f;
        return null;
    }

    private void addPhotoThumb(String path) {
        File f = resolveImageFile(path);
        if (f == null || !f.exists()) return;
        ImageView thumb = new ImageView(new Image(f.toURI().toString()));
        thumb.setFitWidth(80); thumb.setFitHeight(70); thumb.setPreserveRatio(true);
        Button btnRemove = new Button("✕");
        btnRemove.setStyle("-fx-background-color:#e74c3c;-fx-text-fill:white;-fx-font-size:9;" +
                "-fx-cursor:hand;-fx-padding:2 5 2 5;-fx-background-radius:4;");
        VBox card = new VBox(4, thumb, btnRemove);
        card.setStyle("-fx-background-color:white;-fx-border-color:#E8E4DC;-fx-border-radius:8;" +
                "-fx-background-radius:8;-fx-padding:6;-fx-alignment:center;");
        btnRemove.setOnAction(e -> { photoStrip.getChildren().remove(card); pendingPhotos.remove(path); });
        photoStrip.getChildren().add(card);
    }

    private void loadExistingPhotos(int tourId) {
        photoStrip.getChildren().clear();
        pendingPhotos.clear();
        try {
            for (TourPhoto p : photoService.findByTourId(tourId)) {
                pendingPhotos.add(p.getImagePath());
                addPhotoThumb(p.getImagePath());
            }
        } catch (SQLException e) { showError("Could not load photos: " + e.getMessage()); }
    }

    // ── CRUD ───────────────────────────────────────────────────────────────
    @FXML
    private void handleAdd() {
        clearFieldErrors();
        List<String> errors = ValidationUtil.validateTour(
                tfTitle.getText(), taDescription.getText(), tfPrice.getText(),
                tfDuration.getText(), tfLocation.getText(),
                getPriceMin(), getPriceMax(), cbGuide.getValue(), cbCategory.getValue());
        if (!errors.isEmpty()) { showFieldErrors(errors); return; }

        Tour tour = buildFromForm();
        if (!pendingPhotos.isEmpty()) tour.setImagePath(pendingPhotos.get(0));

        List<String> scheduleErrors = validateScheduleForm();
        if (!scheduleErrors.isEmpty()) {
            showFieldErrors(scheduleErrors);
            return;
        }

        try {
            service.add(tour);
            if (!pendingPhotos.isEmpty()) photoService.addAll(tour.getId(), pendingPhotos);
            saveOrUpdateSchedule(tour);

            tourData.add(tour);
            clearForm();
            showInfo("Tour added successfully! ✅");
        } catch (IllegalArgumentException e) { showWarning("Tour Already Exists", e.getMessage());
        } catch (SQLException e)             { showError("Database error: " + e.getMessage()); }
    }

    @FXML
    private void handleUpdate() {
        if (selectedTour == null) { showError("Select a tour from the table first."); return; }
        clearFieldErrors();
        List<String> errors = ValidationUtil.validateTour(
                tfTitle.getText(), taDescription.getText(), tfPrice.getText(),
                tfDuration.getText(), tfLocation.getText(),
                getPriceMin(), getPriceMax(), cbGuide.getValue(), cbCategory.getValue());
        if (!errors.isEmpty()) { showFieldErrors(errors); return; }

        Tour updated = buildFromForm();
        updated.setId(selectedTour.getId());
        if (!pendingPhotos.isEmpty()) updated.setImagePath(pendingPhotos.get(0));

        try {
            service.update(updated);
            photoService.deleteAllForTour(updated.getId());
            if (!pendingPhotos.isEmpty()) photoService.addAll(updated.getId(), pendingPhotos);
            saveOrUpdateSchedule(updated);

            loadTours();
            clearForm();
            showInfo("Tour updated successfully! ✅");
        } catch (IllegalArgumentException e) { showWarning("Tour Already Exists", e.getMessage());
        } catch (SQLException e)             { showError("Database error: " + e.getMessage()); }
    }

    @FXML
    private void handleDelete() {
        if (selectedTour == null) { showError("Select a tour to delete."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete tour \"" + selectedTour.getTitle() + "\"?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("⚠️ This action cannot be undone.");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    service.delete(selectedTour.getId());
                    tourData.remove(selectedTour);
                    clearForm();
                    showInfo("Tour deleted.");
                } catch (SQLException e) { showError("Database error: " + e.getMessage()); }
            }
        });
    }

    @FXML private void handleClear() {
        clearForm();
        if (formTitleLabel != null) {
            formTitleLabel.setText("Tour Details");
        }
    }

    @FXML
    private void refreshView() {
        loadComboBoxes();
        loadTours();
        clearForm();
    }

    // ── DATA ───────────────────────────────────────────────────────────────
    private void loadTours() {
        try { tourData.setAll(service.findAll()); }
        catch (SQLException e) { showError("Could not load tours: " + e.getMessage()); }
    }

    private void loadComboBoxes() {
        try {
            cbCategory.setItems(FXCollections.observableArrayList(service.findAllCategories()));
            cbGuide.setItems   (FXCollections.observableArrayList(service.findAllGuides()));
        } catch (SQLException e) { showError("Could not load dropdowns: " + e.getMessage()); }
    }

    private Tour buildFromForm() {
        Tour t = new Tour();
        t.setTitle      (tfTitle.getText().trim());
        t.setDescription(taDescription.getText().trim());
        t.setPrice      (Double.parseDouble(tfPrice.getText().trim()));
        t.setDuration   (Integer.parseInt(tfDuration.getText().trim()));
        t.setLocation   (tfLocation.getText().trim());
        t.setActive     (chkActive.isSelected());
        t.setCategory   (cbCategory.getValue());
        t.setGuide      (cbGuide.getValue());
        return t;
    }

    private void populateForm(Tour tour) {
        selectedTour = tour;
        selectedSchedule = null;

        tfTitle.setText      (tour.getTitle());
        taDescription.setText(tour.getDescription());
        tfPrice.setText      (String.valueOf(tour.getPrice()));
        tfDuration.setText   (String.valueOf(tour.getDuration()));
        tfLocation.setText   (tour.getLocation());
        chkActive.setSelected(tour.isActive());
        cbCategory.setValue  (tour.getCategory());

        try {
            List<TourSchedule> schedules = scheduleService.findByTourId(tour.getId());
            if (!schedules.isEmpty()) {
                selectedSchedule = schedules.get(0);
                if (dpScheduleDate != null)
                    dpScheduleDate.setValue(selectedSchedule.getScheduleDate());
                if (tfScheduleTime != null && selectedSchedule.getStartTime() != null)
                    tfScheduleTime.setText(selectedSchedule.getStartTime().toString());
                if (tfScheduleLocation != null)
                    tfScheduleLocation.setText(selectedSchedule.getMeetingPoint() != null
                            ? selectedSchedule.getMeetingPoint() : "");
                if (tfScheduleNotes != null)
                    tfScheduleNotes.setText(selectedSchedule.getAdminNotes() != null
                            ? selectedSchedule.getAdminNotes() : "");
            } else {
                if (dpScheduleDate     != null) dpScheduleDate.setValue(null);
                if (tfScheduleTime     != null) tfScheduleTime.clear();
                if (tfScheduleLocation != null) tfScheduleLocation.clear();
                if (tfScheduleNotes    != null) tfScheduleNotes.clear();
            }
        } catch (SQLException e) {
            showError("Could not load schedule: " + e.getMessage());
        }

        cbGuide.setValue(tour.getGuide());
        if (lblError != null) lblError.setText("");
        searchLocationOnMap(tour.getLocation());
        loadExistingPhotos(tour.getId());
        scrollToForm();
    }

    private void clearForm() {
        selectedTour = null;
        selectedSchedule = null;
        tfTitle.clear(); taDescription.clear(); tfPrice.clear();
        tfDuration.clear(); tfLocation.clear();
        chkActive.setSelected(true);
        cbCategory.setValue(null); cbGuide.setValue(null);
        if (lblError != null) lblError.setText("");
        clearFieldErrors();
        pendingPhotos.clear();
        photoStrip.getChildren().clear();

        if (dpScheduleDate     != null) dpScheduleDate.setValue(null);
        if (tfScheduleTime     != null) tfScheduleTime.clear();
        if (tfScheduleLocation != null) tfScheduleLocation.clear();
        if (tfScheduleNotes    != null) tfScheduleNotes.clear();

        try {
            webEngine.executeScript(
                    "map.flyTo([33.8869,9.5375],6,{animate:false});" +
                            "marker.setLatLng([33.8869,9.5375]).closePopup();"
            );
        } catch (Exception ignored) {}

        tableView.getSelectionModel().clearSelection();
        if (tfSearch != null) tfSearch.clear();
    }

    private void setupGuideFiltering() {
        cbGuide.setDisable(true);
        if (dpScheduleDate != null)
            dpScheduleDate.valueProperty().addListener((obs, old, newVal) -> refreshGuideList());
        if (tfScheduleTime != null)
            tfScheduleTime.textProperty().addListener((obs, old, newVal) -> {
                if (newVal != null && newVal.matches("\\d{2}:\\d{2}")) {
                    refreshGuideList();
                } else if (newVal == null || newVal.trim().isEmpty()) {
                    refreshGuideList();
                }
            });
    }

    private void refreshGuideList() {
        LocalDate date    = dpScheduleDate != null ? dpScheduleDate.getValue() : null;
        String    timeStr = tfScheduleTime != null ? tfScheduleTime.getText()  : null;

        try {
            if (date == null || timeStr == null || !timeStr.matches("\\d{2}:\\d{2}")) {
                cbGuide.setItems(FXCollections.observableArrayList());
                cbGuide.setDisable(true);
                if (errGuide != null) errGuide.setText("Please pick a Date and Time first.");
            } else {
                LocalTime time = LocalTime.parse(timeStr);
                List<Guide> availableGuides = service.findAvailableGuides(date, time);
                cbGuide.setItems(FXCollections.observableArrayList(availableGuides));
                cbGuide.setDisable(false);
                if (availableGuides.isEmpty()) {
                    if (errGuide != null) errGuide.setText("No guides available for this slot.");
                    cbGuide.setDisable(true);
                } else {
                    if (errGuide != null) errGuide.setText("");
                }
            }
        } catch (SQLException e) {
            showError("Could not filter guides: " + e.getMessage());
        }
    }

    // ── FIX: null-safe saveOrUpdateSchedule ───────────────────────────────
    private void saveOrUpdateSchedule(Tour tour) {
        if (dpScheduleDate == null || dpScheduleDate.getValue() == null) return;
        if (tour.getGuide() == null) return;

        try {
            // Safe getText() calls — guard against null field or null text
            String timeText = "09:00";
            if (tfScheduleTime != null && tfScheduleTime.getText() != null
                    && !tfScheduleTime.getText().trim().isEmpty()) {
                timeText = tfScheduleTime.getText().trim();
            }

            String[] parts = timeText.split(":");
            int hour   = Integer.parseInt(parts[0]);
            int minute = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;

            LocalDate date  = dpScheduleDate.getValue();
            LocalTime start = LocalTime.of(hour, minute);
            LocalTime end   = start.plusHours(tour.getDuration() > 0 ? tour.getDuration() * 24L : 2L);

            TourSchedule s = (selectedSchedule != null) ? selectedSchedule : new TourSchedule();
            s.setTourId         (tour.getId());
            s.setGuideId        (tour.getGuide().getId());
            s.setGuide          (tour.getGuide());
            s.setTour           (tour);
            s.setScheduleDate   (date);
            s.setStartTime      (start);
            s.setEndTime        (end);
            s.setMaxParticipants(10);
            s.setStatus         (TourSchedule.STATUS_PENDING);

            // ── FIX: null-safe meeting point ──────────────────────────────
            if (tfScheduleLocation != null && tfScheduleLocation.getText() != null) {
                s.setMeetingPoint(tfScheduleLocation.getText().trim());
            } else {
                s.setMeetingPoint("");
            }

            // ── FIX: null-safe admin notes ────────────────────────────────
            if (tfScheduleNotes != null && tfScheduleNotes.getText() != null) {
                s.setAdminNotes(tfScheduleNotes.getText().trim());
            } else {
                s.setAdminNotes("");
            }

            if (s.getId() > 0) {
                scheduleService.update(s);
            } else {
                scheduleService.create(s);
            }

        } catch (Exception e) {
            showError("Schedule Error: " + e.getMessage());
        }
    }

    private List<String> validateScheduleForm() {
        List<String> errors = new ArrayList<>();
        if (dpScheduleDate == null || dpScheduleDate.getValue() == null) {
            errors.add("Schedule Date is required.");
        }
        String time = tfScheduleTime != null ? tfScheduleTime.getText() : null;
        if (time == null || time.trim().isEmpty()) {
            errors.add("Schedule Time is required.");
        } else if (!time.matches("\\d{2}:\\d{2}")) {
            errors.add("Time must be in HH:mm format.");
        }
        String meetingPoint = tfScheduleLocation != null ? tfScheduleLocation.getText() : null;
        if (meetingPoint == null || meetingPoint.trim().isEmpty()) {
            errors.add("Meeting Point is required.");
        }
        return errors;
    }

    // ── VALIDATION ─────────────────────────────────────────────────────────
    private void showFieldErrors(List<String> errors) {
        for (String e : errors) {
            String low = e.toLowerCase();
            if (low.contains("title"))         setLabelIfExists(errTitle,           e);
            if (low.contains("description"))   setLabelIfExists(errDescription,     e);
            if (low.contains("price"))         setLabelIfExists(errPrice,           e);
            if (low.contains("duration"))      setLabelIfExists(errDuration,        e);
            if (low.contains("location"))      setLabelIfExists(errLocation,        e);
            if (low.contains("category"))      setLabelIfExists(errCategory,        e);
            if (low.contains("guide"))         setLabelIfExists(errGuide,           e);
            if (low.contains("schedule date")) setLabelIfExists(errScheduleDate,    e);
            if (low.contains("schedule time") || low.contains("hh:mm"))
                setLabelIfExists(errScheduleTime,    e);
            if (low.contains("meeting point")) setLabelIfExists(errScheduleLocation,e);
        }
    }

    private void clearFieldErrors() {
        setLabelIfExists(errTitle, "");        setLabelIfExists(errDescription, "");
        setLabelIfExists(errPrice, "");        setLabelIfExists(errDuration, "");
        setLabelIfExists(errLocation, "");     setLabelIfExists(errCategory, "");
        setLabelIfExists(errGuide, "");
        setLabelIfExists(errScheduleDate, ""); setLabelIfExists(errScheduleTime, "");
        setLabelIfExists(errScheduleLocation, "");
    }

    private void setLabelIfExists(Label lbl, String text) {
        if (lbl != null) lbl.setText(text);
    }

    private double getPriceMin() { TourCategory c = cbCategory.getValue(); return c != null ? c.getMinPrice() : 0; }
    private double getPriceMax() { TourCategory c = cbCategory.getValue(); return c != null ? c.getMaxPrice() : Double.MAX_VALUE; }

    // ── NAVIGATION ─────────────────────────────────────────────────────────
    private void loadView(String path, Node ref) {
        try {
            java.net.URL url = getClass().getResource(path);
            if (url == null) { System.err.println("❌ FXML not found: " + path); return; }
            Node content = FXMLLoader.load(url);

            if (ref != null && ref.getScene() != null) {
                Node center = ref.getScene().lookup("#centerPane");
                if (center instanceof StackPane) {
                    StackPane sp = (StackPane) center;
                    if (content instanceof Region) {
                        Region region = (Region) content;
                        region.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                        region.prefWidthProperty().bind(sp.widthProperty());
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
                    if (content instanceof Region) {
                        Region region = (Region) content;
                        region.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                        region.prefWidthProperty().bind(sp.widthProperty());
                    }
                    sp.getChildren().setAll(content);
                    return;
                }
                if (current instanceof BorderPane) outerBorderPane = (BorderPane) current;
                current = current.getParent();
            }
            if (outerBorderPane != null) outerBorderPane.setCenter(content);

        } catch (Exception e) { e.printStackTrace(); }
    }

    // ── ALERTS ─────────────────────────────────────────────────────────────
    private void showError(String msg)   { new Alert(Alert.AlertType.ERROR,       msg, ButtonType.OK).showAndWait(); }
    private void showInfo(String msg)    { new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK).showAndWait(); }
    private void showWarning(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        a.setTitle(title); a.setHeaderText("⚠️ " + title); a.showAndWait();
    }

    private void submitTask(Runnable task) {
        executor.submit(() -> {
            try { task.run(); }
            catch (Exception e) { System.err.println("[task-error] " + e.getMessage()); }
        });
    }
}