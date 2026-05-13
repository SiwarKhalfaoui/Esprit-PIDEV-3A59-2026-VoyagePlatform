package tn.esprit.controllers;

import tn.esprit.entities.Tour;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

import java.io.File;

public class ClientTourDetailController {

    // ── Hero ──────────────────────────────────────────────────────────────
    @FXML private StackPane heroPane;
    @FXML private ImageView heroImage;
    @FXML private Label     lblTitle;
    @FXML private Label     lblCategory;
    @FXML private Label     lblLocation;
    @FXML private Label     lblDuration;
    @FXML private Label     lblStatus;

    // ── Body ──────────────────────────────────────────────────────────────
    @FXML private Label     lblDescription;
    @FXML private Label     lblPrice;
    @FXML private Button    btnBook;

    // ── Highlights ────────────────────────────────────────────────────────
    @FXML private Label     hlLocation;
    @FXML private Label     hlDuration;
    @FXML private Label     hlCategory;
    @FXML private Label     hlStatus;

    // ── Guide card ────────────────────────────────────────────────────────
    @FXML private StackPane guidePhotoPane;
    @FXML private Circle    guideFallbackCircle;
    @FXML private Label     guideInitial;
    @FXML private ImageView guidePhoto;
    @FXML private Label     lblGuideName;
    @FXML private Label     lblGuideBio;

    // ── Booking Overlay ───────────────────────────────────────────────────
    @FXML private StackPane bookingOverlay;
    @FXML private Label     lblBookingTourTitle;
    @FXML private TextField tfBookName;
    @FXML private TextField tfBookEmail;
    @FXML private TextField tfBookPhone;
    @FXML private Spinner<Integer> spinBookPeople;
    @FXML private Label     lblBookingTotal;

    private Tour currentTour;
    private final tn.esprit.services.BookingTourService bookingService = new tn.esprit.services.BookingTourService();

    // ── Public entry-point ────────────────────────────────────────────────

    /**
     * Call this right after loading the FXML to populate all fields.
     */
    public void setTour(Tour tour) {
        this.currentTour = tour;
        Platform.runLater(this::populateView);

        // ── AI Analytics Tracking ──
        if (tour != null) {
            new Thread(() -> {
                try {
                    tn.esprit.services.TourViewService viewService = new tn.esprit.services.TourViewService();
                    viewService.trackView(tour.getId());
                } catch (Exception e) {
                    System.err.println("Could not track tour view: " + e.getMessage());
                }
            }).start();
        }
    }

    @FXML
    public void initialize() {
        // Bind hero image to fill the pane (same pattern as other controllers)
        if (heroImage != null && heroPane != null) {
            Platform.runLater(() -> {
                heroImage.fitWidthProperty().bind(heroPane.widthProperty());
                heroImage.fitHeightProperty().bind(heroPane.heightProperty());
            });
        }

        if (spinBookPeople != null) {
            spinBookPeople.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 20, 1));
            spinBookPeople.valueProperty().addListener((obs, oldVal, newVal) -> updateBookingTotal());
        }
    }

    // ── Populate ──────────────────────────────────────────────────────────

    private void populateView() {
        if (currentTour == null) return;

        // ── Hero image ──────────────────────────────────────────────────
        loadHeroImage(currentTour.getImagePath());

        // ── Text fields ─────────────────────────────────────────────────
        lblTitle.setText(currentTour.getTitle());
        lblCategory.setText(currentTour.getCategoryName() != null
                ? currentTour.getCategoryName().toUpperCase() : "TOUR");

        lblLocation.setText("📍 " + currentTour.getLocation());
        lblDuration.setText("🕐 " + currentTour.getDuration()
                + (currentTour.getDuration() == 1 ? " day" : " days"));

        // Status badge (hero strip)
        if (currentTour.isActive()) {
            lblStatus.setText("✓  Available");
            lblStatus.setStyle("-fx-font-size: 13; -fx-font-weight: bold;" +
                    "-fx-text-fill: #22C55E;" +
                    "-fx-background-color: rgba(34,197,94,0.15);" +
                    "-fx-background-radius: 6; -fx-padding: 4 14 4 14;");
        } else {
            lblStatus.setText("✗  Unavailable");
            lblStatus.setStyle("-fx-font-size: 13; -fx-font-weight: bold;" +
                    "-fx-text-fill: #EF4444;" +
                    "-fx-background-color: rgba(239,68,68,0.15);" +
                    "-fx-background-radius: 6; -fx-padding: 4 14 4 14;");
        }

        // ── Description ─────────────────────────────────────────────────
        lblDescription.setText(currentTour.getDescription() != null
                ? currentTour.getDescription() : "No description available.");

        // ── Price ───────────────────────────────────────────────────────
        lblPrice.setText(String.format("%.0f TND", currentTour.getPrice()));

        // ── Book button style ───────────────────────────────────────────
        if (!currentTour.isActive()) {
            btnBook.setText("Currently Unavailable");
            btnBook.setStyle("-fx-background-color: #D1D5DB; -fx-text-fill: #9CA3AF;" +
                    "-fx-font-weight: bold; -fx-font-size: 14; -fx-cursor: default;" +
                    "-fx-background-radius: 10; -fx-padding: 14 0 14 0;");
            btnBook.setDisable(true);
        }

        // ── Highlights grid ─────────────────────────────────────────────
        hlLocation.setText(currentTour.getLocation());
        hlDuration.setText(currentTour.getDuration()
                + (currentTour.getDuration() == 1 ? " day" : " days"));
        hlCategory.setText(currentTour.getCategoryName() != null
                ? currentTour.getCategoryName() : "—");
        hlStatus.setText(currentTour.isActive() ? "Available ✓" : "Unavailable ✗");
        hlStatus.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: "
                + (currentTour.isActive() ? "#22C55E;" : "#EF4444;"));

        // ── Guide ───────────────────────────────────────────────────────
        populateGuide();
    }

    // ── Hero image loader ────────────────────────────────────────────────

    private void loadHeroImage(String imagePath) {
        if (imagePath == null || imagePath.trim().isEmpty()) return;

        File f = new File(imagePath);
        if (!f.exists()) return;

        try {
            Image img = new Image(f.toURI().toString(), true); // background loading
            heroImage.setImage(img);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ── Guide section ─────────────────────────────────────────────────────

    private void populateGuide() {
        String name = currentTour.getGuideName();
        if (name == null || name.trim().isEmpty()) name = "Unknown Guide";
        lblGuideName.setText(name);

        // Bio — use guide bio if available, otherwise a friendly default
        String bio = getGuideBio();
        lblGuideBio.setText(bio);

        // Guide photo
        String guidePhotoPath = getGuideImagePath();
        if (guidePhotoPath != null && !guidePhotoPath.trim().isEmpty()) {
            File f = new File(guidePhotoPath);
            if (f.exists()) {
                try {
                    Image img = new Image(f.toURI().toString(), true);
                    guidePhoto.setImage(img);

                    // Clip photo to circle
                    Circle clip = new Circle(36, 36, 36);
                    guidePhoto.setClip(clip);
                    guidePhoto.setVisible(true);

                    // Hide the fallback circle + initial
                    guideFallbackCircle.setVisible(false);
                    guideInitial.setVisible(false);
                    return;
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }

        // Fallback: show coloured circle with first letter
        String initial = name.trim().isEmpty() ? "?" :
                String.valueOf(name.trim().charAt(0)).toUpperCase();
        guideInitial.setText(initial);
        guidePhoto.setVisible(false);
        guideFallbackCircle.setVisible(true);
        guideInitial.setVisible(true);
    }

    private String getGuideImagePath() {
        return currentTour.getGuide() != null ? currentTour.getGuide().getImagePath() : null;
    }

    /**
     * Returns the guide's biography text.
     * Replace with the real getter if your entity has one.
     */
    private String getGuideBio() {
        // ── ADAPT THIS ──────────────────────────────────────────────────
        // return currentTour.getGuide() != null ? currentTour.getGuide().getBio() : null;
        // ────────────────────────────────────────────────────────────────
        return currentTour.getGuideName() + " is a certified local guide "
                + "with extensive knowledge of the region's culture, history, "
                + "and hidden gems. They are dedicated to making your adventure "
                + "unforgettable.";
    }

    // ── Navigation ───────────────────────────────────────────────────────

    @FXML
    private void goBack() {
        try {
            // INTEGRATION FIX: Navigate back to the Landing Page instead of Tour List
            Node content = FXMLLoader.load(
                    getClass().getResource("/tn/esprit/views/Clientlanding.fxml"));
            swapCenter(content);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ── Booking Flow ───────────────────────────────────────────────────────

    @FXML
    private void handleShowBookingForm() {
        if (currentTour == null) return;
        try {
            // Set the tour in the booking controller
            ClientBookingController.setTour(currentTour);

            // Load the Stripe booking view
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/tn/esprit/views/ClientCheckout.fxml"));
            Node content = loader.load();

            swapCenter(content);
        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Could not load booking page: " + e.getMessage()).showAndWait();
        }
    }

    @FXML
    private void handleCloseBookingForm() {
        bookingOverlay.setVisible(false);
    }

    private void updateBookingTotal() {
        if (currentTour == null || spinBookPeople.getValue() == null) return;
        double total = currentTour.getPrice() * spinBookPeople.getValue();
        lblBookingTotal.setText(String.format("%.0f TND", total));
    }

    @FXML
    private void handleSubmitBooking() {
        String name = tfBookName.getText().trim();
        String email = tfBookEmail.getText().trim();
        String phone = tfBookPhone.getText().trim();
        int people = spinBookPeople.getValue();

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Please fill in all fields.", ButtonType.OK).showAndWait();
            return;
        }

        double total = currentTour.getPrice() * people;
        int guideId = currentTour.getGuide().getId();

        try {
            bookingService.createBooking(guideId, currentTour.getId(), null, name, email, phone, people, total);
            handleCloseBookingForm();
            Alert alert = new Alert(Alert.AlertType.INFORMATION, "Your booking was successfully submitted! The guide will review it shortly.", ButtonType.OK);
            alert.setHeaderText("Booking Confirmed");
            alert.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Failed to create booking: " + e.getMessage(), ButtonType.OK).showAndWait();
        }
    }

    private void swapCenter(Node content) {
        Node root = lblTitle.getScene().getRoot();
        if (root instanceof BorderPane) {
            BorderPane bp = (BorderPane) root;
            bp.setCenter(content);
        }
    }
}