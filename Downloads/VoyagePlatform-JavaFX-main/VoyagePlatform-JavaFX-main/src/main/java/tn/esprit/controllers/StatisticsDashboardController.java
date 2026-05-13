package tn.esprit.controllers;

import tn.esprit.entities.Accommodation;
import tn.esprit.entities.AccommodationReservation;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import tn.esprit.services.AccommodationReservationService;
import tn.esprit.services.AccommodationService;

import java.net.URL;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class StatisticsDashboardController implements Initializable {

    @FXML
    private PieChart reservationsPieChart;

    @FXML
    private BarChart<String, Number> accommodationsBarChart;

    private AccommodationReservationService reservationService;
    private AccommodationService accommodationService;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        reservationService = new AccommodationReservationService();
        accommodationService = new AccommodationService();

        loadReservationStatistics();
        loadAccommodationStatistics();
    }

    private void loadReservationStatistics() {
        try {
            List<AccommodationReservation> reservations = reservationService.getAll();
            
            // Count reservations by status
            Map<String, Long> statusCounts = reservations.stream()
                    .collect(Collectors.groupingBy(
                            r -> r.getStatus() != null ? capitalize(r.getStatus()) : "Unknown",
                            Collectors.counting()
                    ));

            ObservableList<PieChart.Data> pieChartData = FXCollections.observableArrayList();
            for (Map.Entry<String, Long> entry : statusCounts.entrySet()) {
                pieChartData.add(new PieChart.Data(entry.getKey() + " (" + entry.getValue() + ")", entry.getValue()));
            }

            reservationsPieChart.setData(pieChartData);

        } catch (SQLException e) {
            e.printStackTrace();
            System.err.println("❌ Error loading reservation statistics: " + e.getMessage());
        }
    }

    private void loadAccommodationStatistics() {
        try {
            List<Accommodation> accommodations = accommodationService.getAll();

            // Count accommodations by type
            Map<String, Long> typeCounts = accommodations.stream()
                    .collect(Collectors.groupingBy(
                            a -> a.getType() != null ? capitalize(a.getType()) : "Unknown",
                            Collectors.counting()
                    ));

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Accommodations count by category");

            for (Map.Entry<String, Long> entry : typeCounts.entrySet()) {
                series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
            }

            accommodationsBarChart.getData().clear();
            accommodationsBarChart.getData().add(series);

        } catch (SQLException e) {
            e.printStackTrace();
            System.err.println("❌ Error loading accommodation statistics: " + e.getMessage());
        }
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }
}
