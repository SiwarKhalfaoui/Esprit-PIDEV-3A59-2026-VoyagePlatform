package tn.esprit.controllers;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import tn.esprit.entities.AdminNotification;
import tn.esprit.entities.User;
import tn.esprit.services.UserService;
import tn.esprit.utils.NotificationService;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class UserController implements Initializable {

    @FXML private TableView<User> userTable;
    @FXML private TableColumn<User,String> colId;
    @FXML private TableColumn<User,String> colEmail;
    @FXML private TableColumn<User,String> colNom;
    @FXML private TableColumn<User,String> colPrenom;
    @FXML private TableColumn<User,String> colTel;
    @FXML private TableColumn<User,String> colRoles;
    @FXML private TableColumn<User,String> colActions;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> roleFilterCombo;
    @FXML private Label countLabel;
    @FXML private Label statusLabel;
    @FXML private Label totalUsersLabel;
    @FXML private Label adminCountLabel;
    @FXML private Label userCountLabel;
    @FXML private VBox notificationBox;
    @FXML private VBox notificationContainer;
    @FXML private PieChart rolePieChart;
    @FXML private Label adminPercentLabel;
    @FXML private Label userPercentLabel;

    private UserService service;
    private final ObservableList<User> data = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupColumns();
        setupRoleFilter();
        try {
            service = new UserService();
            loadData(null);
            loadNotifications();
        } catch (RuntimeException e) {
            showError("Connexion DB impossible : " + e.getMessage());
            setUiDisabled(true);
        }
    }

    private void setupColumns() {
        colId.setCellValueFactory(c ->
                new SimpleStringProperty(String.valueOf(c.getValue().getId())));
        colEmail.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getEmail()));
        colNom.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getNom()));
        colPrenom.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getPrenom()));
        colTel.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getTel() == null ? "" : c.getValue().getTel()));
        colRoles.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getRolesLabel()));

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnView   = new Button("👁");
            private final Button btnEdit   = new Button("✏");
            private final Button btnDelete = new Button("🗑");
            private final HBox box = new HBox(6, btnView, btnEdit, btnDelete);

            {
                btnView.setStyle("-fx-background-color: #dbeafe; -fx-text-fill: #1e40af; " +
                        "-fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 14px;");
                btnEdit.setStyle("-fx-background-color: #fef3c7; -fx-text-fill: #92400e; " +
                        "-fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 14px;");
                btnDelete.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #991b1b; " +
                        "-fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 14px;");

                btnView.setOnAction(e -> handleView(getTableView().getItems().get(getIndex())));
                btnEdit.setOnAction(e -> handleEdit(getTableView().getItems().get(getIndex())));
                btnDelete.setOnAction(e -> handleDelete(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        userTable.setItems(data);
    }

    private void setupRoleFilter() {
        roleFilterCombo.setItems(FXCollections.observableArrayList("Tous", "ROLE_ADMIN", "ROLE_USER"));
        roleFilterCombo.getSelectionModel().selectFirst();
    }

    private void setUiDisabled(boolean disabled) {
        userTable.setDisable(disabled);
        searchField.setDisable(disabled);
        roleFilterCombo.setDisable(disabled);
    }

    private void loadData(String query) {
        if (service == null) {
            return;
        }
        try {
            List<User> results = query == null || query.isBlank()
                    ? service.findAll()
                    : service.search(query);
            List<User> filtered = applyRoleFilter(results);
            data.setAll(filtered);
            countLabel.setText(filtered.size() + " utilisateur(s) trouvé(s)");
            updateStats(results);
            statusLabel.setText("Données chargées avec succès.");
        } catch (SQLException e) {
            showError("Erreur de chargement : " + e.getMessage());
        }
    }

    private List<User> applyRoleFilter(List<User> source) {
        String selectedRole = roleFilterCombo.getSelectionModel().getSelectedItem();
        if (selectedRole == null || "Tous".equals(selectedRole)) {
            return source;
        }
        return source.stream()
                .filter(user -> user.getRoles() != null && user.getRoles().contains(selectedRole))
                .collect(Collectors.toList());
    }

    private void updateStats(List<User> users) {
        long admins = users.stream().filter(u -> u.getRoles() != null && u.getRoles().contains("ROLE_ADMIN")).count();
        long regularUsers = users.stream().filter(u -> u.getRoles() != null && u.getRoles().contains("ROLE_USER")).count();
        long total = users.size();
        totalUsersLabel.setText(String.valueOf(users.size()));
        adminCountLabel.setText(String.valueOf(admins));
        userCountLabel.setText(String.valueOf(regularUsers));

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList(
                new PieChart.Data("Admins", admins),
                new PieChart.Data("Users", regularUsers)
        );
        rolePieChart.setData(pieData);
        rolePieChart.setLegendVisible(true);
        rolePieChart.setLabelsVisible(true);

        if (total == 0) {
            adminPercentLabel.setText("Admins : 0%");
            userPercentLabel.setText("Users : 0%");
            return;
        }

        double adminPct = (admins * 100.0) / total;
        double userPct = (regularUsers * 100.0) / total;
        adminPercentLabel.setText(String.format("Admins : %.1f%%", adminPct));
        userPercentLabel.setText(String.format("Users : %.1f%%", userPct));
    }

    @FXML
    private void handleNew() {
        openForm(null);
    }

    @FXML
    private void handleRefresh() {
        searchField.clear();
        loadData(null);
        loadNotifications();
        statusLabel.setText("Liste actualisée.");
    }

    @FXML
    private void handleClearNotifications() {
        NotificationService.clearNotifications();
        loadNotifications();
        statusLabel.setText("Notifications marquées comme lues.");
    }

    private void loadNotifications() {
        notificationContainer.getChildren().clear();
        var notifications = NotificationService.getNotifications();
        if (notifications.isEmpty()) {
            notificationBox.setVisible(false);
            notificationBox.setManaged(false);
            return;
        }

        notificationBox.setVisible(true);
        notificationBox.setManaged(true);
        for (AdminNotification notification : notifications) {
            VBox card = new VBox(4);
            card.setStyle("-fx-background-color: #eef2ff; -fx-padding: 12; -fx-border-radius: 10; -fx-background-radius: 10; -fx-border-color: #c7d2fe;");

            Label title = new Label(notification.getTitle());
            title.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1d4ed8;");

            Label details = new Label(notification.getDescription());
            details.setStyle("-fx-text-fill: #475569; -fx-font-size: 12px;");

            card.getChildren().addAll(title, details);
            notificationContainer.getChildren().add(card);
        }
    }

    @FXML
    private void handleSearch() {
        String query = searchField.getText();
        loadData(query);
    }

    @FXML
    private void handleRoleFilter() {
        loadData(searchField.getText());
    }

    @FXML
    private void handleReset() {
        searchField.clear();
        roleFilterCombo.getSelectionModel().select("Tous");
        loadData(null);
    }

    @FXML
    private void handleExportCsv() {
        if (data.isEmpty()) {
            showError("Aucune donnée à exporter.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Exporter les utilisateurs");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        chooser.setInitialFileName("users_export.csv");
        File target = chooser.showSaveDialog(userTable.getScene().getWindow());
        if (target == null) {
            return;
        }
        try (FileWriter writer = new FileWriter(target)) {
            writer.write("id,email,nom,prenom,tel,roles\n");
            for (User user : data) {
                writer.write(user.getId() + "," +
                        safeCsv(user.getEmail()) + "," +
                        safeCsv(user.getNom()) + "," +
                        safeCsv(user.getPrenom()) + "," +
                        safeCsv(user.getTel()) + "," +
                        safeCsv(user.getRolesLabel()) + "\n");
            }
            showSuccess("Export terminé : " + target.getAbsolutePath());
            statusLabel.setText("Export CSV effectué.");
        } catch (IOException e) {
            showError("Impossible d'exporter : " + e.getMessage());
        }
    }

    private String safeCsv(String value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private void handleView(User user) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Détails de l'utilisateur");
        alert.setHeaderText(user.getNom() + " " + user.getPrenom());
        alert.setContentText(
                "Email : " + user.getEmail() + "\n" +
                "Nom   : " + user.getNom() + "\n" +
                "Prénom: " + user.getPrenom() + "\n" +
                "Téléphone: " + (user.getTel() == null ? "—" : user.getTel()) + "\n" +
                "Rôles : " + user.getRolesLabel()
        );
        alert.showAndWait();
    }

    private void handleEdit(User user) {
        openForm(user);
    }

    private void handleDelete(User user) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmer la suppression");
        confirm.setHeaderText("Supprimer cet utilisateur ?");
        confirm.setContentText("Email : " + user.getEmail() + "\n" +
                "Nom : " + user.getNom() + " " + user.getPrenom() + "\n\n" +
                "Cette action est irréversible.");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                service.delete(user.getId());
                data.remove(user);
                countLabel.setText(data.size() + " utilisateur(s) trouvé(s)");
                statusLabel.setText("Utilisateur supprimé avec succès.");
                showSuccess("Utilisateur " + user.getEmail() + " supprimé.");
            } catch (SQLException e) {
                showError("Erreur lors de la suppression : " + e.getMessage());
            }
        }
    }

    private void openForm(User user) {
        if (service == null) {
            showError("Connexion DB indisponible.");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/UserForm.fxml"));
            Parent root = loader.load();
            UserFormController formCtrl = loader.getController();
            formCtrl.setUser(user);
            formCtrl.setService(service);
            formCtrl.setOnSaved(() -> loadData(searchField.getText()));

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(user == null ? "Nouvel utilisateur" : "Modifier l'utilisateur");
            stage.setScene(new Scene(root, 560, 520));
            stage.setResizable(true);
            stage.showAndWait();
        } catch (IOException e) {
            showError("Impossible d'ouvrir le formulaire : " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void showError(String msg) {
        statusLabel.setText("❌ " + msg);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Erreur");
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    private void showSuccess(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Succès");
        alert.setHeaderText(null);
        alert.setContentText("✅ " + msg);
        alert.showAndWait();
    }
}
