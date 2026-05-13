package tn.esprit.controllers;

import tn.esprit.entities.VoucherCode;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import tn.esprit.services.VoucherCodeService;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class VouchersListController {

    @FXML
    private Label statusLabel;

    @FXML
    private TextField searchField;

    @FXML
    private FlowPane cardsContainer;

    @FXML
    private ScrollPane scrollPane;

    private VoucherCodeService voucherService;
    private List<VoucherCode> allVouchers;

    public void initialize() {
        voucherService = new VoucherCodeService();

        // Setup search listener
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filterVouchers(newValue);
        });

        // Load data
        loadVouchers();
    }

    private void loadVouchers() {
        try {
            allVouchers = voucherService.getAll();
            displayVouchers(allVouchers);
            updateStatusLabel(allVouchers.size());
        } catch (SQLException e) {
            showError("Error loading vouchers: " + e.getMessage());
        }
    }

    private void displayVouchers(List<VoucherCode> vouchers) {
        cardsContainer.getChildren().clear();

        for (VoucherCode voucher : vouchers) {
            VBox card = createVoucherCard(voucher);
            cardsContainer.getChildren().add(card);
        }
    }

    private VBox createVoucherCard(VoucherCode voucher) {
        // Card container
        VBox card = new VBox();
        card.setSpacing(10);
        card.setPadding(new Insets(15));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8px; " +
                "-fx-border-color: #dee2e6; -fx-border-radius: 8px; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 4, 0, 0, 2);");
        card.setPrefWidth(240);
        card.setMinWidth(240);
        card.setMaxWidth(240);

        // Code (Big)
        Label codeLabel = new Label(voucher.getCode());
        codeLabel.setFont(Font.font("System", FontWeight.BOLD, 20));
        codeLabel.setTextFill(Color.web("#6f42c1"));
        codeLabel.setAlignment(Pos.CENTER);
        codeLabel.setMaxWidth(Double.MAX_VALUE);

        // Value
        Label valueLabel = new Label("💰 $" + voucher.getValue().toString() + " OFF");
        valueLabel.setFont(Font.font("System", FontWeight.BOLD, 16));
        valueLabel.setTextFill(Color.web("#28a745"));
        valueLabel.setAlignment(Pos.CENTER);
        valueLabel.setMaxWidth(Double.MAX_VALUE);

        // Status badge
        Label statusLabel;
        if (voucher.isActive()) {
            if (voucher.getExpiryDate() != null && voucher.getExpiryDate().isBefore(LocalDate.now())) {
                statusLabel = new Label("⚠️ Expired");
                statusLabel.setStyle("-fx-background-color: #fff3cd; -fx-text-fill: #856404; " +
                        "-fx-padding: 4px 8px; -fx-background-radius: 4px; -fx-font-size: 11px;");
            } else {
                statusLabel = new Label("✅ Active");
                statusLabel.setStyle("-fx-background-color: #d4edda; -fx-text-fill: #155724; " +
                        "-fx-padding: 4px 8px; -fx-background-radius: 4px; -fx-font-size: 11px;");
            }
        } else {
            statusLabel = new Label("❌ Inactive");
            statusLabel.setStyle("-fx-background-color: #f8d7da; -fx-text-fill: #721c24; " +
                    "-fx-padding: 4px 8px; -fx-background-radius: 4px; -fx-font-size: 11px;");
        }
        statusLabel.setAlignment(Pos.CENTER);
        statusLabel.setMaxWidth(Double.MAX_VALUE);

        // Expiry date
        String expiryText;
        if (voucher.getExpiryDate() != null) {
            expiryText = "📅 Expires: " + voucher.getExpiryDate().toString();
        } else {
            expiryText = "📅 No expiry";
        }
        Label expiryLabel = new Label(expiryText);
        expiryLabel.setFont(Font.font("System", 11));
        expiryLabel.setTextFill(Color.web("#6c757d"));
        expiryLabel.setAlignment(Pos.CENTER);
        expiryLabel.setMaxWidth(Double.MAX_VALUE);

        // Action buttons
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER);

        Button editBtn = new Button("✏️");
        editBtn.setStyle("-fx-background-color: #ffc107; -fx-text-fill: #212529; -fx-font-weight: bold; " +
                "-fx-padding: 6px 12px; -fx-background-radius: 4px; -fx-cursor: hand;");
        editBtn.setOnAction(e -> handleEdit(voucher));

        Button deleteBtn = new Button("🗑️");
        deleteBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-font-weight: bold; " +
                "-fx-padding: 6px 12px; -fx-background-radius: 4px; -fx-cursor: hand;");
        deleteBtn.setOnAction(e -> handleDelete(voucher));

        buttonBox.getChildren().addAll(editBtn, deleteBtn);

        // Add all to card
        card.getChildren().addAll(codeLabel, valueLabel, statusLabel, expiryLabel, buttonBox);

        return card;
    }

    private void filterVouchers(String searchText) {
        if (searchText == null || searchText.isEmpty()) {
            displayVouchers(allVouchers);
            updateStatusLabel(allVouchers.size());
            return;
        }

        String lowerSearch = searchText.toLowerCase();
        List<VoucherCode> filtered = allVouchers.stream()
                .filter(v -> v.getCode().toLowerCase().contains(lowerSearch) ||
                        v.getValue().toString().contains(lowerSearch))
                .collect(Collectors.toList());

        displayVouchers(filtered);
        updateStatusLabel(filtered.size());
    }

    private void updateStatusLabel(int count) {
        statusLabel.setText("Total: " + count + " voucher" + (count != 1 ? "s" : ""));
    }

    @FXML
    private void handleRefresh() {
        searchField.clear();
        loadVouchers();
    }

    @FXML
    private void handleAdd() {
        openForm(null);
    }

    private void handleEdit(VoucherCode voucher) {
        openForm(voucher);
    }

    private void openForm(VoucherCode voucher) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/fxml/VoucherForm.fxml"));
            Parent root = loader.load();

            VoucherFormController controller = loader.getController();
            controller.setVoucher(voucher);
            controller.setOnSaveCallback(this::handleRefresh);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(voucher == null ? "Add Voucher" : "Edit Voucher");
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.showAndWait();

        } catch (IOException e) {
            showError("Error opening form: " + e.getMessage());
        }
    }

    private void handleDelete(VoucherCode voucher) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText("Delete Voucher");
        alert.setContentText("Are you sure you want to delete voucher \"" + voucher.getCode() + "\"?\n\n" +
                "This will remove this discount code from the system!");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                voucherService.delete(voucher.getId());
                loadVouchers();
                showInfo("Voucher deleted successfully!");
            } catch (SQLException e) {
                showError("Error deleting voucher: " + e.getMessage());
            }
        }
    }

    private void showError(String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    private void showInfo(String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Success");
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
}