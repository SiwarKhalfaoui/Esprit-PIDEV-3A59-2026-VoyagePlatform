package tn.esprit.controllers;

import javafx.fxml.FXML;
import tn.esprit.utils.SceneNavigator;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import tn.esprit.services.UserService;
import tn.esprit.utils.EmailService;

import java.io.IOException;
import java.sql.SQLException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.regex.Pattern;

public class ForgotPasswordController {

    @FXML
    private TextField emailField;
    @FXML
    private TextField codeField;
    @FXML
    private PasswordField newPasswordField;
    @FXML
    private Label codeLabel;
    @FXML
    private Label newPasswordLabel;
    @FXML
    private Label messageLabel;
    @FXML
    private Button sendEmailButton;
    @FXML
    private Button resetPasswordButton;
    @FXML
    private Hyperlink backToLoginLink;

    private final UserService userService = new UserService();
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String CODE_CHARS = "0123456789";
    private static final Duration CODE_LIFETIME = Duration.ofMinutes(15);

    private String currentEmail;
    private String expectedCode;
    private LocalDateTime codeExpiry;

    @FXML
    private void initialize() {
        setResetFieldsVisible(false);
    }

    @FXML
    private void handleSendResetEmail() {
        messageLabel.setText("");
        String email = emailField.getText() == null ? "" : emailField.getText().trim();

        if (email.isBlank()) {
            messageLabel.setText("Veuillez saisir votre adresse email.");
            return;
        }

        if (!EMAIL_PATTERN.matcher(email).matches()) {
            messageLabel.setText("Format d'email invalide.");
            return;
        }

        try {
            if (!userService.existsByEmail(email)) {
                messageLabel.setText("Aucun compte n'est associé à cette adresse.");
                return;
            }

            this.currentEmail = email;
            this.expectedCode = generateCode(6);
            this.codeExpiry = LocalDateTime.now().plus(CODE_LIFETIME);
            EmailService.sendResetPasswordEmail(email, expectedCode);
            messageLabel.setText("Code envoyé ! Vérifiez votre boîte de réception et saisissez-le ci-dessous.");
            setResetFieldsVisible(true);
        } catch (SQLException e) {
            messageLabel.setText("Erreur de base de données : " + e.getMessage());
        }
    }

    @FXML
    private void handleResetPassword() {
        messageLabel.setText("");
        String email = emailField.getText() == null ? "" : emailField.getText().trim();
        String code = codeField.getText() == null ? "" : codeField.getText().trim();
        String newPassword = newPasswordField.getText() == null ? "" : newPasswordField.getText().trim();

        if (currentEmail == null || expectedCode == null) {
            messageLabel.setText("Veuillez d'abord demander un code de réinitialisation.");
            return;
        }

        if (!currentEmail.equals(email)) {
            messageLabel.setText("L'email doit être le même que celui utilisé pour demander le code.");
            return;
        }

        if (code.isBlank()) {
            messageLabel.setText("Veuillez saisir le code envoyé par email.");
            return;
        }

        if (LocalDateTime.now().isAfter(codeExpiry)) {
            messageLabel.setText("Le code a expiré. Demandez un nouveau code.");
            return;
        }

        if (!expectedCode.equals(code)) {
            messageLabel.setText("Code incorrect. Vérifiez le code reçu par email.");
            return;
        }

        if (newPassword.isBlank()) {
            messageLabel.setText("Veuillez saisir un nouveau mot de passe.");
            return;
        }

        if (newPassword.length() < 6) {
            messageLabel.setText("Le mot de passe doit contenir au moins 6 caractères.");
            return;
        }

        try {
            userService.updatePasswordByEmail(email, newPassword);
            LoginController.pendingLoginNotification = "Votre mot de passe a été changé. Connectez-vous avec votre nouveau mot de passe.";
            Stage stage = (Stage) emailField.getScene().getWindow();
            SceneNavigator.switchScene(stage, "/tn/esprit/Login.fxml", "Connexion", 1100, 700);
            return;
        } catch (SQLException e) {
            messageLabel.setText("Erreur de base de données : " + e.getMessage());
        } catch (IOException e) {
            messageLabel.setText("Impossible de revenir à la connexion : " + e.getMessage());
        }
    }

    @FXML
    private void openLogin() {
        try {
            Stage stage = (Stage) emailField.getScene().getWindow();
            SceneNavigator.switchScene(stage, "/tn/esprit/Login.fxml", "Connexion", 1100, 700);
        } catch (IOException e) {
            messageLabel.setText("Impossible de revenir à la connexion : " + e.getMessage());
        }
    }

    private String generateCode(int length) {
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
        }
        return builder.toString();
    }

    private void setResetFieldsVisible(boolean visible) {
        codeLabel.setVisible(visible);
        codeLabel.setManaged(visible);
        codeField.setVisible(visible);
        codeField.setManaged(visible);
        newPasswordLabel.setVisible(visible);
        newPasswordLabel.setManaged(visible);
        newPasswordField.setVisible(visible);
        newPasswordField.setManaged(visible);
        resetPasswordButton.setVisible(visible);
        resetPasswordButton.setManaged(visible);
    }
}
