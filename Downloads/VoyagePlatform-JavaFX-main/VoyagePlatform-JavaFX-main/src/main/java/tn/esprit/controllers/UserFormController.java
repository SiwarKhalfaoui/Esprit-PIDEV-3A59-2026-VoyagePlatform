package tn.esprit.controllers;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import tn.esprit.entities.User;
import tn.esprit.services.UserService;

import java.net.URL;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.regex.Pattern;

public class UserFormController implements Initializable {

    @FXML private Label headerLabel;
    @FXML private HBox errorBox;
    @FXML private Label errorLabel;

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField nomField;
    @FXML private TextField prenomField;
    @FXML private TextField telField;
    @FXML private ComboBox<String> roleCombo;

    @FXML private Button btnSave;
    @FXML private Button btnCancel;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+0-9\\s-]{8,20}$");

    private User user;
    private Runnable onSaved;
    private UserService service;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        hideError();
        roleCombo.getItems().setAll("user", "admin");
        roleCombo.getSelectionModel().select("user");
    }

    public void setService(UserService service) {
        this.service = service;
    }

    public void setUser(User user) {
        this.user = user;
        if (user == null) {
            headerLabel.setText("Nouvel utilisateur");
            btnSave.setText("💾  Enregistrer");
            roleCombo.getSelectionModel().select("user");
            return;
        }
        headerLabel.setText("Modifier l'utilisateur #" + user.getId());
        btnSave.setText("💾  Mettre à jour");
        emailField.setText(user.getEmail());
        nomField.setText(user.getNom());
        prenomField.setText(user.getPrenom());
        telField.setText(user.getTel());
        roleCombo.getSelectionModel().select(user.getPrimaryRole());
    }

    public void setOnSaved(Runnable onSaved) {
        this.onSaved = onSaved;
    }

    @FXML
    private void handleSave() {
        hideError();
        Map<String, String> errors = validateFields();
        if (!errors.isEmpty()) {
            showError(String.join("\n", errors.values()));
            return;
        }

        if (user == null) {
            user = new User();
        }
        user.setEmail(emailField.getText().trim());
        user.setNom(nomField.getText().trim());
        user.setPrenom(prenomField.getText().trim());
        String telValue = telField.getText().trim();
        user.setTel(telValue.isBlank() ? null : telValue);
        user.setSingleRole(roleCombo.getSelectionModel().getSelectedItem());

        String password = passwordField.getText().trim();
        if (user.getId() == 0) {
            user.setPassword(password);
        } else if (!password.isBlank()) {
            user.setPassword(password);
        }

        try {
            if (service == null) {
                showError("Connexion DB indisponible. Impossible de sauvegarder.");
                return;
            }
            if (service.isEmailTaken(user)) {
                showError("Cet email est déjà utilisé. Choisissez un autre email.");
                return;
            }
            if (user.getId() == 0) {
                service.create(user);
            } else {
                service.update(user);
            }
            if (onSaved != null) {
                onSaved.run();
            }
            closeWindow();
        } catch (SQLException e) {
            showError("Erreur de sauvegarde : " + e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private void closeWindow() {
        Stage stage = (Stage) btnCancel.getScene().getWindow();
        stage.close();
    }

    private Map<String, String> validateFields() {
        Map<String, String> errors = new HashMap<>();
        String email = emailField.getText().trim();
        String nom = nomField.getText().trim();
        String prenom = prenomField.getText().trim();
        String password = passwordField.getText().trim();

        if (email.isBlank()) {
            errors.put("email", "L'email est requis.");
        } else if (!EMAIL_PATTERN.matcher(email).matches()) {
            errors.put("email", "L'email n'est pas valide.");
        }
        if (nom.isBlank() || nom.length() < 2) {
            errors.put("nom", "Le nom doit contenir au moins 2 caractères.");
        }
        if (prenom.isBlank() || prenom.length() < 2) {
            errors.put("prenom", "Le prénom doit contenir au moins 2 caractères.");
        }
        if (roleCombo.getSelectionModel().getSelectedItem() == null) {
            errors.put("roles", "Le role est requis.");
        }
        String tel = telField.getText().trim();
        if (!tel.isBlank() && !PHONE_PATTERN.matcher(tel).matches()) {
            errors.put("tel", "Le téléphone doit contenir entre 8 et 20 caractères (+, chiffres, espace ou -).");
        }
        if (user == null && password.isBlank()) {
            errors.put("password", "Le mot de passe est requis pour un nouvel utilisateur.");
        } else if (!password.isBlank() && password.length() < 6) {
            errors.put("password", "Le mot de passe doit contenir au moins 6 caractères.");
        }
        return errors;
    }

    private void showError(String msg) {
        errorLabel.setText(msg);
        errorBox.setVisible(true);
        errorBox.setManaged(true);
    }

    private void hideError() {
        errorBox.setVisible(false);
        errorBox.setManaged(false);
        errorLabel.setText("");
    }
}
