package tn.esprit.controllers;

import javafx.fxml.FXML;
import tn.esprit.utils.SceneNavigator;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import tn.esprit.entities.Guide;
import tn.esprit.utils.GuideSessionManager;
import tn.esprit.utils.UIUtils;

import java.io.File;

/**
 * Shell controller for the Guide Portal.
 * Manages the sidebar navigation and swaps content inside the StackPane.
 */
public class GuideDashboardController {

    private static GuideDashboardController instance;
    public static GuideDashboardController getInstance() { return instance; }


    // ── Sidebar identity ──────────────────────────────────────────────────
    @FXML private Label     lblGuideName;
    @FXML private Label     lblGuideEmail;
    @FXML private ImageView imgGuideAvatar;

    // ── Nav VBoxes (for active-state highlighting) ─────────────────────
    @FXML private VBox btnHome;
    @FXML private VBox btnBookings;
    @FXML private VBox btnChat;
    @FXML private VBox btnAvailability;
    @FXML private VBox btnStats;
    @FXML private VBox btnProfile;

    // ── Content pane ─────────────────────────────────────────────────────
    @FXML private StackPane contentPane;

    // Tracks which nav item is currently active
    private VBox activeBtn;

    // ── Init ──────────────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        instance = this;
        Guide guide = GuideSessionManager.getCurrentGuide();

        if (guide == null) { logout(); return; }

        lblGuideName .setText(guide.getFullName());
        lblGuideEmail.setText(guide.getEmail());

        if (guide.getImagePath() != null && !guide.getImagePath().trim().isEmpty()) {
            File f = new File(guide.getImagePath());
            if (f.exists()) UIUtils.setCircularImage(imgGuideAvatar, new Image(f.toURI().toString()));
        }

        // Load Dashboard home by default
        handleShowHome();
    }

    // ── Navigation handlers ───────────────────────────────────────────────

    @FXML public void handleShowHome()         { loadView("/tn/esprit/views/GuideDashboardHome.fxml",    btnHome);         }
    @FXML public void handleShowBookings()     { loadView("/tn/esprit/views/GuideBookings.fxml",         btnBookings);     }
    @FXML public void handleShowChat()         { loadView("/tn/esprit/views/GuideChat.fxml",             btnChat);         }
    @FXML public void handleShowAvailability() { loadView("/tn/esprit/views/GuideAvailability.fxml",     btnAvailability); }
    @FXML public void handleShowStats()        { loadView("/tn/esprit/views/GuideAIStats.fxml",          btnStats);        }
    @FXML public void handleShowProfile()      { loadView("/tn/esprit/views/GuideProfile.fxml",          btnProfile);      }

    // ── Logout ────────────────────────────────────────────────────────────
    @FXML
    private void handleLogout() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "You'll need to sign in again to access your dashboard.",
                ButtonType.OK, ButtonType.CANCEL);
        confirm.setTitle("Sign Out");
        confirm.setHeaderText("Sign out of Guide Portal?");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) logout();
        });
    }

    // ── Private helpers ───────────────────────────────────────────────────

    private void loadView(String fxmlPath, VBox navBtn) {
        try {
            java.net.URL url = getClass().getResource(fxmlPath);
            if (url == null) {
                System.err.println("❌ FXML not found: " + fxmlPath);
                showPlaceholder(fxmlPath);
                return;
            }
            Node content = FXMLLoader.load(url);
            if (content instanceof Region) {
                Region region = (Region) content;
                region.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                region.prefWidthProperty().bind(contentPane.widthProperty());
                region.prefHeightProperty().bind(contentPane.heightProperty());
            }
            contentPane.getChildren().setAll(content);
            setActiveNav(navBtn);
        } catch (Exception e) {
            System.err.println("❌ Failed to load " + fxmlPath);
            e.printStackTrace();
            showPlaceholder(fxmlPath);
        }
    }

    private void showPlaceholder(String fxmlPath) {
        String label = fxmlPath.contains("Stats")        ? "🤖 AI Stats & Insights"
                : fxmlPath.contains("Profile")      ? "👤 My Profile"
                : fxmlPath.contains("Availability") ? "🗓 My Availability"
                : fxmlPath.contains("Chat")         ? "💬 Messages & Chat"
                : "🚧 Coming soon";

        VBox box = new VBox(14);
        box.setAlignment(javafx.geometry.Pos.CENTER);
        box.getChildren().addAll(
                new Label("🚧") {{ setStyle("-fx-font-size:52;"); }},
                new Label(label) {{ setStyle("-fx-font-size:16;-fx-text-fill:#667085;-fx-font-weight:bold;"); }},
                new Label("This section is under construction") {{ setStyle("-fx-font-size:13;-fx-text-fill:#98A2B3;"); }}
        );
        contentPane.getChildren().setAll(box);
    }

    /** Highlights the active nav item and resets the previous one. */
    private void setActiveNav(VBox btn) {
        // Reset previous
        if (activeBtn != null) {
            activeBtn.setStyle("-fx-padding:12 16 12 16;-fx-cursor:hand;" +
                    "-fx-background-color:transparent;-fx-background-radius:10;");
            // Reset label color inside the HBox
            activeBtn.lookupAll(".label").forEach(n -> {
                if (n instanceof Label) {
                    Label l = (Label) n;
                    if (!l.getText().isEmpty() && l.getText().length() > 2) {
                        l.setStyle("-fx-text-fill:#8892b0;-fx-font-size:12;-fx-font-weight:bold;");
                    }
                }
            });
        }

        // Activate new
        if (btn != null) {
            btn.setStyle("-fx-padding:12 16 12 16;-fx-cursor:hand;" +
                    "-fx-background-color:#1a1a3e;-fx-background-radius:10;");
            btn.lookupAll(".label").forEach(n -> {
                if (n instanceof Label) {
                    Label l = (Label) n;
                    if (!l.getText().isEmpty() && l.getText().length() > 2) {
                        l.setStyle("-fx-text-fill:white;-fx-font-size:12;-fx-font-weight:bold;");
                    }
                }
            });
        }
        activeBtn = btn;
    }

    // INTEGRATION FIX: Navigate back to Login instead of closing the whole app
    private void logout() {
        GuideSessionManager.clear();
        try {
            Stage stage = (Stage) lblGuideName.getScene().getWindow();
            SceneNavigator.switchScene(stage, "/tn/esprit/Login.fxml", "VoyagePlatform — Connexion", 1100, 700);
        } catch (Exception ignored) {}
    }
}