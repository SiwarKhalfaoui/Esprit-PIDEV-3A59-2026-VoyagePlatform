package tn.esprit.controllers;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.chart.PieChart;
import javafx.scene.layout.VBox;
import tn.esprit.entities.Voyage;
import tn.esprit.services.VoyageService;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class VoyageController {

    @FXML private TableView<Voyage> voyageTable;
    @FXML private TableColumn<Voyage, Integer> colId;
    @FXML private TableColumn<Voyage, String> colDestination;
    @FXML private TableColumn<Voyage, Double> colPrice;
    @FXML private TableColumn<Voyage, String> colDevise;
    @FXML private TableColumn<Voyage, String> colStartDate;
    @FXML private TableColumn<Voyage, String> colEndDate;
    @FXML private TableColumn<Voyage, String> colDescription;
    @FXML private TableColumn<Voyage, String> colActions;

    @FXML private Label countLabel;
    @FXML private Label statusLabel;
    @FXML private TextField searchField;
    @FXML private TextField minPriceField;
    @FXML private TextField maxPriceField;
    @FXML private Button btnMeteo;
    @FXML private Button btnConvert;
    @FXML private Label apiResultLabel;

    private VoyageService voyageService;
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML
    public void initialize() {
        voyageService = new VoyageService();

        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colDestination.setCellValueFactory(new PropertyValueFactory<>("destination"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        colDevise.setCellValueFactory(new PropertyValueFactory<>("deviseCible"));
        colDescription.setCellValueFactory(new PropertyValueFactory<>("description"));

        colStartDate.setCellValueFactory(cellData -> {
            Voyage v = cellData.getValue();
            return new SimpleStringProperty(v.getStartDate() != null ? v.getStartDate().format(formatter) : "");
        });

        colEndDate.setCellValueFactory(cellData -> {
            Voyage v = cellData.getValue();
            return new SimpleStringProperty(v.getEndDate() != null ? v.getEndDate().format(formatter) : "");
        });

        // Setup Actions Column (Edit/Delete)
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnEdit = new Button("✏");
            private final Button btnDelete = new Button("🗑");
            private final HBox box = new HBox(6, btnEdit, btnDelete);

            {
                btnEdit.setStyle("-fx-background-color: #fef3c7; -fx-text-fill: #92400e; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 14px;");
                btnDelete.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #991b1b; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 14px;");

                // Calls the internal logic methods passing the specific object
                btnEdit.setOnAction(e -> editItem(getTableView().getItems().get(getIndex())));
                btnDelete.setOnAction(e -> deleteItem(getTableView().getItems().get(getIndex())));
            }

            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        voyageTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            boolean hasSelection = newSelection != null;
            btnMeteo.setDisable(!hasSelection);
            btnConvert.setDisable(!hasSelection);
            apiResultLabel.setText(""); // clear previous result
        });

        loadVoyages();
    }

    @FXML
    private void handleRechercherMulticritere() {
        String destPattern = searchField.getText();
        Double minPrice = null;
        Double maxPrice = null;

        try {
            if (minPriceField.getText() != null && !minPriceField.getText().trim().isEmpty()) {
                minPrice = Double.parseDouble(minPriceField.getText());
            }
            if (maxPriceField.getText() != null && !maxPriceField.getText().trim().isEmpty()) {
                maxPrice = Double.parseDouble(maxPriceField.getText());
            }
        } catch (NumberFormatException e) {
            showError("Erreur de Format", "Saisissez des nombres valides pour les prix.");
            return;
        }

        try {
            List<Voyage> result = voyageService.searchMulticriteres(destPattern, minPrice, maxPrice);
            voyageTable.setItems(FXCollections.observableArrayList(result));
            countLabel.setText(result.size() + " résultats (Recherche Multicritères)");
        } catch (SQLException e) {
            showError("Erreur", "Recherche échouée.\n" + e.getMessage());
        }
    }

    @FXML
    private void handleReset() {
        searchField.clear();
        minPriceField.clear();
        maxPriceField.clear();
        loadVoyages();
    }

    @FXML
    private void handleShowWeather() {
        Voyage selected = voyageTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        apiResultLabel.setText("Chargement météo...");
        new Thread(() -> {
            String weather = tn.esprit.services.ApiService.getWeatherForDestination(selected.getDestination());
            javafx.application.Platform.runLater(() -> {
                apiResultLabel.setStyle("-fx-text-fill: #06b6d4; -fx-font-weight: bold;");
                apiResultLabel.setText("Météo actuelle à " + selected.getDestination() + " : " + weather);
            });
        }).start();
    }

    @FXML
    private void handleConvertPrice() {
        Voyage selected = voyageTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        String target = selected.getDeviseCible();
        if (target == null || target.trim().isEmpty() || target.startsWith("TND")) {
            apiResultLabel.setStyle("-fx-text-fill: #4b5563;");
            apiResultLabel.setText("La devise est déjà en TND.");
            return;
        }

        apiResultLabel.setText("Conversion TND -> " + target.substring(0, 3) + " ...");
        new Thread(() -> {
            double converted = tn.esprit.services.ApiService.convertTNDToCurrency(selected.getPrice(), target);
            javafx.application.Platform.runLater(() -> {
                if (converted != -1) {
                    apiResultLabel.setStyle("-fx-text-fill: #10b981; -fx-font-weight: bold;");
                    apiResultLabel.setText(String.format("Prix API en direct : %.2f %s", converted, target.substring(0, 3)));
                } else {
                    apiResultLabel.setStyle("-fx-text-fill: red;");
                    apiResultLabel.setText("Erreur API de conversion.");
                }
            });
        }).start();
    }

    @FXML
    private void handleExport() {
        try {
            List<Voyage> voyages = voyageService.findAll();
            File dir = new File("exports_voyage");
            if (!dir.exists()) dir.mkdir();

            File file = new File(dir, "Catalogue_Voyages.txt");
            try (FileWriter writer = new FileWriter(file)) {
                writer.write("=========================================\n");
                writer.write("       CATALOGUE OFFICIEL DES VOYAGES    \n");
                writer.write("=========================================\n\n");

                for (Voyage v : voyages) {
                    writer.write("Destination : " + v.getDestination() + "\n");
                    writer.write("Prix        : " + v.getPrice() + " " + v.getDeviseCible() + "\n");
                    if (v.getStartDate() != null)
                        writer.write("Départ      : " + v.getStartDate().format(formatter) + "\n");
                    writer.write("Description : " + v.getDescription() + "\n");
                    writer.write("-----------------------------------------\n");
                }
            }

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Exportation Réussie");
            alert.setHeaderText("Fichier généré avec succès !");
            alert.setContentText("Le catalogue de vos voyages a été exporté dans : \n" + file.getAbsolutePath());
            alert.showAndWait();

        } catch (Exception e) {
            showError("Erreur d'exportation", e.getMessage());
        }
    }

    @FXML
    private void handleShowStats() {
        try {
            List<Voyage> voyages = voyageService.findAll();

            int countTnd = 0, countEur = 0, countUsd = 0;
            for (Voyage v : voyages) {
                String dev = v.getDeviseCible();
                if (dev != null) {
                    if (dev.contains("EUR")) countEur++;
                    else if (dev.contains("USD")) countUsd++;
                    else countTnd++;
                } else {
                    countTnd++;
                }
            }

            PieChart pieChart = new PieChart();
            pieChart.getData().add(new PieChart.Data("Dinar Tunisien (" + countTnd + ")", countTnd));
            pieChart.getData().add(new PieChart.Data("Euro (" + countEur + ")", countEur));
            pieChart.getData().add(new PieChart.Data("Dollar USD (" + countUsd + ")", countUsd));
            pieChart.setTitle("Répartition des Voyages par Devise Cible");

            VBox vbox = new VBox(pieChart);
            Scene scene = new Scene(vbox, 500, 400);
            Stage stage = new Stage();
            stage.setTitle("Statistiques Avancées");
            stage.setScene(scene);
            stage.show();

        } catch (Exception e) {
            showError("Erreur", "Impossible de générer les statistiques.");
        }
    }

    public void loadVoyages() {
        try {
            List<Voyage> voyages = voyageService.findAll();
            voyageTable.setItems(FXCollections.observableArrayList(voyages));
            countLabel.setText(voyageService.getStatsSummary());
        } catch (SQLException e) {
            showError("Erreur", "Impossible de charger les voyages.\n" + e.getMessage());
        }
    }

    @FXML
    private void handleActualiser() {
        handleReset();
    }

    // ── CRUD LOGIC ─────────────────────────────────────────────────────────────

    // Called by the bottom toolbar buttons
    @FXML
    private void handleEdit() {
        Voyage selected = voyageTable.getSelectionModel().getSelectedItem();
        editItem(selected);
    }

    // Called by the table row inline button
    private void editItem(Voyage v) {
        if (v != null) {
            openForm(v);
        }
    }

    // Called by the bottom toolbar buttons
    @FXML
    private void handleDelete() {
        Voyage selected = voyageTable.getSelectionModel().getSelectedItem();
        deleteItem(selected);
    }

    // Called by the table row inline button
    private void deleteItem(Voyage v) {
        if (v == null) return;

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmation de suppression");
        alert.setHeaderText("Supprimer le voyage " + v.getDestination() + " ?");
        alert.setContentText("Êtes-vous sûr de vouloir supprimer définitivement ce voyage ?");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    voyageService.delete(v.getId());
                    loadVoyages();
                } catch (SQLException e) {
                    showError("Erreur de suppression", "Impossible de supprimer le voyage.\n" + e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleShowAddForm() {
        openForm(null);
    }

    private void openForm(Voyage voyage) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/VoyageForm.fxml"));
            Parent root = loader.load();

            VoyageFormController controller = loader.getController();
            controller.setParentController(this);
            controller.setVoyage(voyage);

            Stage stage = new Stage();
            stage.setTitle(voyage == null ? "Nouveau Voyage" : "Modifier Voyage");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
            showError("Erreur", "Impossible d'ouvrir le formulaire.");
        }
    }

    private void showError(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}