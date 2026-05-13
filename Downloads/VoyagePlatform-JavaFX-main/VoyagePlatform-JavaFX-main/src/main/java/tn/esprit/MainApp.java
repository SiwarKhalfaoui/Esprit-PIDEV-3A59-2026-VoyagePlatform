package tn.esprit;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import tn.esprit.utils.SchemaInitializer; // <-- LINE 1 ADDED HERE

public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        System.out.println(">>> start() called");
        System.out.flush();

        // <-- LINE 2 ADDED HERE: Build the database tables BEFORE loading the UI
        SchemaInitializer.init();

        try {
            System.out.println(">>> loading Login.fxml...");
            System.out.flush();
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/tn/esprit/Login.fxml"));
            Parent root = loader.load();
            System.out.println(">>> Login.fxml loaded successfully");
            System.out.flush();
            Scene scene = new Scene(root, 1100, 700);
            stage.setTitle("VoyagePlatform – Connexion");
            stage.setScene(scene);
            stage.setMinWidth(900);
            stage.setMinHeight(600);
            stage.show();
            System.out.println(">>> stage shown");
            System.out.flush();
        } catch (Exception e) {
            System.out.println(">>> EXCEPTION: " + e);
            e.printStackTrace();
            java.nio.file.Files.writeString(
                    java.nio.file.Path.of("crash_log.txt"),
                    e.toString() + "\n" +
                            java.util.Arrays.toString(e.getStackTrace())
            );
            throw e;
        }
    }

    public static void main(String[] args) {
        System.out.println(">>> main() called");
        System.out.flush();
        launch(args);
    }
}