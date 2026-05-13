package tn.esprit.controllers;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.chart.*;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import tn.esprit.entities.Guide;
import tn.esprit.services.BookingTourService;
import tn.esprit.services.TourService;
import tn.esprit.services.TourViewService;
import tn.esprit.utils.GuideSessionManager;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.TreeMap;

public class GuideAIStatsController {

    @FXML private Label lblTotalViews;
    @FXML private Label lblConversionRate;
    @FXML private Label lblAvgValue;
    @FXML private Label lblTotalRevenue;

    @FXML private LineChart<String, Number> lineChart;
    @FXML private PieChart pieChart;
    @FXML private VBox vboxInsights;

    private final TourViewService viewService = new TourViewService();
    private final BookingTourService bookingService = new BookingTourService();
    private final TourService tourService = new TourService();

    @FXML
    public void initialize() {
        Guide guide = GuideSessionManager.getCurrentGuide();
        if (guide == null) return;

        loadStatsAsync(guide.getId());
    }

    private void loadStatsAsync(int guideId) {
        Task<Void> task = new Task<Void>() {
            int totalViews, totalBookings;
            double conversionRate, avgValue, totalRevenue;
            Map<LocalDate, Integer> dailyViews;
            Map<LocalDate, Integer> dailyBookings;
            Map<String, Integer> statusDistribution;

            @Override
            protected Void call() throws Exception {
                totalViews = viewService.getTotalViewsForGuide(guideId);
                totalBookings = bookingService.countTotal(guideId);
                totalRevenue = bookingService.totalRevenue(guideId);
                avgValue = bookingService.getAverageBookingValue(guideId);

                conversionRate = totalViews > 0 ? (double) totalBookings / totalViews * 100 : 0;

                dailyViews = viewService.getDailyViewsLast30Days(guideId);
                dailyBookings = bookingService.getDailyBookingsLast30Days(guideId);
                statusDistribution = bookingService.getStatusDistribution(guideId);

                return null;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    lblTotalViews.setText(String.valueOf(totalViews));
                    lblConversionRate.setText(String.format("%.1f%%", conversionRate));
                    lblAvgValue.setText(String.format("%.0f TND", avgValue));
                    lblTotalRevenue.setText(String.format("%.0f TND", totalRevenue));

                    populateTrendChart(dailyViews, dailyBookings);
                    populatePieChart(statusDistribution);
                    generateInsights(conversionRate, totalViews, totalBookings, totalRevenue, statusDistribution);
                });
            }

            @Override
            protected void failed() {
                getException().printStackTrace();
            }
        };

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private void populateTrendChart(Map<LocalDate, Integer> views, Map<LocalDate, Integer> bookings) {
        lineChart.getData().clear();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM dd");

        XYChart.Series<String, Number> viewSeries = new XYChart.Series<>();
        viewSeries.setName("Views");

        XYChart.Series<String, Number> bookingSeries = new XYChart.Series<>();
        bookingSeries.setName("Bookings");

        // Use a TreeMap to ensure order by date
        Map<LocalDate, Integer> combined = new TreeMap<>(views);
        combined.keySet().forEach(date -> {
            String label = date.format(fmt);
            viewSeries.getData().add(new XYChart.Data<>(label, views.getOrDefault(date, 0)));
            bookingSeries.getData().add(new XYChart.Data<>(label, bookings.getOrDefault(date, 0)));
        });

        lineChart.getData().addAll(viewSeries, bookingSeries);
    }

    private void populatePieChart(Map<String, Integer> distribution) {
        pieChart.getData().clear();
        distribution.forEach((status, count) -> {
            if (count > 0) {
                pieChart.getData().add(new PieChart.Data(status.toUpperCase(), count));
            }
        });
    }

    private void generateInsights(double convRate, int views, int bookings, double revenue, Map<String, Integer> status) {
        vboxInsights.getChildren().clear();

        if (views == 0) {
            addInsight("🚀 No views yet? Try sharing your tour links on social media to get your first travelers!", "#175CD3");
        } else {
            if (convRate < 3.0) {
                addInsight("📝 Your conversion rate is low (" + String.format("%.1f%%", convRate) + "). Consider adding more high-quality photos and details to your tour descriptions.", "#B54708");
            } else if (convRate > 10.0) {
                addInsight("🔥 Excellent conversion rate! Your tours are very attractive. Consider increasing your availability to capture more bookings.", "#027A48");
            }

            int cancelled = status.getOrDefault("cancelled", 0);
            double cancelRate = bookings > 0 ? (double) cancelled / bookings * 100 : 0;
            if (cancelRate > 20.0) {
                addInsight("⚠️ High cancellation rate (" + String.format("%.1f%%", cancelRate) + "). Try to be more flexible with dates or improve your communication before confirmation.", "#B42318");
            }

            if (views > 100 && bookings < 2) {
                addInsight("💰 Many people are looking but few are booking. Maybe your price is slightly too high for the current market?", "#175CD3");
            }
        }

        if (revenue > 0) {
            addInsight("📈 Great job! You've earned " + String.format("%.0f TND", revenue) + " so far. Keep providing amazing experiences!", "#027A48");
        }
        
        if (vboxInsights.getChildren().isEmpty()) {
            addInsight("💡 Keep hosting and getting views to unlock more personalized AI insights.", "#667085");
        }
    }

    private void addInsight(String text, String color) {
        Label l = new Label(text);
        l.setWrapText(true);
        l.setMaxWidth(800);
        l.setStyle("-fx-font-size:13; -fx-text-fill:" + color + "; -fx-padding:10 16; " +
                   "-fx-background-color:rgba(0,0,0,0.03); -fx-background-radius:8;");
        vboxInsights.getChildren().add(l);
    }
}
