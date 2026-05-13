package tn.esprit.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import tn.esprit.entities.Transport;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class ClientDashboardController implements Initializable {

    @FXML private BorderPane clientRootPane;
    @FXML private Label      activeViewLabel;

    @FXML private VBox navHome;
    @FXML private VBox navTransport;
    @FXML private VBox navVoyages;
    @FXML private VBox navTours;
    @FXML private VBox navExploreDestinations;
    @FXML private VBox navExploreRooms; // ADDED
    @FXML private VBox navRecommendations;
    @FXML private VBox navReservations;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        loadHome();
    }

    @FXML
    public void loadHome() {
        loadModule("/tn/esprit/views/Clientlanding.fxml", "Accueil", navHome);
    }

    @FXML
    private void loadTransports() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/TransportClientList.fxml"));
            Parent view = loader.load();
            TransportClientController ctrl = loader.getController();
            ctrl.setOnTransportSelected(this::loadTransportDetail);
            clientRootPane.setCenter(view);
            activeViewLabel.setText("Transports disponibles");
            setActiveNav(navTransport);
        } catch (IOException e) {
            e.printStackTrace();
            showPlaceholder("Transports");
        }
    }

    @FXML
    private void loadVoyages() {
        loadModule("/tn/esprit/VoyageList.fxml", "Voyages", navVoyages);
    }

    @FXML
    private void loadTours() {
        loadModule("/tn/esprit/views/Clienttourlist.fxml", "Tours Guidés", navTours);
    }

    // Ahmed's Client Modules
    @FXML
    private void loadExploreDestinations() {
        loadModule("/tn/esprit/fxml/AccommodationsList.fxml", "Explore Destinations & Hotels", navExploreDestinations);
    }

    // ADDED: Link to the exact same UI for Rooms
    @FXML
    private void loadExploreRooms() {
        loadModule("/tn/esprit/fxml/RoomsList.fxml", "Our Rooms", navExploreRooms);
    }

    @FXML
    public void loadRecommendations() {
        loadModule("/tn/esprit/recommendation_list.fxml", "Recommandations", navRecommendations);
    }

    @FXML
    private void loadMyReservations() {
        loadModule("/tn/esprit/ReservationList.fxml", "Mes Réservations", navReservations);
    }

    public void loadTransportDetail(Transport transport) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/TransportClientDetail.fxml"));
            Parent view = loader.load();
            TransportDetailController ctrl = loader.getController();
            ctrl.setTransport(transport);
            ctrl.setOnBack(this::loadTransports);
            clientRootPane.setCenter(view);
            activeViewLabel.setText(transport.getCompanyName()
                    + "  |  " + transport.getDepartureCity()
                    + " → " + transport.getArrivalCity());
            setActiveNav(navTransport);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleSignOut() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/Login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) clientRootPane.getScene().getWindow();
            stage.setTitle("VoyagePlatform — Connexion");
            stage.setScene(new Scene(root));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadModule(String fxmlPath, String label, VBox navItem) {
        try {
            URL url = getClass().getResource(fxmlPath);
            if (url == null) {
                showPlaceholder(label);
                setActiveNav(navItem);
                return;
            }
            Parent view = FXMLLoader.load(url);
            clientRootPane.setCenter(view);
            activeViewLabel.setText(label);
            setActiveNav(navItem);
        } catch (Exception e) {
            e.printStackTrace();
            showPlaceholder(label);
            setActiveNav(navItem);
        }
    }

    private void showPlaceholder(String moduleName) {
        VBox placeholder = new VBox(16);
        placeholder.setStyle("-fx-alignment: CENTER; -fx-padding: 80;");
        Label icon    = new Label("🚧");
        icon.setStyle("-fx-font-size: 48px;");
        Label message = new Label("Module " + moduleName + " — En cours d'intégration");
        message.setStyle("-fx-font-size: 18px; -fx-text-fill: #6b7280; -fx-font-weight: bold;");
        Label subtitle = new Label("Ce module sera disponible prochainement.");
        subtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #9ca3af;");
        placeholder.getChildren().addAll(icon, message, subtitle);
        clientRootPane.setCenter(placeholder);
    }

    private void setActiveNav(VBox selected) {
        String inactive = "-fx-padding: 12 20 12 20; -fx-cursor: hand; " +
                "-fx-background-color: transparent;";
        String active   = "-fx-padding: 12 20 12 20; -fx-cursor: hand; " +
                "-fx-background-color: #0f766e; -fx-background-radius: 8;";

        // Notice navExploreDestinations and navExploreRooms are included here!
        VBox[] all = { navHome, navTransport, navVoyages, navTours, navExploreDestinations, navExploreRooms,
                navRecommendations, navReservations };

        for (VBox nav : all) {
            if (nav != null) nav.setStyle(inactive);
        }
        if (selected != null) selected.setStyle(active);
    }
}