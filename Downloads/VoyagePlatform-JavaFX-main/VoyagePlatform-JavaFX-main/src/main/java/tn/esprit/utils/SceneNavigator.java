package tn.esprit.utils;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.scene.control.Alert;

import java.io.IOException;

public final class SceneNavigator {

    private SceneNavigator() {}

    /** 3-param version (uses default 1200x700) */
    public static void switchScene(Stage stage, String fxmlPath, String title)
            throws IOException {
        switchScene(stage, fxmlPath, title, 1200, 700);
    }

    /** 5-param version used by the controllers */
    public static void switchScene(Stage stage, String fxmlPath, String title,
                                   double width, double height)
            throws IOException {

        if (stage == null) {
            System.err.println("❌ [SceneNavigator] Stage is null.");
            return;
        }

        FXMLLoader loader = new FXMLLoader(SceneNavigator.class.getResource(fxmlPath));
        Parent root = loader.load();          // throws IOException on failure

        if (root == null) {
            System.err.println("❌ [SceneNavigator] NULL root for: " + fxmlPath);
            showErrorAlert("Erreur de chargement",
                    "Le fichier FXML est vide ou corrompu:\n" + fxmlPath);
            return;
        }

        Scene scene = new Scene(root, width, height);
        stage.setTitle(title);
        stage.setScene(scene);
        stage.show();
    }

    private static void showErrorAlert(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Erreur");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
}