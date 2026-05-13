package tn.esprit.controllers;

import javafx.fxml.FXML;
import tn.esprit.utils.SceneNavigator;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import tn.esprit.entities.User;
import tn.esprit.services.UserService;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

public class LoginController {

    public static String pendingLoginNotification;

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label notificationLabel;
    @FXML private Label errorLabel;

    private final UserService userService = new UserService();

    @FXML
    private void initialize() {
        if (pendingLoginNotification != null && !pendingLoginNotification.isBlank()) {
            notificationLabel.setText(pendingLoginNotification);
            notificationLabel.setVisible(true);
            notificationLabel.setManaged(true);
            pendingLoginNotification = null;
        }
    }

    @FXML
    private void handleLogin() {
        errorLabel.setText("");
        String email    = emailField.getText()    == null ? "" : emailField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText().trim();

        if (email.isBlank() || password.isBlank()) {
            errorLabel.setText("Veuillez renseigner l'email et le mot de passe.");
            return;
        }

        try {
            Optional<User> authenticated = userService.authenticate(email, password);
            if (authenticated.isEmpty()) {
                errorLabel.setText("Email ou mot de passe incorrect.");
                return;
            }

            User user  = authenticated.get();
            Stage stage = (Stage) emailField.getScene().getWindow();

            if (user.isAdmin()) {
                SceneNavigator.switchScene(stage, "/tn/esprit/MainDashboard.fxml",
                        "Dashboard Administrateur", 1200, 800);
            } else {
                SceneNavigator.switchScene(stage, "/tn/esprit/ClientDashboard.fxml",
                        "Espace Client", 1200, 800);
            }

        } catch (SQLException e) {
            showError("Erreur SQL pendant la connexion: " + e.getMessage());
        } catch (IOException e) {
            // Print full stack trace to terminal so we can see the REAL cause
            e.printStackTrace();
            Throwable cause = e.getCause();
            String realMessage = cause != null ? cause.getMessage() : e.getMessage();
            // Walk down the cause chain to get the deepest message
            while (cause != null && cause.getCause() != null) {
                cause = cause.getCause();
                realMessage = cause.getMessage();
            }
            showError("Erreur FXML: " + realMessage);
        } catch (RuntimeException e) {
            e.printStackTrace();
            showError("Erreur: " + e.getMessage());
        }
    }

    @FXML
    private void openRegister() {
        try {
            Stage stage = (Stage) emailField.getScene().getWindow();
            SceneNavigator.switchScene(stage, "/tn/esprit/Register.fxml",
                    "Inscription", 1100, 700);
        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir la page d'inscription: " + e.getMessage());
        }
    }

    @FXML
    private void openForgotPassword() {
        try {
            Stage stage = (Stage) emailField.getScene().getWindow();
            SceneNavigator.switchScene(stage, "/tn/esprit/ForgotPassword.fxml",
                    "Mot de passe oublié", 1100, 700);
        } catch (IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir la page de récupération: " + e.getMessage());
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Erreur");
        alert.setHeaderText("Operation impossible");
        alert.setContentText(message);
        alert.showAndWait();
    }
}