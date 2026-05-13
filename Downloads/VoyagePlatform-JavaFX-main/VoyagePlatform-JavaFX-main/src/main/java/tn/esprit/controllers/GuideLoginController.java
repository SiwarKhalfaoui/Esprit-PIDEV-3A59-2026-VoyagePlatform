package tn.esprit.controllers;

import javafx.application.Platform;
import tn.esprit.utils.SceneNavigator;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import tn.esprit.entities.Guide;
import tn.esprit.services.GuideService;
import tn.esprit.utils.GuideSessionManager;

public class GuideLoginController {

    @FXML private TextField     tfEmail;
    @FXML private PasswordField pfPassword;
    @FXML private Label         lblError;
    @FXML private Button        btnLogin;
    @FXML private VBox          loadingOverlay;

    private final GuideService service = new GuideService();

    @FXML
    public void initialize() {
        tfEmail.textProperty().addListener   ((o, ov, nv) -> clearError());
        pfPassword.textProperty().addListener((o, ov, nv) -> clearError());
        pfPassword.setOnAction(e -> handleLogin());
        tfEmail.setOnAction   (e -> pfPassword.requestFocus());
    }

    @FXML
    private void handleLogin() {
        clearError();
        String email    = tfEmail.getText().trim();
        String password = pfPassword.getText();

        if (email.isEmpty())        { showError("Email is required.");         tfEmail.requestFocus();    return; }
        if (!email.contains("@"))   { showError("Enter a valid email.");        tfEmail.requestFocus();    return; }
        if (password.isEmpty())     { showError("Password is required.");       pfPassword.requestFocus(); return; }

        setLoading(true);

        Task<Guide> authTask = new Task<Guide>() {
            @Override protected Guide call() throws Exception {
                return service.authenticate(email, password);
            }
        };

        authTask.setOnSucceeded(e -> Platform.runLater(() -> {
            setLoading(false);
            Guide guide = authTask.getValue();
            if (guide != null) {
                GuideSessionManager.setCurrentGuide(guide);
                openGuideDashboard();
            } else {
                showError("❌ Invalid email or password.");
                pfPassword.clear();
                pfPassword.requestFocus();
            }
        }));

        authTask.setOnFailed(e -> Platform.runLater(() -> {
            setLoading(false);
            showError("Connection error. Please try again.");
        }));

        Thread t = new Thread(authTask);
        t.setDaemon(true);
        t.start();
    }

    /**
     * Loads GuideDashboard into the SAME Stage (already full-screen from MainDashboardController).
     */
    private void openGuideDashboard() {
        try {
            java.net.URL url = getClass().getResource("/tn/esprit/views/GuideDashboard.fxml");
            if (url == null) { System.err.println("❌ GuideDashboard.fxml not found"); return; }

            Parent dashboard = FXMLLoader.load(url);
            Stage  stage     = (Stage) btnLogin.getScene().getWindow();
            Scene  scene     = new Scene(dashboard, stage.getWidth(), stage.getHeight());
            stage.setScene(scene);
            stage.setMaximized(true);
        } catch (Exception e) {
            e.printStackTrace();
            showError("Could not load dashboard.");
        }
    }

    /**
     * INTEGRATION FIX: Navigate back to Login instead of closing the whole app
     */
    @FXML
    private void handleCancel() {
        try {
            Stage stage = (Stage) btnLogin.getScene().getWindow();
            SceneNavigator.switchScene(stage, "/tn/esprit/Login.fxml", "VoyagePlatform — Connexion", 1100, 700);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ── UI helpers ─────────────────────────────────────────────────────────

    private void showError(String msg) {
        lblError.setText(msg);
        lblError.setVisible(true);
        lblError.setManaged(true);
        String err = "-fx-border-color:#e74c3c;-fx-border-width:1.5;" +
                "-fx-background-radius:10;-fx-border-radius:10;-fx-padding:12;";
        tfEmail.setStyle(err);
        pfPassword.setStyle(err);
    }

    private void clearError() {
        lblError.setVisible(false);
        lblError.setManaged(false);
        String base = "-fx-background-radius:10;-fx-border-color:#E4E7EC;" +
                "-fx-border-width:1;-fx-padding:12;";
        tfEmail.setStyle(base);
        pfPassword.setStyle(base);
    }

    private void setLoading(boolean on) {
        btnLogin.setDisable(on);
        btnLogin.setText(on ? "Signing in..." : "Sign In");
        if (loadingOverlay != null) { loadingOverlay.setVisible(on); loadingOverlay.setManaged(on); }
    }
}