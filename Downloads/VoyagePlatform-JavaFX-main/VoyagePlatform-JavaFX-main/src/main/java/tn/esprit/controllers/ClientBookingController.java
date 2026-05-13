package tn.esprit.controllers;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import tn.esprit.entities.BookingTour;
import tn.esprit.entities.Tour;
import tn.esprit.entities.Transport;
import tn.esprit.entities.Reservation;
import tn.esprit.services.BookingTourService;
import tn.esprit.services.ReservationService;
import tn.esprit.utils.EmailService;
import tn.esprit.utils.StripeService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Handles Tour AND Transport booking with Stripe payment.
 */
public class ClientBookingController {

    // ── Injected by the caller before loading this controller ─────────
    private static Tour currentTour;
    private static Transport currentTransport; // NEW: Support for Transport

    public static void setTour(Tour tour) {
        currentTour = tour;
        currentTransport = null; // Ensure no overlap
    }

    public static void setTransport(Transport transport) {
        currentTransport = transport;
        currentTour = null; // Ensure no overlap
    }

    // ── FXML ──────────────────────────────────────────────────────────
    @FXML private Label           lblTourTitle;
    @FXML private Label           lblTourLocation;
    @FXML private Label           lblTourPrice;
    @FXML private Label           lblTotalPrice;

    @FXML private TextField       tfName;
    @FXML private TextField       tfEmail;
    @FXML private TextField       tfPhone;
    @FXML private ComboBox<tn.esprit.entities.GuideAvailability> cbAvailability;
    @FXML private Spinner<Integer> spPeople;

    @FXML private Label           lblError;
    @FXML private Label           lblStatus;
    @FXML private Button          btnPay;
    @FXML private VBox            loadingPane;

    // ── Services ──────────────────────────────────────────────────────
    private final BookingTourService bookingService = new BookingTourService();
    private final ReservationService reservationService = new ReservationService(); // NEW
    private final tn.esprit.services.GuideAvailabilityService slotService = new tn.esprit.services.GuideAvailabilityService();
    private ScheduledExecutorService pollExecutor;
    private String stripeSessionId;

    private boolean isTransportMode = false;

    // ── Init ──────────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        // Determine which mode we are in
        if (currentTransport != null) {
            isTransportMode = true;
            initTransportMode();
        } else if (currentTour != null) {
            isTransportMode = false;
            initTourMode();
        } else {
            return;
        }

        spPeople.valueProperty().addListener((obs, o, n) -> updateTotal());
        updateTotal();
        hideError();
        setLoadingVisible(false);
    }

    private void initTourMode() {
        lblTourTitle.setText(currentTour.getTitle());
        lblTourLocation.setText("📍 " + currentTour.getLocation());
        lblTourPrice.setText(String.format("%.0f TND / person", currentTour.getPrice()));

        // Populate availability for tours
        if (currentTour.getGuide() != null) {
            try {
                java.util.List<tn.esprit.entities.GuideAvailability> slots = slotService.getAvailabilitiesByGuide(currentTour.getGuide().getId());
                java.util.List<tn.esprit.entities.GuideAvailability> availableSlots = new java.util.ArrayList<>();
                java.time.LocalDate now = java.time.LocalDate.now();
                for (tn.esprit.entities.GuideAvailability s : slots) {
                    if (s.isAvailable() && s.getBookedPeople() < s.getMaxPeople() && !s.getDate().isBefore(now)) {
                        availableSlots.add(s);
                    }
                }
                cbAvailability.setItems(javafx.collections.FXCollections.observableArrayList(availableSlots));
                cbAvailability.setConverter(new javafx.util.StringConverter<tn.esprit.entities.GuideAvailability>() {
                    private final DateTimeFormatter D_FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy");
                    private final DateTimeFormatter T_FMT = DateTimeFormatter.ofPattern("HH:mm");
                    @Override public String toString(tn.esprit.entities.GuideAvailability a) {
                        if (a == null) return "";
                        return a.getDate().format(D_FMT) + " | " + a.getStartTime().format(T_FMT) + " - " + a.getEndTime().format(T_FMT)
                                + " (" + (a.getMaxPeople() - a.getBookedPeople()) + " spots left)";
                    }
                    @Override public tn.esprit.entities.GuideAvailability fromString(String s) { return null; }
                });
            } catch (Exception e) { e.printStackTrace(); }
        }

        cbAvailability.valueProperty().addListener((obs, o, n) -> {
            if (n != null) {
                int maxSpots = n.getMaxPeople() - n.getBookedPeople();
                spPeople.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, Math.max(1, maxSpots), 1));
                updateTotal();
            }
        });
    }

    private void initTransportMode() {
        // Hide guide availability for transports
        cbAvailability.setVisible(false);
        cbAvailability.setManaged(false);

        lblTourTitle.setText(currentTransport.getTypeLabel() + " : " + currentTransport.getCompanyName());
        lblTourLocation.setText(" " + currentTransport.getDepartureCity() + "   →   " + currentTransport.getArrivalCity());
        lblTourPrice.setText(String.format("%.0f TND / ticket", currentTransport.getPrice()));

        // Limit spinner to available seats
        int maxSeats = currentTransport.getAvailableSeats() > 0 ? currentTransport.getAvailableSeats() : 10;
        spPeople.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, maxSeats, 1));
    }

    private void updateTotal() {
        double price = isTransportMode ? currentTransport.getPrice() : currentTour.getPrice();
        int people = (spPeople.getValue() != null) ? spPeople.getValue() : 1;
        lblTotalPrice.setText(String.format("Total: %.0f TND", price * people));
    }

    // ── Pay button ────────────────────────────────────────────────────
    @FXML
    private void handlePay() {
        hideError();
        if (!validateForm()) return;

        String name   = tfName.getText().trim();
        String email  = tfEmail.getText().trim();
        String phone  = tfPhone.getText().trim();
        int    people = spPeople.getValue();

        double price = isTransportMode ? currentTransport.getPrice() : currentTour.getPrice();
        double total = price * people;
        tn.esprit.entities.GuideAvailability selectedSlot = isTransportMode ? null : cbAvailability.getValue();

        String stripeItemName = isTransportMode ?
                "Transport: " + currentTransport.getDepartureCity() + " → " + currentTransport.getArrivalCity() :
                currentTour.getTitle();

        setLoading(true);
        setStatus("Opening Stripe checkout in your browser…");

        Task<String> task = new Task<String>() {
            @Override protected String call() {
                return StripeService.createCheckoutSession(stripeItemName, total, email);
            }
        };

        task.setOnSucceeded(e -> Platform.runLater(() -> {
            stripeSessionId = task.getValue();
            if (stripeSessionId == null) {
                setLoading(false);
                showError("Could not create Stripe session. Check your STRIPE_SECRET_KEY.");
                return;
            }
            setStatus("⏳ Waiting for payment…\nComplete payment in the browser, then return here.");
            startPolling(name, email, phone, people, total, selectedSlot);
        }));

        task.setOnFailed(e -> Platform.runLater(() -> {
            setLoading(false);
            showError("Stripe error: " + task.getException().getMessage());
        }));

        new Thread(task, "stripe-init").start();
    }

    // ── Poll Stripe every 3s until paid or timeout ────────────────────
    private void startPolling(String name, String email, String phone,
                              int people, double total, tn.esprit.entities.GuideAvailability selectedSlot) {
        pollExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "stripe-poller");
            t.setDaemon(true);
            return t;
        });

        final int[] attempts = {0};
        final int   maxAttempts = 40; // 40 × 3s = 2 minutes

        pollExecutor.scheduleAtFixedRate(() -> {
            attempts[0]++;
            boolean paid = StripeService.isSessionPaid(stripeSessionId);

            if (paid) {
                pollExecutor.shutdown();
                String paymentIntentId = StripeService.getPaymentIntentId(stripeSessionId);
                Platform.runLater(() -> onPaymentSuccess(name, email, phone, people, total, paymentIntentId, selectedSlot));
            } else if (attempts[0] >= maxAttempts) {
                pollExecutor.shutdown();
                Platform.runLater(() -> {
                    setLoading(false);
                    setStatus("");
                    showError("Payment timed out. If you completed payment, contact support.\nSession: " + stripeSessionId);
                });
            }
        }, 3, 3, TimeUnit.SECONDS);
    }

    // ── Payment confirmed → save to DB ────────────────────────────────
    private void onPaymentSuccess(String name, String email, String phone,
                                  int people, double total, String paymentIntentId, tn.esprit.entities.GuideAvailability selectedSlot) {
        setStatus("✅ Payment confirmed! Saving your booking…");

        Task<Void> saveTask = new Task<Void>() {
            @Override protected Void call() throws Exception {
                if (isTransportMode) {
                    saveTransportReservation(name, email, phone, people, total);
                } else {
                    saveTourBooking(name, email, phone, people, total, paymentIntentId, selectedSlot);
                }
                return null;
            }
        };

        saveTask.setOnSucceeded(e -> Platform.runLater(() -> {
            setLoading(false);
            showSuccessDialog(name, email, total);
        }));

        saveTask.setOnFailed(e -> Platform.runLater(() -> {
            setLoading(false);
            showError("⚠️ Payment succeeded but booking save failed.\nPlease contact support with Payment ID: " + paymentIntentId);
        }));

        new Thread(saveTask, "save-booking").start();
    }

    private void saveTourBooking(String name, String email, String phone, int people, double total, String paymentIntentId, tn.esprit.entities.GuideAvailability selectedSlot) throws Exception {
        String uuid       = UUID.randomUUID().toString().replace("-", "");
        String tourDate   = selectedSlot != null ? selectedSlot.getDate().toString() : "TBD";
        String jitsiLink  = EmailService.getJitsiLink(currentTour.getTitle(), tourDate, uuid);

        BookingTour booking = new BookingTour();
        booking.setGuideId       (currentTour.getGuide() != null ? currentTour.getGuide().getId() : 0);
        if (selectedSlot != null) booking.setAvailabilityId(selectedSlot.getId());
        booking.setTourTitle     (currentTour.getTitle());
        booking.setTravelerName  (name);
        booking.setTravelerEmail (email);
        booking.setTravelerPhone (phone);
        booking.setNumberOfPeople(people);
        booking.setTotalPrice    (total);
        booking.setStatus        ("Confirmed");
        booking.setMeetingLink   (jitsiLink);
        booking.setMeetingUuid   (uuid);
        booking.setCreatedAt     (LocalDateTime.now());

        bookingService.save(booking, currentTour.getId());

        EmailService.sendBookingConfirmation(email, name, currentTour.getTitle(), tourDate, currentTour.getLocation(), total, uuid);
        if (currentTour.getGuide() != null && currentTour.getGuide().getEmail() != null) {
            EmailService.sendGuideBookingNotification(currentTour.getGuide().getEmail(), currentTour.getGuide().getFullName(), name, currentTour.getTitle(), tourDate, jitsiLink);
        }
    }

    private void saveTransportReservation(String name, String email, String phone, int people, double total) throws Exception {
        Reservation r = new Reservation();
        r.setVoyageId(currentTransport.getId());
        r.setDate(LocalDate.now());
        r.setNbPersonnes(people);
        r.setTotal(total);
        r.setPaiement("Stripe");
        r.setStatut("confirmed");
        // Calling the existing service to save
        reservationService.create(r);
        System.out.println("[Transport Stripe] Reservation saved successfully.");
    }

    // ── Success dialog ────────────────────────────────────────────────
    private void showSuccessDialog(String name, String email, double total) {
        String itemType = isTransportMode ? "Transport Ticket" : "Tour Booking";
        String itemName = isTransportMode ?
                (currentTransport.getDepartureCity() + " → " + currentTransport.getArrivalCity()) :
                currentTour.getTitle();

        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("Payment Confirmed! 🎉");
        a.setHeaderText("✅ Your " + itemType + " is confirmed!");
        a.setContentText(
                "Thank you, " + name + "!\n\n" +
                        "Item:   " + itemName + "\n" +
                        "Total:   " + String.format("%.0f TND", total) + "\n\n" +
                        (isTransportMode ? "Have a safe trip! 🚌✈️" : "📧 A confirmation email with your video meeting link has been sent to:\n   " + email)
        );
        a.showAndWait();
        handleCancel();
    }

    // ── Cancel ────────────────────────────────────────────────────────
    @FXML
    private void handleCancel() {
        if (pollExecutor != null && !pollExecutor.isShutdown()) pollExecutor.shutdown();
        navigateBack();
    }

    private void navigateBack() {
        if (btnPay == null || btnPay.getScene() == null) return;
        try {
            javafx.scene.Node content = javafx.fxml.FXMLLoader.load(
                    getClass().getResource("/tn/esprit/views/Clientlanding.fxml"));
            javafx.scene.Node root = btnPay.getScene().getRoot();
            if (root instanceof javafx.scene.layout.BorderPane) {
                ((javafx.scene.layout.BorderPane) root).setCenter(content);
            } else {
                javafx.scene.layout.StackPane contentPane = (javafx.scene.layout.StackPane) root.lookup("#contentArea");
                if (contentPane != null) contentPane.getChildren().setAll(content);
            }
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    // ── Validation ────────────────────────────────────────────────────
    private boolean validateForm() {
        String name  = tfName.getText().trim();
        String email = tfEmail.getText().trim();
        if (name.isEmpty())                       { showError("Full name is required.");     return false; }
        if (email.isEmpty() || !email.contains("@")) { showError("Enter a valid email.");   return false; }
        if (currentTour == null && currentTransport == null) { showError("No item selected."); return false; }
        return true;
    }

    // ── UI helpers ────────────────────────────────────────────────────
    private void setLoading(boolean on) {
        btnPay.setDisable(on);
        btnPay.setText(on ? "Processing…" : "💳  Pay with Stripe");
        setLoadingVisible(on);
    }

    private void setLoadingVisible(boolean v) {
        if (loadingPane != null) { loadingPane.setVisible(v); loadingPane.setManaged(v); }
    }

    private void setStatus(String msg) {
        if (lblStatus != null) {
            lblStatus.setText(msg);
            lblStatus.setVisible(!msg.isEmpty());
            lblStatus.setManaged(!msg.isEmpty());
        }
    }

    private void showError(String msg) {
        if (lblError != null) {
            lblError.setText(msg);
            lblError.setVisible(true);
            lblError.setManaged(true);
        }
    }

    private void hideError() {
        if (lblError != null) { lblError.setVisible(false); lblError.setManaged(false); }
    }
}