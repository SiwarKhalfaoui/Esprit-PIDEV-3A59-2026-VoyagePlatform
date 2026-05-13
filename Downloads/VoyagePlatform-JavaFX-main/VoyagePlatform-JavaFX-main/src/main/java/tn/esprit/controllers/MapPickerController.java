package tn.esprit.controllers;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;
import java.util.function.BiConsumer;

public class MapPickerController implements Initializable {

    @FXML private WebView mapWebView;
    @FXML private Label lblLat;
    @FXML private Label lblLon;
    @FXML private Button btnConfirm;
    @FXML private Button btnCancel;
    @FXML private Button btnClose;

    private WebEngine engine;
    private Double selectedLat = null;
    private Double selectedLon = null;
    private double initLat = 20.0;
    private double initLon = 0.0;
    private boolean hasInitCoords = false;
    private BiConsumer<Double, Double> onConfirm;
    private Timeline pollingTimeline;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        engine = mapWebView.getEngine();
        engine.setJavaScriptEnabled(true);
        engine.setOnAlert(event -> System.out.println("[JS] " + event.getData()));

        engine.getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
            if (newState == javafx.concurrent.Worker.State.SUCCEEDED) {
                System.out.println("Page loaded.");
                if (hasInitCoords) {
                    Platform.runLater(() -> centerMap(initLat, initLon));
                }
            }
        });

        loadMapHtml();
        startPolling(); // <-- POLLING starts immediately
    }

    private void loadMapHtml() {
        URL mapUrl = getClass().getResource("/html/map_picker.html");
        if (mapUrl == null) {
            mapUrl = getClass().getClassLoader().getResource("html/map_picker.html");
        }
        if (mapUrl != null) {
            engine.load(mapUrl.toExternalForm());
        } else {
            engine.loadContent("<html><body style='background:#1a1a2e;color:#4fc3f7;'>"
                    + "<h2>map_picker.html not found in src/main/resources/html/</h2></body></html>");
        }
    }

    /**
     * NUCLEAR OPTION: Poll JavaScript globals every 200ms.
     * No bridge needed. Completely bypasses JSObject issues.
     */
    private void startPolling() {
        pollingTimeline = new Timeline(
                new KeyFrame(Duration.millis(200), e -> {
                    try {
                        // Read lat/lon directly from JS global object
                        Object latObj = engine.executeScript(
                                "(function(){ try { return window.mapPicker.selectedLat; } catch(e) { return null; } })()");
                        Object lonObj = engine.executeScript(
                                "(function(){ try { return window.mapPicker.selectedLon; } catch(e) { return null; } })()");

                        if (latObj instanceof Number && lonObj instanceof Number) {
                            double newLat = ((Number) latObj).doubleValue();
                            double newLon = ((Number) lonObj).doubleValue();

                            // Only update if changed
                            if (selectedLat == null || selectedLat != newLat || selectedLon != newLon) {
                                selectedLat = newLat;
                                selectedLon = newLon;

                                Platform.runLater(() -> {
                                    lblLat.setText(String.format(java.util.Locale.US, "%.6f", newLat));
                                    lblLon.setText(String.format(java.util.Locale.US, "%.6f", newLon));
                                    btnConfirm.setDisable(false);
                                    btnConfirm.setStyle(
                                            "-fx-background-color: #1a5276; -fx-text-fill: #4fc3f7; " +
                                                    "-fx-border-color: rgba(79,195,247,0.6); -fx-border-radius: 8; " +
                                                    "-fx-background-radius: 8; -fx-font-weight: bold; -fx-cursor: hand; " +
                                                    "-fx-padding: 9 0;");
                                });
                            }
                        }
                    } catch (Exception ex) {
                        // Silently ignore — page might not be ready yet
                    }
                })
        );
        pollingTimeline.setCycleCount(Animation.INDEFINITE);
        pollingTimeline.play();
    }

    public void setInitialCoordinates(double lat, double lon) {
        this.initLat = lat;
        this.initLon = lon;
        this.hasInitCoords = true;
    }

    public void setOnConfirm(BiConsumer<Double, Double> callback) {
        this.onConfirm = callback;
    }

    @FXML
    private void handleConfirm() {
        if (selectedLat != null && selectedLon != null && onConfirm != null) {
            onConfirm.accept(selectedLat, selectedLon);
        }
        closeStage();
    }

    @FXML
    private void handleClose() {
        closeStage();
    }

    private void centerMap(double lat, double lon) {
        try {
            engine.executeScript(String.format(java.util.Locale.US,
                    "if(typeof setInitialCoords === 'function') setInitialCoords(%f, %f);", lat, lon));
        } catch (Exception e) {
            System.err.println("centerMap error: " + e.getMessage());
        }
    }

    private void closeStage() {
        if (pollingTimeline != null) {
            pollingTimeline.stop();
        }
        Stage stage = (Stage) mapWebView.getScene().getWindow();
        if (stage != null) stage.close();
    }
}