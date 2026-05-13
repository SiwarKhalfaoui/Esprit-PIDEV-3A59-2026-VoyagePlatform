package tn.esprit.controllers;


import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class MainController implements Initializable {

    // ── Navbar ──────────────────────────────────────────────────────────────
    @FXML private Label lblHome;
    @FXML private Label lblRecommandations;
    @FXML private Label lblTour;
    @FXML private Label lblDestinations;
    @FXML private Label lblTransports;
    @FXML private Label lblContact;
    @FXML private Button btnLogin;

    // ── Search bar ───────────────────────────────────────────────────────────
    @FXML private TextField tfSearchLocation;
    @FXML private ComboBox<String> cbWhere;
    @FXML private Button btnSearch;

    // ── Highlight buttons ────────────────────────────────────────────────────
    @FXML private Button btnDestination;
    @FXML private Button btnAccommodation;
    @FXML private Button btnTransport;
    @FXML private Button btnTourHighlight;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Populate the Where combo box
        cbWhere.getItems().addAll("Tunis", "Zaghouan", "Sfax", "Sousse", "Monastir", "Nabeul", "Bizerte");
        cbWhere.setPromptText("Where");

        // Hover effects for nav links
        setupNavHover(lblHome);
        setupNavHover(lblRecommandations);
        setupNavHover(lblTour);
        setupNavHover(lblDestinations);
        setupNavHover(lblTransports);
        setupNavHover(lblContact);
    }

    // ── Nav hover ─────────────────────────────────────────────────────────────
    private void setupNavHover(Label label) {
        label.setOnMouseEntered(e -> label.getStyleClass().add("nav-link-hover"));
        label.setOnMouseExited(e -> label.getStyleClass().remove("nav-link-hover"));
    }

    // ── Nav actions ───────────────────────────────────────────────────────────
    @FXML
    private void handleHome() {
        System.out.println("Navigate → Home");
    }

    @FXML
    private void handleRecommandations() {
        System.out.println("Navigate → Recommandations");

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/recommendation_list.fxml"));
            Parent view = loader.load();
            
            Scene scene = lblRecommandations.getScene();
            if (scene != null) {
                // If we are inside ClientDashboard, the root is a BorderPane with fx:id="clientRootPane"
                if (scene.getRoot() instanceof BorderPane) {
                    BorderPane root = (BorderPane) scene.getRoot();
                    root.setCenter(view);
                } else {
                    // Fallback: Swap the whole scene root
                    scene.setRoot(view);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleTour() {
        System.out.println("Navigate → Tour");
    }

    @FXML
    private void handleDestinations() {
        System.out.println("Navigate → Destinations");
    }

    @FXML
    private void handleTransports() {
        System.out.println("Navigate → Transports");
    }

    @FXML
    private void handleContact() {
        System.out.println("Navigate → Contact");
    }

    @FXML
    private void handleLogin() {
        System.out.println("Open Login dialog");
        // TODO: show login dialog
    }

    // ── Search ────────────────────────────────────────────────────────────────
    @FXML
    private void handleSearch() {
        String location = tfSearchLocation.getText();
        String where    = cbWhere.getValue();
        System.out.println("Searching: location=" + location + ", where=" + where);
        // TODO: trigger search logic / navigate to results
    }

    // ── Highlight buttons ─────────────────────────────────────────────────────
    @FXML
    private void handleDestination() {
        System.out.println("Browse → Destinations");
    }

    @FXML
    private void handleAccommodation() {
        System.out.println("Browse → Accommodation");
    }

    @FXML
    private void handleTransportHighlight() {
        System.out.println("Browse → Transport");
    }

    @FXML
    private void handleTourHighlight() {
        System.out.println("Browse → Tour");
    }
}