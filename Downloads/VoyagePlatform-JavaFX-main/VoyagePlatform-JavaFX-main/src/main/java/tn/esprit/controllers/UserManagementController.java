package tn.esprit.controllers;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import tn.esprit.entities.User;
import tn.esprit.services.UserService;

import java.sql.SQLException;
import java.util.List;

public class UserManagementController {

    @FXML
    private TableView<User> userTable;
    @FXML
    private TableColumn<User, Integer> idColumn;
    @FXML
    private TableColumn<User, String> emailColumn;
    @FXML
    private TableColumn<User, String> nomColumn;
    @FXML
    private TableColumn<User, String> prenomColumn;
    @FXML
    private TableColumn<User, String> telColumn;
    @FXML
    private TableColumn<User, String> rolesColumn;

    @FXML
    private TextField emailField;
    @FXML
    private TextField nomField;
    @FXML
    private TextField prenomField;
    @FXML
    private TextField telField;
    @FXML
    private TextField passwordField;
    @FXML
    private TextArea rolesField;

    private UserService userService;

    @FXML
    public void initialize() {
        idColumn.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getId()).asObject());
        emailColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getEmail()));
        nomColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getNom()));
        prenomColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getPrenom()));
        telColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getTel()));
        rolesColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getRoles()));

        userTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, selectedUser) -> {
            if (selectedUser != null) {
                fillForm(selectedUser);
            }
        });

        try {
            userService = new UserService();
            refreshTable();
        } catch (RuntimeException e) {
            showError("Connexion DB impossible.\nVerifie src/main/resources/config.properties (db.username/db.password) et que MySQL est demarre.\n\nDetail: " + e.getMessage());
            userTable.setDisable(true);
            emailField.setDisable(true);
            nomField.setDisable(true);
            prenomField.setDisable(true);
            telField.setDisable(true);
            passwordField.setDisable(true);
            rolesField.setDisable(true);
        }
    }

    @FXML
    private void onCreate() {
        if (userService == null) {
            showError("Service utilisateur indisponible: verifie la connexion DB.");
            return;
        }
        try {
            User user = buildUserFromForm();
            userService.create(user);
            clearForm();
            refreshTable();
            showInfo("Utilisateur cree avec succes.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (SQLException e) {
            showError("Erreur SQL lors de l'ajout: " + e.getMessage());
        }
    }

    @FXML
    private void onUpdate() {
        if (userService == null) {
            showError("Service utilisateur indisponible: verifie la connexion DB.");
            return;
        }
        User selectedUser = userTable.getSelectionModel().getSelectedItem();
        if (selectedUser == null) {
            showError("Selectionne un utilisateur a modifier.");
            return;
        }

        try {
            User updatedUser = buildUserFromFormForUpdate(selectedUser);
            userService.update(updatedUser);
            refreshTable();
            showInfo("Utilisateur modifie avec succes.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (SQLException e) {
            showError("Erreur SQL lors de la mise a jour: " + e.getMessage());
        }
    }

    @FXML
    private void onDelete() {
        if (userService == null) {
            showError("Service utilisateur indisponible: verifie la connexion DB.");
            return;
        }
        User selectedUser = userTable.getSelectionModel().getSelectedItem();
        if (selectedUser == null) {
            showError("Selectionne un utilisateur a supprimer.");
            return;
        }

        try {
            userService.delete(selectedUser.getId());
            clearForm();
            refreshTable();
            showInfo("Utilisateur supprime avec succes.");
        } catch (SQLException e) {
            showError("Erreur SQL lors de la suppression: " + e.getMessage());
        }
    }

    @FXML
    private void onClear() {
        clearForm();
        userTable.getSelectionModel().clearSelection();
    }

    private void refreshTable() {
        if (userService == null) {
            return;
        }
        try {
            List<User> users = userService.findAll();
            userTable.setItems(FXCollections.observableArrayList(users));
        } catch (SQLException e) {
            showError("Impossible de charger les utilisateurs: " + e.getMessage());
        }
    }

    private User buildUserFromForm() {
        String email = emailField.getText() != null ? emailField.getText().trim() : "";
        String nom = nomField.getText() != null ? nomField.getText().trim() : "";
        String prenom = prenomField.getText() != null ? prenomField.getText().trim() : "";
        String tel = telField.getText() != null ? telField.getText().trim() : null;
        String password = passwordField.getText() != null ? passwordField.getText().trim() : "";
        String roles = rolesField.getText() != null ? rolesField.getText().trim() : "";

        if (email.isEmpty() || nom.isEmpty() || prenom.isEmpty() || password.isEmpty()) {
            throw new IllegalArgumentException("Email, nom, prenom et mot de passe sont obligatoires.");
        }
        if (roles.isEmpty()) {
            roles = "[\"ROLE_USER\"]";
        }
        if (tel != null && tel.isBlank()) {
            tel = null;
        }

        User user = new User();
        user.setEmail(email);
        user.setNom(nom);
        user.setPrenom(prenom);
        user.setTel(tel);
        user.setPassword(password);
        user.setRoles(roles);
        return user;
    }

    private User buildUserFromFormForUpdate(User originalUser) {
        String email = emailField.getText() != null ? emailField.getText().trim() : "";
        String nom = nomField.getText() != null ? nomField.getText().trim() : "";
        String prenom = prenomField.getText() != null ? prenomField.getText().trim() : "";
        String tel = telField.getText() != null ? telField.getText().trim() : null;
        String password = passwordField.getText() != null ? passwordField.getText().trim() : "";
        String roles = rolesField.getText() != null ? rolesField.getText().trim() : "";

        if (email.isEmpty() || nom.isEmpty() || prenom.isEmpty()) {
            throw new IllegalArgumentException("Email, nom et prenom sont obligatoires.");
        }
        if (roles.isEmpty()) {
            roles = "[\"ROLE_USER\"]";
        }
        if (tel != null && tel.isBlank()) {
            tel = null;
        }

        User user = new User();
        user.setId(originalUser.getId());
        user.setEmail(email);
        user.setNom(nom);
        user.setPrenom(prenom);
        user.setTel(tel);
        user.setRoles(roles);

        // Si le mot de passe est fourni, on le met à jour, sinon on garde l'ancien
        if (!password.isEmpty()) {
            user.setPassword(password);
        } else {
            user.setPassword(originalUser.getPassword());
        }

        return user;
    }

    private void fillForm(User user) {
        emailField.setText(user.getEmail());
        nomField.setText(user.getNom());
        prenomField.setText(user.getPrenom());
        telField.setText(user.getTel());
        passwordField.setText(""); // Laisser vide pour ne pas afficher le hash
        rolesField.setText(user.getRoles());
    }

    private void clearForm() {
        emailField.clear();
        nomField.clear();
        prenomField.clear();
        telField.clear();
        passwordField.clear();
        rolesField.clear();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Erreur");
        alert.setHeaderText("Operation impossible");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Information");
        alert.setHeaderText("Operation terminee");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
