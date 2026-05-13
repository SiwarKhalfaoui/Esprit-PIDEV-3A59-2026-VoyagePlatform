package tn.esprit.controllers;

import tn.esprit.entities.VoucherCode;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.util.Callback;
import tn.esprit.services.VoucherCodeService;

import java.math.BigDecimal;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.ResourceBundle;

public class VoucherFormController implements Initializable {

    @FXML private Label titleLabel;
    @FXML private TextField codeField;
    @FXML private TextField valueField;
    @FXML private DatePicker expiryDatePicker;
    @FXML private CheckBox activeCheck;
    @FXML private Label errorLabel;
    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private VoucherCodeService voucherService;
    private VoucherCode voucher;
    private Runnable onSaveCallback;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        voucherService = new VoucherCodeService();

        // CRITICAL FIX: Prevent user from typing invalid text like "5464" into the date box
        expiryDatePicker.setEditable(false);

        // Setup DatePicker to disable past dates
        setupDatePickerValidation();

        // Setup buttons
        cancelButton.setOnAction(e -> closeWindow());
        saveButton.setOnAction(e -> handleSave());

        // Hide error initially
        errorLabel.setVisible(false);
    }

    private void setupDatePickerValidation() {
        Callback<DatePicker, DateCell> dayCellFactory = new Callback<DatePicker, DateCell>() {
            @Override
            public DateCell call(final DatePicker datePicker) {
                return new DateCell() {
                    @Override
                    public void updateItem(LocalDate item, boolean empty) {
                        super.updateItem(item, empty);
                        if (item.isBefore(LocalDate.now())) {
                            setDisable(true);
                            setStyle("-fx-background-color: #ffc0cb;");
                        }
                    }
                };
            }
        };
        expiryDatePicker.setDayCellFactory(dayCellFactory);
    }

    public void setVoucher(VoucherCode voucher) {
        this.voucher = voucher;

        if (voucher != null) {
            titleLabel.setText("Edit Voucher");
            codeField.setText(voucher.getCode());
            valueField.setText(voucher.getValue().toString());
            if (voucher.getExpiryDate() != null) {
                expiryDatePicker.setValue(voucher.getExpiryDate());
            }
            activeCheck.setSelected(voucher.isActive());
        } else {
            titleLabel.setText("Add Voucher");
            activeCheck.setSelected(true);
        }
    }

    public void setOnSaveCallback(Runnable callback) {
        this.onSaveCallback = callback;
    }

    private void handleSave() {
        String code = codeField.getText();
        String valueText = valueField.getText();

        if (code == null || code.trim().isEmpty()) {
            showError("Voucher code is required!");
            return;
        }

        if (valueText == null || valueText.trim().isEmpty()) {
            showError("Voucher value is required!");
            return;
        }

        String trimmedCode = code.trim().toUpperCase();

        if (!trimmedCode.matches("^[A-Z0-9]+$")) {
            showError("Voucher code must contain only letters and numbers!");
            return;
        }

        try {
            BigDecimal value = new BigDecimal(valueText.trim());

            if (value.compareTo(BigDecimal.ZERO) <= 0) {
                showError("Voucher value must be greater than 0!");
                return;
            }

            if (isDuplicateCode(trimmedCode)) {
                showError("Voucher code \"" + trimmedCode + "\" already exists!");
                return;
            }

            if (voucher == null) {
                voucher = new VoucherCode();
            }

            voucher.setCode(trimmedCode);
            voucher.setValue(value);
            voucher.setExpiryDate(expiryDatePicker.getValue());
            voucher.setActive(activeCheck.isSelected());

            if (voucher.getId() == 0) {
                voucherService.insert(voucher);
            } else {
                voucherService.update(voucher);
            }

            if (onSaveCallback != null) {
                onSaveCallback.run();
            }
            closeWindow();

        } catch (NumberFormatException e) {
            showError("Invalid value format. Please enter a valid number.");
        } catch (SQLException e) {
            showError("Database error: " + e.getMessage());
        }
    }

    private boolean isDuplicateCode(String code) throws SQLException {
        List<VoucherCode> allVouchers = voucherService.getAll();
        String lowerCode = code.toLowerCase();

        for (VoucherCode v : allVouchers) {
            if (voucher != null && voucher.getId() != 0 && v.getId() == voucher.getId()) {
                continue;
            }
            if (v.getCode().toLowerCase().equals(lowerCode)) {
                return true;
            }
        }
        return false;
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }

    private void closeWindow() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }
}