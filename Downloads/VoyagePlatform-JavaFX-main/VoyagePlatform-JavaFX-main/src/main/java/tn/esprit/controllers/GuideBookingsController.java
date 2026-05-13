package tn.esprit.controllers;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import tn.esprit.entities.BookingTour;
import tn.esprit.entities.Guide;
import tn.esprit.services.BookingTourService;
import tn.esprit.utils.EmailService;
import tn.esprit.utils.GuideSessionManager;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

public class GuideBookingsController {

    @FXML private TextField tfSearch;
    @FXML private ComboBox<String> cbStatusFilter;
    @FXML private TableView<BookingTour> tableBookings;

    @FXML private TableColumn<BookingTour, String> colTour;
    @FXML private TableColumn<BookingTour, String> colTraveler;
    @FXML private TableColumn<BookingTour, String> colContact;
    @FXML private TableColumn<BookingTour, Integer> colPax;
    @FXML private TableColumn<BookingTour, String> colPrice;
    @FXML private TableColumn<BookingTour, String> colStatus;
    @FXML private TableColumn<BookingTour, String> colDate;

    private final BookingTourService bookingService = new BookingTourService();
    private ObservableList<BookingTour> masterData = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupTable();
        setupFilters();
        loadData();
    }

    private void setupTable() {
        colTour.setCellValueFactory(new PropertyValueFactory<>("tourTitle"));
        colTraveler.setCellValueFactory(new PropertyValueFactory<>("travelerName"));
        colContact.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getTravelerEmail() + "\n" + cell.getValue().getTravelerPhone()
        ));
        colPax.setCellValueFactory(new PropertyValueFactory<>("numberOfPeople"));
        colPrice.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getFormattedPrice()));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatusLabel()));
        colDate.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getCreatedAt() != null ? cell.getValue().getCreatedAt().toString() : "N/A"
        ));

        // Styling for status
        colStatus.setCellFactory(column -> new TableCell<BookingTour, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (item.contains("Confirmed")) setStyle("-fx-text-fill: #12B76A; -fx-font-weight: bold;");
                    else if (item.contains("Cancelled")) setStyle("-fx-text-fill: #F04438; -fx-font-weight: bold;");
                    else setStyle("-fx-text-fill: #F79009; -fx-font-weight: bold;");
                }
            }
        });
    }

    private void setupFilters() {
        cbStatusFilter.setItems(FXCollections.observableArrayList("All Statuses", "Pending", "Confirmed", "Cancelled"));
        cbStatusFilter.setValue("All Statuses");

        FilteredList<BookingTour> filteredData = new FilteredList<>(masterData, p -> true);

        tfSearch.textProperty().addListener((obs, old, newValue) -> updateFilter(filteredData));
        cbStatusFilter.valueProperty().addListener((obs, old, newValue) -> updateFilter(filteredData));

        tableBookings.setItems(filteredData);
    }

    private void updateFilter(FilteredList<BookingTour> filteredData) {
        String searchText = tfSearch.getText() == null ? "" : tfSearch.getText().toLowerCase();
        String statusFilter = cbStatusFilter.getValue();

        filteredData.setPredicate(booking -> {
            boolean matchesSearch = booking.getTravelerName().toLowerCase().contains(searchText) ||
                                  booking.getTourTitle().toLowerCase().contains(searchText);
            
            boolean matchesStatus = statusFilter.equals("All Statuses") || 
                                   booking.getStatus().equalsIgnoreCase(statusFilter);

            return matchesSearch && matchesStatus;
        });
    }

    private void loadData() {
        Guide current = GuideSessionManager.getCurrentGuide();
        if (current == null) return;

        Task<List<BookingTour>> task = new Task<List<BookingTour>>() {
            @Override
            protected List<BookingTour> call() throws Exception {
                return bookingService.findByGuideId(current.getId());
            }

            @Override
            protected void succeeded() {
                masterData.setAll(getValue());
            }
        };
        new Thread(task).start();
    }

    @FXML
    private void handleConfirm() {
        BookingTour selected = tableBookings.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a booking to confirm.");
            return;
        }

        try {
            // 1. Update status
            bookingService.updateStatus(selected.getId(), "confirmed");
            
            // 2. Generate Jitsi UUID if not exists
            String uuid = selected.getMeetingUuid();
            String jitsiLink;
            
            if (uuid == null || uuid.trim().isEmpty()) {
                uuid = UUID.randomUUID().toString();
                String dateStr = selected.getCreatedAt() != null ? selected.getCreatedAt().toLocalDate().toString() : "TBD";
                jitsiLink = EmailService.getJitsiLink(selected.getTourTitle(), dateStr, uuid);
                bookingService.updateMeetingLink(selected.getId(), jitsiLink, uuid);
            } else {
                jitsiLink = selected.getMeetingLink();
            }
            
            // 3. Send confirmation email to traveler
            boolean sent = EmailService.sendBookingConfirmation(
                    selected.getTravelerEmail(),
                    selected.getTravelerName(),
                    selected.getTourTitle(),
                    selected.getCreatedAt() != null ? selected.getCreatedAt().toLocalDate().toString() : "TBD",
                    "Online Meeting",
                    selected.getTotalPrice(),
                    uuid
            );

            if (sent) {
                showAlert("Success", "Booking confirmed and email sent to traveler!");
            } else {
                showAlert("Warning", "Booking confirmed, but failed to send email. Check SMTP settings.");
            }
            loadData();
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not confirm booking: " + e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        BookingTour selected = tableBookings.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a booking to cancel.");
            return;
        }
        try {
            bookingService.updateStatus(selected.getId(), "cancelled");
            loadData();
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not cancel booking: " + e.getMessage());
        }
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
