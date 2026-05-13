package tn.esprit.controllers;

import javafx.fxml.FXML;
import tn.esprit.utils.SceneNavigator;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.stage.Modality;
import javafx.stage.Stage;
import tn.esprit.entities.User;
import tn.esprit.services.UserService;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.ResourceBundle;

public class UserHomeController implements Initializable {

    @FXML
    private Button logoutButton;
    @FXML
    private Label avatarUsername;
    @FXML
    private Label avatarRole;
    @FXML
    private Label avatarEmail;
    @FXML
    private Label avatarJoined;
    @FXML
    private Label welcomeMessage;
    @FXML
    private Label infoEmail;
    @FXML
    private Label infoRole;
    @FXML
    private Hyperlink editProfileLink;

    private UserService userService;
    private User currentUser;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        try {
            userService = new UserService();
            // TODO: Récupérer l'utilisateur connecté depuis la session
            // Pour l'instant, on simule avec le premier utilisateur
            loadCurrentUser();
        } catch (RuntimeException e) {
            showError("Connexion DB impossible.\nVérifiez src/main/resources/config.properties (db.username/db.password) et que MySQL est démarré.\n\nDétail: " + e.getMessage());
        }
    }

    private void loadCurrentUser() {
        try {
            // TODO: Implémenter la récupération de l'utilisateur connecté
            // Pour l'instant, on charge le premier utilisateur comme exemple
            var users = userService.findAll();
            if (!users.isEmpty()) {
                currentUser = users.get(0); // Simulation - à remplacer par l'utilisateur connecté
                fillProfileData();
            }
        } catch (SQLException e) {
            showError("Impossible de charger les données utilisateur: " + e.getMessage());
        }
    }

    private void fillProfileData() {
        if (currentUser != null) {
            avatarUsername.setText(currentUser.getPrenom() + " " + currentUser.getNom());
            avatarRole.setText(currentUser.isAdmin() ? "ADMIN" : "USER");
            avatarEmail.setText(currentUser.getEmail());
            avatarJoined.setText("Membre depuis: Aujourd'hui"); // TODO: Ajouter date d'inscription

            infoEmail.setText("Email: " + currentUser.getEmail());
            infoRole.setText("Rôle: " + (currentUser.isAdmin() ? "ADMIN" : "USER"));
            welcomeMessage.setText("Bienvenue dans votre espace personnel. Vous pouvez consulter vos informations ou vous déconnecter.");
        }
    }

    @FXML
    private void handleEditProfile() {
        if (currentUser == null) {
            showError("Utilisateur non trouvé.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(UserHomeController.class.getResource("/tn/esprit/UserForm.fxml"));
            Parent root = loader.load();
            UserFormController controller = loader.getController();
            controller.setService(userService);
            controller.setUser(currentUser);
            controller.setOnSaved(() -> loadCurrentUser());

            Stage dialog = new Stage();
            dialog.initOwner(editProfileLink.getScene().getWindow());
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle("Modifier mon profil");
            dialog.setScene(new Scene(root, 560, 520));
            dialog.showAndWait();
        } catch (IOException e) {
            showError("Impossible d'ouvrir le formulaire de profil : " + e.getMessage());
        }
    }

    @FXML
    private void handleLogout() {
        try {
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            SceneNavigator.switchScene(stage, "/tn/esprit/Login.fxml", "Connexion", 1100, 700);
        } catch (IOException e) {
            showError("Déconnexion impossible: " + e.getMessage());
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Erreur");
        alert.setHeaderText("Impossible de charger la page utilisateur");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
