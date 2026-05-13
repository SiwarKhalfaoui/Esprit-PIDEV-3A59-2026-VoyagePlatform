package tn.esprit.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class MainDashboardController implements Initializable {

    @FXML private BorderPane rootPane;
    @FXML private StackPane  centerPane;
    @FXML private Label activeModuleLabel;

    @FXML private VBox navTransport;
    @FXML private VBox navVoyages;
    @FXML private VBox navTours;
    @FXML private VBox navDestinations;

    @FXML private VBox navAccommodations;
    @FXML private VBox navRooms;
    @FXML private VBox navVouchers;
    @FXML private VBox navStatistics;

    // @FXML private VBox navAichat; // DISABLED: REMOVED AI CHAT BUTTON

    @FXML private VBox navGuides;
    @FXML private VBox navUsers;
    @FXML private VBox navReservations;
    @FXML private VBox navRecommendations;
    @FXML private VBox navFeedbacks;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        loadTransport();
    }

    @FXML private void loadTransport()       { loadModule("/tn/esprit/TransportList.fxml",                "Transport",       navTransport);       }
    @FXML private void loadVoyages()         { loadModule("/tn/esprit/VoyageList.fxml",                   "Voyages",         navVoyages);         }
    @FXML private void loadTours()           { loadModule("/tn/esprit/views/Dashboardtour.fxml",           "Tours",           navTours);           }
    @FXML private void loadDestinations()    { loadModule("/tn/esprit/DestinationsList.fxml",              "Destinations",    navDestinations);    }
    @FXML private void loadAccommodations()  { loadModule("/tn/esprit/fxml/AccommodationsList.fxml",       "Accommodations",  navAccommodations);  }
    @FXML private void loadRooms()           { loadModule("/tn/esprit/fxml/RoomsList.fxml",                "Rooms",           navRooms);           }
    @FXML private void loadVouchers()        { loadModule("/tn/esprit/fxml/VouchersList.fxml",             "Vouchers",        navVouchers);        }
    @FXML private void loadStatistics()      { loadModule("/tn/esprit/fxml/StatisticsDashboard.fxml",      "Statistics",      navStatistics);      }

    // @FXML private void loadAichat() { loadModule("/tn/esprit/fxml/AiChat.fxml", "AI Chat", navAichat); } // DISABLED

    @FXML private void loadGuides()          { loadModule("/tn/esprit/views/Guide.fxml",                   "Guides",          navGuides);          }
    @FXML private void loadUsers()           { loadModule("/tn/esprit/UserList.fxml",                      "Users",           navUsers);           }
    @FXML private void loadReservations()    { loadModule("/tn/esprit/ReservationList.fxml",               "Reservations",    navReservations);    }
    @FXML private void loadRecommendations() { loadModule("/tn/esprit/admin_dashboards/recomAdmin.fxml",   "Recommendations", navRecommendations); }
    @FXML private void loadFeedbacks()       { loadModule("/tn/esprit/admin_dashboards/feedBackAdmin.fxml","Feedbacks",       navFeedbacks);       }

    @FXML
    private void switchToClient() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/ClientDashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setTitle("VoyagePlatform - Client Space");
            stage.setScene(new Scene(root, 1200, 700));
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML
    private void switchToGuidePortal() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/views/GuideLogin.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setTitle("VoyagePlatform - Guide Portal");
            stage.setScene(new Scene(root, 1200, 700));
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML
    private void handleSignOut() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/Login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setTitle("VoyagePlatform — Connexion");
            stage.setScene(new Scene(root));
        } catch (IOException e) { e.printStackTrace(); }
    }

    // ── THE FIX: Bind loaded view width, but ALLOW height to grow naturally ──
    private void loadModule(String fxmlPath, String moduleName, VBox navItem) {
        try {
            URL url = getClass().getResource(fxmlPath);
            if (url == null) throw new RuntimeException("FXML not found: " + fxmlPath);
            Parent view = FXMLLoader.load(url);

            if (view instanceof Region r) {
                r.setMaxWidth(Double.MAX_VALUE);
                r.setMaxHeight(Double.MAX_VALUE);

                // Bind WIDTH so it fills the screen horizontally
                r.prefWidthProperty().bind(centerPane.widthProperty());

                // FIX: REMOVED HEIGHT BINDING
                // Removing the binding allows the content to grow taller than the window,
                // which forces the ScrollPane in MainDashboard.fxml to activate.
                // r.prefHeightProperty().bind(centerPane.heightProperty());
            }

            centerPane.getChildren().setAll(view);
            activeModuleLabel.setText(moduleName);
            setActiveNav(navItem);

        } catch (Exception e) {
            e.printStackTrace();
            showPlaceholder(moduleName);
            setActiveNav(navItem);
        }
    }

    private void showPlaceholder(String moduleName) {
        VBox placeholder = new VBox(16);
        placeholder.setStyle("-fx-alignment: CENTER; -fx-padding: 80;");
        Label icon = new Label("🚧");
        icon.setStyle("-fx-font-size: 48px;");
        Label message = new Label("Module " + moduleName + " — En cours d'intégration");
        message.setStyle("-fx-font-size: 18px; -fx-text-fill: #6b7280; -fx-font-weight: bold;");
        Label subtitle = new Label("Ce module sera disponible prochainement.");
        subtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #9ca3af;");
        placeholder.getChildren().addAll(icon, message, subtitle);
        centerPane.getChildren().setAll(placeholder);
        activeModuleLabel.setText(moduleName);
    }

    private void setActiveNav(VBox selected) {
        String inactive = "-fx-padding: 12 20 12 20; -fx-cursor: hand; -fx-background-color: transparent;";
        String active   = "-fx-padding: 12 20 12 20; -fx-cursor: hand; -fx-background-color: #6366f1; -fx-background-radius: 8;";

        // FIXED: REMOVED navAichat from this list
        VBox[] all = { navTransport, navVoyages, navTours, navDestinations,
                navAccommodations, navRooms, navVouchers, navStatistics,
                navGuides, navUsers, navReservations,
                navRecommendations, navFeedbacks };

        for (VBox nav : all) { if (nav != null) nav.setStyle(inactive); }
        if (selected != null) selected.setStyle(active);
    }
}