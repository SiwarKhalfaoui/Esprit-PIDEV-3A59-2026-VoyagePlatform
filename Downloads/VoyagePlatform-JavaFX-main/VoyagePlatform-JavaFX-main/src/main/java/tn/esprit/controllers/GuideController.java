package tn.esprit.controllers;

import tn.esprit.entities.Guide;
import tn.esprit.services.CountryCodeService;
import tn.esprit.services.GuideService;
import javafx.application.Platform;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;

import java.io.File;
import java.sql.SQLException;

public class GuideController {

    // ── Symfony uploads path ───────────────────────────────────────────────
    private static final String SYMFONY_UPLOADS_PATH =
            "C:\\Users\\YatoSama\\Desktop\\projet Pi\\TestClone\\public\\uploads\\guides\\";

    // ── TableView ──────────────────────────────────────────────────────────
    @FXML private TableView<Guide>            tableView;
    @FXML private TableColumn<Guide, String>  colPhoto;
    @FXML private TableColumn<Guide, Integer> colId;
    @FXML private TableColumn<Guide, String>  colName;
    @FXML private TableColumn<Guide, String>  colEmail;
    @FXML private TableColumn<Guide, String>  colPhone;

    // ── Search ─────────────────────────────────────────────────────────────
    @FXML private TextField tfSearch;

    // ── Form fields ────────────────────────────────────────────────────────
    @FXML private TextField        tfFullName;
    @FXML private TextField        tfEmail;
    @FXML private TextField        tfPhone;
    @FXML private ComboBox<String> cbCountryCode;
    @FXML private Label            lblImagePath;
    @FXML private ImageView        imgPreview;

    // ── Inline error labels ────────────────────────────────────────────────
    @FXML private Label errFullName;
    @FXML private Label errEmail;
    @FXML private Label errPhone;

    // ── State ──────────────────────────────────────────────────────────────
    private final GuideService          service   = new GuideService();
    private final ObservableList<Guide> guideData = FXCollections.observableArrayList();
    private       FilteredList<Guide>   filtered;
    private       Guide                 selected  = null;
    private       String                imagePath = null; // always just the filename

    // ── Navigation ─────────────────────────────────────────────────────────
    @FXML private void goToDashboard()   { loadView("/tn/esprit/views/DashboardTour.fxml", tableView); }
    @FXML private void goToTours()       { loadView("/tn/esprit/views/Tour.fxml",          tableView); }
    @FXML private void goToCategories()  { loadView("/tn/esprit/views/Category.fxml",      tableView); }
    @FXML private void handleRefresh()   { loadGuides(); tableView.getSelectionModel().clearSelection(); clearForm(); }

    // ── Init ───────────────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        setupTableColumns();
        loadCountryCodesAsync();
        loadGuides();
        setupSearch();

        tableView.getSelectionModel().selectedItemProperty().addListener(
                (obs, o, n) -> { if (n != null) populateForm(n); });

        tfFullName.textProperty().addListener((o, ov, nv) -> clearError(errFullName, tfFullName));
        tfEmail.textProperty().addListener   ((o, ov, nv) -> clearError(errEmail,    tfEmail));
        tfPhone.textProperty().addListener   ((o, ov, nv) -> clearError(errPhone,    tfPhone));
    }

    private void setupTableColumns() {
        // ── FIX: inline cell factory that resolves Symfony path ────────────
        colPhoto.setCellValueFactory(new PropertyValueFactory<>("imagePath"));
        colPhoto.setCellFactory(col -> new TableCell<Guide, String>() {
            private final ImageView iv = new ImageView();
            { iv.setFitWidth(58); iv.setFitHeight(52); iv.setPreserveRatio(true); }
            @Override protected void updateItem(String path, boolean empty) {
                super.updateItem(path, empty);
                if (empty || path == null) { setGraphic(null); return; }
                Image img = resolveImage(path);
                if (img != null) { iv.setImage(img); setGraphic(iv); }
                else             { setGraphic(null); }
            }
        });

        colId.setCellValueFactory   (c -> new SimpleIntegerProperty(c.getValue().getId()).asObject());
        colName.setCellValueFactory (c -> new SimpleStringProperty(c.getValue().getFullName()));
        colEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        colPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        tableView.setItems(guideData);
    }

    // ── Helper: resolve image from Symfony uploads or absolute path ─────────
    private Image resolveImage(String path) {
        if (path == null || path.trim().isEmpty()) return null;

        // 1. Try Symfony uploads folder (filename only stored in DB)
        File f = new File(SYMFONY_UPLOADS_PATH + path);
        if (f.exists()) return new Image(f.toURI().toString(), true);

        // 2. Fallback: treat as absolute path (legacy)
        f = new File(path);
        if (f.exists()) return new Image(f.toURI().toString(), true);

        System.err.println("Guide image not found: " + path);
        return null;
    }

    // ── Search ─────────────────────────────────────────────────────────────
    private void setupSearch() {
        filtered = new FilteredList<>(guideData, p -> true);
        tableView.setItems(filtered);

        if (tfSearch == null) return;

        tfSearch.textProperty().addListener((obs, oldVal, query) -> {
            filtered.setPredicate(guide -> {
                if (query == null || query.trim().isEmpty()) return true;
                String q = query.trim().toLowerCase();
                return guide.getFullName().toLowerCase().contains(q)
                        || guide.getEmail().toLowerCase().contains(q)
                        || (guide.getPhone() != null && guide.getPhone().toLowerCase().contains(q));
            });
        });
    }

    // ── Country Codes ──────────────────────────────────────────────────────
    private void loadCountryCodesAsync() {
        cbCountryCode.setItems(FXCollections.observableArrayList("⏳ Loading countries..."));
        cbCountryCode.setValue("⏳ Loading countries...");
        cbCountryCode.setDisable(true);

        Task<ObservableList<String>> task = new Task<ObservableList<String>>() {
            @Override protected ObservableList<String> call() {
                return CountryCodeService.load();
            }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            cbCountryCode.setItems(task.getValue());
            cbCountryCode.setValue("🇹🇳 +216  Tunisia");
            cbCountryCode.setDisable(false);
        }));
        task.setOnFailed(e -> Platform.runLater(() -> {
            cbCountryCode.setItems(CountryCodeService.load());
            cbCountryCode.setValue("🇹🇳 +216  Tunisia");
            cbCountryCode.setDisable(false);
        }));
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    private String getSelectedCode() {
        String val = cbCountryCode.getValue();
        if (val == null || val.startsWith("⏳")) return "+216";
        int plus = val.indexOf('+');
        if (plus < 0) return "+216";
        StringBuilder code = new StringBuilder("+");
        for (int i = plus + 1; i < val.length(); i++) {
            char c = val.charAt(i);
            if (Character.isDigit(c)) code.append(c); else break;
        }
        return code.toString();
    }

    private String getFullPhone() {
        String number = tfPhone.getText().trim();
        return number.trim().isEmpty() ? "" : getSelectedCode() + " " + number;
    }

    // ── Image ──────────────────────────────────────────────────────────────
    @FXML
    private void handleChooseImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Guide Photo");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        File file = chooser.showOpenDialog(tfFullName.getScene().getWindow());
        if (file != null) {
            try {
                // Copy into Symfony uploads/guides/ so both JavaFX and Symfony can read it
                File dest = new File(SYMFONY_UPLOADS_PATH + file.getName());
                java.nio.file.Files.copy(
                        file.toPath(), dest.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                // Store only the filename — resolveImage() will prepend the Symfony path
                imagePath = file.getName();
                lblImagePath.setText(file.getName());
                imgPreview.setImage(new Image(dest.toURI().toString()));
            } catch (Exception e) {
                showAlert(Alert.AlertType.ERROR, "Image Error",
                        "Could not copy image: " + e.getMessage());
            }
        }
    }

    // ── CRUD ───────────────────────────────────────────────────────────────
    @FXML
    private void handleAdd() {
        clearAllErrors();
        if (!validateForm()) return;
        Guide g = buildFromForm();
        try {
            service.add(g);
            guideData.add(g);
            clearForm();
            showInfo("Guide added successfully! ✅");
            String emailTo   = g.getEmail();
            String guideName = g.getFullName();
            new Thread(() ->
                    tn.esprit.utils.EmailService.sendGuideCredentials(emailTo, guideName, "default123"),
                    "email-sender"
            ).start();
        } catch (IllegalArgumentException e) {
            showFieldError(errEmail, tfEmail, "⚠ A guide with this email already exists.");
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        if (selected == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a guide first."); return; }
        clearAllErrors();
        if (!validateForm()) return;
        Guide g = buildFromForm();
        g.setId(selected.getId());
        try {
            service.update(g);
            loadGuides();
            clearForm();
            showInfo("Guide updated successfully! ✅");
        } catch (IllegalArgumentException e) {
            showFieldError(errEmail, tfEmail, "⚠ Another guide already uses this email.");
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        if (selected == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a guide first."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Guide");
        confirm.setHeaderText("Delete \"" + selected.getFullName() + "\"?");
        confirm.setContentText("This action cannot be undone.");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                try {
                    service.delete(selected.getId());
                    guideData.remove(selected);
                    clearForm();
                    showInfo("Guide deleted.");
                } catch (SQLException e) {
                    String msg = e.getMessage();
                    if (msg != null && msg.toLowerCase().contains("foreign key")) {
                        showAlert(Alert.AlertType.WARNING, "Cannot Delete Guide",
                                "⚠️ \"" + selected.getFullName() + "\" is assigned to one or more tours.\n\n" +
                                        "Reassign or delete those tours first.");
                    } else {
                        showAlert(Alert.AlertType.ERROR, "Database Error", msg);
                    }
                }
            }
        });
    }

    @FXML private void handleClear() { clearForm(); }

    // ── Validation ─────────────────────────────────────────────────────────
    private boolean validateForm() {
        boolean valid = true;
        String name = tfFullName.getText().trim();
        if (name.isEmpty()) { showFieldError(errFullName, tfFullName, "⚠ Full name is required."); valid = false; }
        else if (name.length() < 2) { showFieldError(errFullName, tfFullName, "⚠ Name must be at least 2 characters."); valid = false; }

        String email = tfEmail.getText().trim();
        if (email.isEmpty()) { showFieldError(errEmail, tfEmail, "⚠ Email is required."); valid = false; }
        else if (!email.contains("@") || !email.contains(".")) { showFieldError(errEmail, tfEmail, "⚠ Enter a valid email."); valid = false; }

        String number = tfPhone.getText().trim();
        if (number.isEmpty()) { showFieldError(errPhone, tfPhone, "⚠ Phone number is required."); valid = false; }
        else if (number.length() < 6) { showFieldError(errPhone, tfPhone, "⚠ Phone number is too short."); valid = false; }
        else if (!number.matches("[0-9\\s\\-]+")) { showFieldError(errPhone, tfPhone, "⚠ Only digits, spaces or dashes."); valid = false; }
        return valid;
    }

    // ── Data ───────────────────────────────────────────────────────────────
    private void loadGuides() {
        try { guideData.setAll(service.findAll()); }
        catch (SQLException e) { showAlert(Alert.AlertType.ERROR, "Load Error", "Could not load guides: " + e.getMessage()); }
    }

    private Guide buildFromForm() {
        Guide g = new Guide();
        g.setFullName (tfFullName.getText().trim());
        g.setEmail    (tfEmail.getText().trim().toLowerCase());
        g.setPhone    (getFullPhone());
        g.setImagePath(imagePath);  // filename only
        return g;
    }

    private void populateForm(Guide g) {
        selected  = g;
        imagePath = g.getImagePath(); // filename only from DB

        tfFullName.setText(g.getFullName());
        tfEmail.setText   (g.getEmail());

        String phone = g.getPhone() != null ? g.getPhone() : "";
        if (phone.startsWith("+")) {
            int idx = phone.indexOf(' ');
            if (idx > 0) {
                String code = phone.substring(0, idx).trim();
                tfPhone.setText(phone.substring(idx).trim());
                cbCountryCode.getItems().stream()
                        .filter(item -> item.contains(code + " ") || item.contains(code + "  "))
                        .findFirst().ifPresent(cbCountryCode::setValue);
            } else {
                tfPhone.setText(phone);
            }
        } else {
            tfPhone.setText(phone);
        }

        clearAllErrors();

        // Resolve and display image
        if (imagePath != null && !imagePath.trim().isEmpty()) {
            Image img = resolveImage(imagePath);
            if (img != null) {
                lblImagePath.setText(new File(imagePath).getName());
                imgPreview.setImage(img);
            } else {
                lblImagePath.setText("Not found: " + imagePath);
                imgPreview.setImage(null);
            }
        } else {
            lblImagePath.setText("No image");
            imgPreview.setImage(null);
        }
    }

    private void clearForm() {
        selected = null; imagePath = null;
        tfFullName.clear(); tfEmail.clear(); tfPhone.clear();
        if (!cbCountryCode.isDisable()) cbCountryCode.setValue("🇹🇳 +216  Tunisia");
        lblImagePath.setText("No image selected");
        imgPreview.setImage(null);
        clearAllErrors();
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
                        javafx.scene.layout.Region region = (javafx.scene.layout.Region) content;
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
                    if (content instanceof javafx.scene.layout.Region) {
                        javafx.scene.layout.Region region = (javafx.scene.layout.Region) content;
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

    // ── Error helpers ──────────────────────────────────────────────────────
    private void showFieldError(Label lbl, TextField field, String msg) {
        lbl.setText(msg);
        field.setStyle("-fx-border-color:#e74c3c;-fx-border-width:1.5;" +
                "-fx-background-radius:7;-fx-border-radius:7;-fx-padding:8;");
    }
    private void clearError(Label lbl, TextField field) {
        lbl.setText("");
        field.setStyle("-fx-background-radius:7;-fx-border-radius:7;-fx-border-color:#ddd;-fx-padding:8;");
    }
    private void clearAllErrors() {
        String base = "-fx-background-radius:7;-fx-border-radius:7;-fx-border-color:#ddd;-fx-padding:8;";
        errFullName.setText(""); tfFullName.setStyle(base);
        errEmail.setText("");    tfEmail.setStyle(base);
        errPhone.setText("");    tfPhone.setStyle(base);
    }
    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert a = new Alert(type, msg, ButtonType.OK);
        a.setTitle(title); a.setHeaderText(title); a.showAndWait();
    }
    private void showInfo(String msg) { showAlert(Alert.AlertType.INFORMATION, "Success", msg); }
}