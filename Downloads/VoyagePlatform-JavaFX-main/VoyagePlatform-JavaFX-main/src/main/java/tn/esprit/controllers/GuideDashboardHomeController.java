package tn.esprit.controllers;

import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import tn.esprit.utils.SceneNavigator;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import tn.esprit.entities.BookingTour;
import tn.esprit.entities.Guide;
import tn.esprit.services.BookingTourService;
import tn.esprit.utils.GuideSessionManager;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

public class GuideDashboardHomeController {

    // ── Welcome banner ─────────────────────────────────────────────────────
    @FXML private Label lblWelcomeName;
    @FXML private Label lblDate;

    // ── Stat cards ─────────────────────────────────────────────────────────
    @FXML private Label lblUpcoming;
    @FXML private Label lblRevenue;
    @FXML private Label lblUnread;
    @FXML private Label lblConfirmed;

    // ── Bar chart ──────────────────────────────────────────────────────────
    @FXML private BarChart<String, Number> barChart;

    // ── AI Suggestions ─────────────────────────────────────────────────────
    @FXML private Label lblSuggestion1;
    @FXML private Label lblSuggestion2;
    @FXML private Label lblSuggestion3;

    // ── Recent Bookings Table ──────────────────────────────────────────────
    @FXML private TableView<BookingTour> tableRecentBookings;
    @FXML private TableColumn<BookingTour, String> colTour;
    @FXML private TableColumn<BookingTour, String> colTraveler;
    @FXML private TableColumn<BookingTour, Integer> colPax;
    @FXML private TableColumn<BookingTour, String> colTotal;
    @FXML private TableColumn<BookingTour, String> colStatus;
    @FXML private TableColumn<BookingTour, String> colDate;

    private final BookingTourService service = new BookingTourService();

    // ── Init ───────────────────────────────────────────────────────────────

    @FXML
    public void initialize() {
        Guide guide = GuideSessionManager.getCurrentGuide();
        if (guide == null) return;

        // Welcome banner
        lblWelcomeName.setText("Welcome back, " + guide.getFullName().split(" ")[0] + "! 👋");
        lblDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")));

        setupTable();
        loadStatsAsync(guide.getId());
    }

    private void setupTable() {
        colTour.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getTourTitle()));
        colTraveler.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getTravelerName()));
        colPax.setCellValueFactory(cellData -> new SimpleObjectProperty<>(cellData.getValue().getNumberOfPeople()));
        colTotal.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getFormattedPrice()));
        colStatus.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStatusLabel()));
        colDate.setCellValueFactory(cellData -> {
            if (cellData.getValue().getCreatedAt() != null) {
                return new SimpleStringProperty(cellData.getValue().getCreatedAt().format(DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm")));
            }
            return new SimpleStringProperty("—");
        });
    }

    // ── Quick action buttons ───────────────────────────────────────────────

    @FXML private void handleViewBookings() {
        if (GuideDashboardController.getInstance() != null)
            GuideDashboardController.getInstance().handleShowBookings();
    }

    @FXML private void handleGoToAvailability() {
        if (GuideDashboardController.getInstance() != null)
            GuideDashboardController.getInstance().handleShowAvailability();
    }

    @FXML private void handleGoToChat() {
        if (GuideDashboardController.getInstance() != null)
            GuideDashboardController.getInstance().handleShowChat();
    }

    @FXML private void handleShowStats() {
        if (GuideDashboardController.getInstance() != null)
            GuideDashboardController.getInstance().handleShowStats();
    }

    // ── Load all stats async ───────────────────────────────────────────────

    private void loadStatsAsync(int guideId) {
        Task<Void> task = new Task<Void>() {
            int upcoming, unread, confirmed;
            double revenue;
            LinkedHashMap<String, Integer> monthly;
            List<String> suggestions = new ArrayList<>();
            List<BookingTour> recentBookings = new ArrayList<>();

            @Override protected Void call() throws Exception {
                upcoming  = service.countUpcoming      (guideId);
                revenue   = service.revenueThisMonth   (guideId);
                confirmed = service.countTotalConfirmed(guideId);

                // Unread messages — graceful fallback if table doesn't exist yet
                try { unread = service.countUnreadMessages(guideId); }
                catch (Exception e) { unread = 0; }

                // Chart data
                monthly = service.monthlyBookings(guideId);

                // AI suggestions
                try {
                    String topTour = service.getMostViewedTourTitle(guideId);
                    if (topTour != null)
                        suggestions.add("📈 Your most viewed tour: \"" + topTour
                                + "\". Consider adding more weekend availability.");
                } catch (Exception ignored) {}

                try {
                    String peak = service.getPeakMonth(guideId);
                    if (peak != null)
                        suggestions.add("📅 " + peak + " is your busiest month. "
                                + "Prepare extra availability slots.");
                } catch (Exception ignored) {}

                if (upcoming > 0)
                    suggestions.add("⏳ You have " + upcoming + " pending booking"
                            + (upcoming > 1 ? "s" : "") + ". Confirm them soon to secure revenue.");
                else
                    suggestions.add("💡 No pending bookings. Share your tour links to attract travelers!");

                // Recent bookings (top 5)
                List<BookingTour> all = service.findByGuideId(guideId);
                if (all != null) {
                    recentBookings = all.size() > 5 ? all.subList(0, 5) : all;
                }

                return null;
            }

            @Override protected void succeeded() {
                Platform.runLater(() -> {
                    // Stat cards
                    lblUpcoming.setText (String.valueOf(upcoming));
                    lblRevenue.setText  (String.format("%.0f TND", revenue));
                    lblUnread.setText   (String.valueOf(unread));
                    lblConfirmed.setText(String.valueOf(confirmed));

                    // Bar chart
                    barChart.getData().clear();
                    XYChart.Series<String, Number> series = new XYChart.Series<>();
                    series.setName("Bookings");
                    monthly.forEach((month, count) ->
                            series.getData().add(new XYChart.Data<>(month, count)));
                    barChart.getData().add(series);

                    // AI suggestions (up to 3)
                    Label[] labels = {lblSuggestion1, lblSuggestion2, lblSuggestion3};
                    for (int i = 0; i < labels.length; i++) {
                        if (labels[i] != null) {
                            if (i < suggestions.size()) {
                                labels[i].setText(suggestions.get(i));
                                labels[i].setVisible(true);
                                labels[i].setManaged(true);
                            } else {
                                labels[i].setVisible(false);
                                labels[i].setManaged(false);
                            }
                        }
                    }

                    // Populate table
                    tableRecentBookings.setItems(FXCollections.observableArrayList(recentBookings));
                });
            }

            @Override protected void failed() {
                System.err.println("❌ Dashboard stats failed: " + getException().getMessage());
            }
        };
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }
}
