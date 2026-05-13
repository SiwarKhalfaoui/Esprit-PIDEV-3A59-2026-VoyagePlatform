package tn.esprit.controllers;

import javafx.fxml.FXML;
import tn.esprit.utils.SceneNavigator;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import tn.esprit.entities.User;
import tn.esprit.services.UserService;
import tn.esprit.utils.NotificationService;
import tn.esprit.utils.SpeechRecognitionService;
import tn.esprit.utils.SpeechService;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.ResourceBundle;
import java.util.regex.Pattern;

public class RegisterController implements Initializable {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");

    @FXML
    private Button speakButton;
    @FXML
    private TextField emailField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private TextField nomField;
    @FXML
    private TextField prenomField;
    @FXML
    private TextField telField;
    @FXML
    private Label errorLabel;

    private final UserService userService = new UserService();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // No initialization needed
    }

    @FXML
    private void handleRegister() {
        errorLabel.setText("");
        String email = valueOf(emailField);
        String password = valueOf(passwordField);
        String nom = valueOf(nomField);
        String prenom = valueOf(prenomField);
        String tel = valueOf(telField);
        String role = "user";

        if (email.isBlank() || password.isBlank() || nom.isBlank() || prenom.isBlank()) {
            errorLabel.setText("Email, mot de passe, nom et prenom sont obligatoires.");
            return;
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            errorLabel.setText("Format email invalide.");
            return;
        }
        if (password.length() < 6) {
            errorLabel.setText("Le mot de passe doit contenir au moins 6 caracteres.");
            return;
        }

        try {
            if (userService.existsByEmail(email)) {
                errorLabel.setText("Cet email existe deja.");
                return;
            }

            User user = new User();
            user.setEmail(email);
            user.setPassword(password);
            user.setNom(nom);
            user.setPrenom(prenom);
            user.setTel(tel.isBlank() ? null : tel);
            user.setSingleRole(role);
            userService.create(user);
            NotificationService.addUserRegistrationNotification(nom, prenom);

            Stage stage = (Stage) emailField.getScene().getWindow();
            SceneNavigator.switchScene(stage, "/tn/esprit/Login.fxml", "Connexion", 1100, 700);
        } catch (SQLException e) {
            showError("Erreur SQL pendant l'inscription: " + e.getMessage());
        } catch (IOException e) {
            showError("Impossible de revenir a la page login: " + e.getMessage());
        } catch (RuntimeException e) {
            showError("Connexion base de donnees indisponible: " + e.getMessage());
        }
    }

    @FXML
    private void handleSpeakForm() {
        String instructions = "Bienvenue sur la page d'inscription. " +
                "Veuillez entrer votre email, mot de passe, nom, prénom et numéro de téléphone. " +
                "Ensuite, cliquez sur s'inscrire pour créer votre compte.";
        SpeechService.speak(instructions);
    }

    @FXML
    private void handleVoiceEmail() {
        recognizeAndFillField(emailField, "email", true, false);
    }

    @FXML
    private void handleVoicePassword() {
        recognizeAndFillPassword(passwordField, "mot de passe");
    }

    @FXML
    private void handleVoiceNom() {
        recognizeAndFillField(nomField, "nom", false, false);
    }

    @FXML
    private void handleVoicePrenom() {
        recognizeAndFillField(prenomField, "prénom", false, false);
    }

    @FXML
    private void handleVoiceTel() {
        recognizeAndFillField(telField, "numéro de téléphone", false, true);
    }

    private void recognizeAndFillField(TextField field, String fieldName, boolean normalizeEmail, boolean normalizePhone) {
        SpeechService.speak("Veuillez dicter votre " + fieldName + " maintenant.");
        String spokenText = SpeechRecognitionService.recognize();
        if (spokenText.isBlank()) {
            showError("Aucun texte reconnu pour le champ " + fieldName + ". Veuillez réessayer.");
            return;
        }

        if (normalizeEmail) {
            spokenText = normalizeSpokenEmail(spokenText);
        }
        if (normalizePhone) {
            spokenText = normalizeSpokenPhone(spokenText);
        }

        if (!confirmRecognizedText(fieldName, spokenText)) {
            SpeechService.speak("D'accord. Cliquez sur le micro à nouveau quand vous voulez réessayer.");
            return;
        }

        field.setText(spokenText.trim());
    }

    private void recognizeAndFillPassword(PasswordField field, String fieldName) {
        SpeechService.speak("Veuillez dicter votre " + fieldName + " maintenant.");
        String spokenText = SpeechRecognitionService.recognize();
        if (spokenText.isBlank()) {
            showError("Aucun texte reconnu pour le champ " + fieldName + ". Veuillez réessayer.");
            return;
        }

        if (!confirmRecognizedText(fieldName, spokenText)) {
            SpeechService.speak("D'accord. Cliquez sur le micro à nouveau quand vous voulez réessayer.");
            return;
        }

        field.setText(spokenText.trim());
    }

    private boolean confirmRecognizedText(String fieldName, String recognizedText) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmation vocale");
        confirm.setHeaderText("Texte reconnu pour " + fieldName);
        confirm.setContentText("J'ai entendu : \"" + recognizedText + "\". Voulez-vous utiliser ce texte ?");

        return confirm.showAndWait().filter(response -> response == javafx.scene.control.ButtonType.OK).isPresent();
    }

    private String normalizeSpokenEmail(String spokenText) {
        String normalized = spokenText.toLowerCase().trim();
        normalized = normalized.replaceAll("\\s+", " ");
        normalized = normalized.replaceAll("(?i)\\b(arobase|at)\\b", "@");
        normalized = normalized.replaceAll("(?i)\\b(point|dot)\\b", ".");
        normalized = normalized.replaceAll("(?i)\\b(underscore|underscore)\\b", "_");
        normalized = normalized.replaceAll("(?i)\\b(tiret|dash)\\b", "-");
        normalized = normalized.replaceAll("(?i)\\b(plus)\\b", "+");
        normalized = normalized.replaceAll("\\s*@\\s*", "@");
        normalized = normalized.replaceAll("\\s*\\.\\s*", ".");
        normalized = normalized.replaceAll("\\s*_\\s*", "_");
        normalized = normalized.replaceAll("\\s*-\\s*", "-");
        return normalized;
    }

    private String normalizeSpokenPhone(String spokenText) {
        String normalized = spokenText.toLowerCase().trim();
        normalized = normalized.replaceAll("(?i)\\b(plus|\\+)\\b", "+");
        normalized = normalized.replaceAll("(?i)\\b(zéro|zero)\\b", "0");
        normalized = normalized.replaceAll("(?i)\\b(un|une)\\b", "1");
        normalized = normalized.replaceAll("(?i)\\b(deux)\\b", "2");
        normalized = normalized.replaceAll("(?i)\\b(trois)\\b", "3");
        normalized = normalized.replaceAll("(?i)\\b(quatre)\\b", "4");
        normalized = normalized.replaceAll("(?i)\\b(cinq)\\b", "5");
        normalized = normalized.replaceAll("(?i)\\b(six)\\b", "6");
        normalized = normalized.replaceAll("(?i)\\b(sept)\\b", "7");
        normalized = normalized.replaceAll("(?i)\\b(huit)\\b", "8");
        normalized = normalized.replaceAll("(?i)\\b(neuf)\\b", "9");
        normalized = normalized.replaceAll("[^0-9+]+", "");
        return normalized;
    }

    @FXML
    private void openLogin() {
        try {
            Stage stage = (Stage) emailField.getScene().getWindow();
            SceneNavigator.switchScene(stage, "/tn/esprit/Login.fxml", "Connexion", 1100, 700);
        } catch (IOException e) {
            showError("Impossible d'ouvrir la page login: " + e.getMessage());
        }
    }

    private String valueOf(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    private String valueOf(PasswordField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Erreur");
        alert.setHeaderText("Operation impossible");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
