package tn.esprit.controllers;

import tn.esprit.entities.Tour;
import tn.esprit.entities.TourCategory;
import tn.esprit.entities.Transport;
import tn.esprit.entities.Recommendation;
import tn.esprit.services.TourService;
import tn.esprit.services.TransportService;
import tn.esprit.services.RecommendationService;
import tn.esprit.utils.DatabaseConnection;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;

import java.io.File;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

public class ClientLandingController {

    @FXML private Label     heroStatTours;
    @FXML private Label     heroStatTransports;
    @FXML private Label     heroStatGuides;
    @FXML private Label     heroStatCategories;
    @FXML private FlowPane  featuredToursPane;
    @FXML private FlowPane  trendingToursPane;
    @FXML private FlowPane  mostBookedToursPane;
    @FXML private VBox      trendingToursSection;
    @FXML private VBox      mostBookedToursSection;
    @FXML private HBox      aiInsightBanner;
    @FXML private Label     lblAiInsightText;

    @FXML private HBox      categoryChips;
    @FXML private TextField tfHeroSearch;
    @FXML private TextField tfNavSearch;
    @FXML private ImageView heroImage;
    @FXML private StackPane heroPane;
    @FXML private Label     featuredToursTitle;

    @FXML private FlowPane  featuredTransportsPane;
    @FXML private FlowPane  topRecommendationsPane;

    private final TourService tourService = new TourService();
    private final TransportService transportService = new TransportService();
    private final RecommendationService recommendationService = new RecommendationService();
    private String selectedCategory = null;

    @FXML
    public void initialize() {

        if (heroImage != null && heroPane != null) {
            Platform.runLater(() -> {
                heroImage.fitWidthProperty().bind(heroPane.widthProperty());
                heroImage.fitHeightProperty().bind(heroPane.heightProperty());
                heroPane.widthProperty().addListener((o, ov, nv) ->
                        heroImage.setFitWidth(nv.doubleValue()));
                heroPane.heightProperty().addListener((o, ov, nv) ->
                        heroImage.setFitHeight(nv.doubleValue()));
            });
        }
        loadHeroStats();
        loadCategoryChips();
        loadFeaturedTours(null, null);
        loadAITours();
        loadFeaturedTransports();
        loadTopRecommendations();
    }

    // ── STATS ──────────────────────────────────────────────────────────────

    private void loadHeroStats() {
        try (Statement st = DatabaseConnection.getInstance().getConnection().createStatement()) {
            ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM tour WHERE is_active=1");
            if (rs.next()) heroStatTours.setText(rs.getInt(1) + "+");

            rs = st.executeQuery("SELECT COUNT(*) FROM transport WHERE status='actif'");
            if (rs.next()) heroStatTransports.setText(rs.getInt(1) + "+");

            rs = st.executeQuery("SELECT COUNT(*) FROM guide");
            if (rs.next()) heroStatGuides.setText(rs.getInt(1) + "+");

            rs = st.executeQuery("SELECT COUNT(*) FROM tour_category");
            if (rs.next()) heroStatCategories.setText(String.valueOf(rs.getInt(1)));
        } catch (Exception e) {
            heroStatTours.setText("—");
            heroStatTransports.setText("—");
            heroStatGuides.setText("—");
            heroStatCategories.setText("—");
        }
    }

    // ── CATEGORY CHIPS ─────────────────────────────────────────────────────

    private void loadCategoryChips() {
        categoryChips.getChildren().clear();

        Button allChip = makeChip("All Tours", true);
        allChip.setOnAction(e -> {
            selectedCategory = null;
            refreshChips(allChip);
            tfHeroSearch.clear();
            loadFeaturedTours(null, null);
        });
        categoryChips.getChildren().add(allChip);

        try {
            List<TourCategory> cats = tourService.findAllCategories();
            for (TourCategory cat : cats) {
                Button chip = makeChip(cat.getName(), false);
                chip.setOnAction(e -> {
                    selectedCategory = cat.getName();
                    refreshChips(chip);
                    tfHeroSearch.clear();
                    loadFeaturedTours(cat.getName(), null);
                });
                categoryChips.getChildren().add(chip);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private Button makeChip(String text, boolean active) {
        Button btn = new Button(text);
        btn.setStyle(active
                ? "-fx-background-color: #5B23FF; -fx-text-fill: white;" +
                "-fx-background-radius: 20; -fx-padding: 8 18 8 18;" +
                "-fx-font-size: 12; -fx-cursor: hand; -fx-font-weight: bold;"
                : "-fx-background-color: white; -fx-text-fill: #444;" +
                "-fx-background-radius: 20; -fx-border-color: #E0DDD6;" +
                "-fx-border-radius: 20; -fx-border-width: 1;" +
                "-fx-padding: 8 18 8 18; -fx-font-size: 12; -fx-cursor: hand;");
        return btn;
    }

    private void refreshChips(Button active) {
        for (Node n : categoryChips.getChildren()) {
            if (n instanceof Button) {
                Button b = (Button) n;
                boolean isActive = b == active;
                b.setStyle(isActive
                        ? "-fx-background-color: #5B23FF; -fx-text-fill: white;" +
                        "-fx-background-radius: 20; -fx-padding: 8 18 8 18;" +
                        "-fx-font-size: 12; -fx-cursor: hand; -fx-font-weight: bold;"
                        : "-fx-background-color: white; -fx-text-fill: #444;" +
                        "-fx-background-radius: 20; -fx-border-color: #E0DDD6;" +
                        "-fx-border-radius: 20; -fx-border-width: 1;" +
                        "-fx-padding: 8 18 8 18; -fx-font-size: 12; -fx-cursor: hand;");
            }
        }
    }

    // ── SEARCH (inline — no navigation) ────────────────────────────────────

    @FXML
    private void handleHeroSearch() {
        String query = tfHeroSearch.getText().trim();
        if (!query.trim().isEmpty()) {
            selectedCategory = null;
            resetChipsToAll();
        }
        loadFeaturedTours(null, query.trim().isEmpty() ? null : query);
    }

    private void resetChipsToAll() {
        if (!categoryChips.getChildren().isEmpty()) {
            Node first = categoryChips.getChildren().get(0);
            if (first instanceof Button) refreshChips((Button) first);
        }
    }

    // ── FEATURED TOURS ─────────────────────────────────────────────────────

    private void loadFeaturedTours(String categoryFilter, String searchQuery) {
        featuredToursPane.getChildren().clear();

        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            featuredToursTitle.setText("Results for \"" + searchQuery + "\"");
        } else if (categoryFilter != null) {
            featuredToursTitle.setText(categoryFilter + " Tours");
        } else {
            featuredToursTitle.setText("Featured Tours");
        }

        try {
            List<Tour> tours = tourService.findAll();
            int count = 0;
            String queryLower = (searchQuery != null) ? searchQuery.toLowerCase() : null;

            for (Tour tour : tours) {
                if (!tour.isActive()) continue;

                if (categoryFilter != null && !tour.getCategoryName().equals(categoryFilter)) continue;

                if (queryLower != null) {
                    boolean titleMatch    = tour.getTitle().toLowerCase().contains(queryLower);
                    boolean locationMatch = tour.getLocation().toLowerCase().contains(queryLower);
                    if (!titleMatch && !locationMatch) continue;
                }

                featuredToursPane.getChildren().add(makeTourCard(tour));
                if (++count >= 6) break;
            }

            if (count == 0) {
                Label empty = new Label(searchQuery != null
                        ? "No tours found for \"" + searchQuery + "\"."
                        : "No tours found for this category.");
                empty.setStyle("-fx-text-fill: #aaa; -fx-font-size: 13;");
                featuredToursPane.getChildren().add(empty);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ── AI TOURS (TRENDING & MOST BOOKED) ──────────────────────────────────

    private void loadAITours() {
        try {
            List<Tour> trending = tourService.getTrendingTours(3);
            if (trending != null && !trending.isEmpty()) {
                trendingToursSection.setVisible(true);
                trendingToursSection.setManaged(true);
                trendingToursPane.getChildren().clear();
                for (Tour t : trending) {
                    trendingToursPane.getChildren().add(makeTourCard(t));
                }

                Tour topTrending = trending.get(0);
                aiInsightBanner.setVisible(true);
                aiInsightBanner.setManaged(true);
                lblAiInsightText.setText("\"" + topTrending.getTitle() + "\" is currently trending!");
            }

            List<Tour> mostBooked = tourService.getMostBookedTours(3);
            if (mostBooked != null && !mostBooked.isEmpty()) {
                mostBookedToursSection.setVisible(true);
                mostBookedToursSection.setManaged(true);
                mostBookedToursPane.getChildren().clear();
                for (Tour t : mostBooked) {
                    mostBookedToursPane.getChildren().add(makeTourCard(t));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ── FEATURED TRANSPORTS ────────────────────────────────────────────────

    private void loadFeaturedTransports() {
        featuredTransportsPane.getChildren().clear();
        try {
            List<Transport> transports = transportService.searchClient(null, null, null, null, null);
            int count = 0;
            for (Transport t : transports) {
                featuredTransportsPane.getChildren().add(makeTransportCard(t));
                if (++count >= 4) break;
            }
            if (count == 0) {
                Label empty = new Label("No transports available yet.");
                empty.setStyle("-fx-text-fill: #aaa; -fx-font-size: 13;");
                featuredTransportsPane.getChildren().add(empty);
            }
        } catch (Exception e) {
            e.printStackTrace();
            Label err = new Label("Could not load transports.");
            err.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 13;");
            featuredTransportsPane.getChildren().add(err);
        }
    }

    // ── TOP RECOMMENDATIONS ────────────────────────────────────────────────

    private void loadTopRecommendations() {
        topRecommendationsPane.getChildren().clear();
        try {
            List<Recommendation> recs = recommendationService.getAll();
            int count = 0;
            for (Recommendation r : recs) {
                topRecommendationsPane.getChildren().add(makeRecommendationCard(r));
                if (++count >= 4) break;
            }
            if (count == 0) {
                Label empty = new Label("No recommendations available yet.");
                empty.setStyle("-fx-text-fill: #aaa; -fx-font-size: 13;");
                topRecommendationsPane.getChildren().add(empty);
            }
        } catch (Exception e) {
            e.printStackTrace();
            Label err = new Label("Could not load recommendations.");
            err.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 13;");
            topRecommendationsPane.getChildren().add(err);
        }
    }

    // ── TOUR CARD ──────────────────────────────────────────────────────────

    private VBox makeTourCard(Tour tour) {
        VBox card = new VBox(0);
        card.setPrefWidth(300);
        card.setStyle("-fx-background-color: white;" +
                "-fx-background-radius: 14;" +
                "-fx-border-color: #E8E4DC;" +
                "-fx-border-radius: 14;" +
                "-fx-border-width: 1;" +
                "-fx-cursor: hand;");

        StackPane imageArea = new StackPane();
        imageArea.setPrefHeight(180);
        imageArea.setStyle("-fx-background-color: #E8E4DC;" +
                "-fx-background-radius: 14 14 0 0;");

        if (tour.getImagePath() != null && !tour.getImagePath().trim().isEmpty()) {
            File f = new File(tour.getImagePath());
            if (f.exists()) {
                ImageView iv = new ImageView(new Image(f.toURI().toString()));
                iv.setFitWidth(300); iv.setFitHeight(180);
                iv.setPreserveRatio(false);
                Rectangle clip = new Rectangle(300, 180);
                clip.setArcWidth(14); clip.setArcHeight(14);
                iv.setClip(clip);
                imageArea.getChildren().add(iv);
            }
        }

        Label badge = new Label(tour.getCategoryName());
        badge.setStyle("-fx-background-color: rgba(91,35,255,0.85);" +
                "-fx-text-fill: white; -fx-font-size: 10;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 6;" +
                "-fx-padding: 4 10 4 10;");
        StackPane.setAlignment(badge, javafx.geometry.Pos.TOP_LEFT);
        StackPane.setMargin(badge, new javafx.geometry.Insets(12, 0, 0, 12));
        imageArea.getChildren().add(badge);

        if (tour.getImagePath() == null || tour.getImagePath().trim().isEmpty()) {
            Label noImg = new Label("📷");
            noImg.setStyle("-fx-font-size: 32; -fx-text-fill: #ccc;");
            imageArea.getChildren().add(0, noImg);
        }

        VBox content = new VBox(8);
        content.setStyle("-fx-padding: 16 16 18 16;");

        Label title = new Label(tour.getTitle());
        title.setStyle("-fx-font-size: 15; -fx-font-weight: bold;" +
                "-fx-font-family: Georgia; -fx-text-fill: #0D0D1A;");
        title.setWrapText(true);

        HBox meta = new HBox(16);
        meta.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label location = new Label("📍 " + tour.getLocation());
        location.setStyle("-fx-font-size: 12; -fx-text-fill: #888;");

        Label duration = new Label("🕐 " + tour.getDuration() + " day" + (tour.getDuration() > 1 ? "s" : ""));
        duration.setStyle("-fx-font-size: 12; -fx-text-fill: #888;");
        meta.getChildren().addAll(location, duration);

        Label guide = new Label("👤 " + tour.getGuideName());
        guide.setStyle("-fx-font-size: 11; -fx-text-fill: #aaa;");

        HBox priceRow = new HBox();
        priceRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        priceRow.setStyle("-fx-padding: 4 0 0 0;");

        Label price = new Label(String.format("%.0f TND", tour.getPrice()));
        price.setStyle("-fx-font-size: 18; -fx-font-weight: bold;" +
                "-fx-font-family: Georgia; -fx-text-fill: #5B23FF;");

        Label perPerson = new Label(" / person");
        perPerson.setStyle("-fx-font-size: 11; -fx-text-fill: #aaa;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button bookBtn = new Button("View →");
        bookBtn.setStyle("-fx-background-color: #EDE8FF;" +
                "-fx-text-fill: #5B23FF; -fx-font-weight: bold;" +
                "-fx-font-size: 12; -fx-cursor: hand;" +
                "-fx-background-radius: 8; -fx-padding: 7 14 7 14;");
        bookBtn.setOnAction(e -> openTourDetail(tour));

        priceRow.getChildren().addAll(price, perPerson, spacer, bookBtn);
        content.getChildren().addAll(title, meta, guide, priceRow);
        card.getChildren().addAll(imageArea, content);

        card.setOnMouseEntered(e -> card.setStyle(card.getStyle() +
                "-fx-effect: dropshadow(gaussian,rgba(91,35,255,0.15),12,0,0,4);"));
        card.setOnMouseExited(e -> card.setStyle(
                "-fx-background-color: white; -fx-background-radius: 14;" +
                        "-fx-border-color: #E8E4DC; -fx-border-radius: 14;" +
                        "-fx-border-width: 1; -fx-cursor: hand;"));

        return card;
    }

    // ── TRANSPORT CARD ─────────────────────────────────────────────────────

    private VBox makeTransportCard(Transport t) {
        VBox card = new VBox(0);
        card.setPrefWidth(300);
        card.setStyle("-fx-background-color: white;" +
                "-fx-background-radius: 14;" +
                "-fx-border-color: #E8E4DC;" +
                "-fx-border-radius: 14;" +
                "-fx-border-width: 1;" +
                "-fx-cursor: hand;");

        StackPane imageArea = new StackPane();
        imageArea.setPrefHeight(180);
        imageArea.setStyle("-fx-background-color: #E8E4DC;" +
                "-fx-background-radius: 14 14 0 0;");

        boolean hasImage = false;
        if (t.getImageUrl() != null && !t.getImageUrl().trim().isEmpty()) {
            File f = new File(t.getImageUrl());
            if (f.exists()) {
                ImageView iv = new ImageView(new Image(f.toURI().toString()));
                iv.setFitWidth(300); iv.setFitHeight(180);
                iv.setPreserveRatio(false);
                Rectangle clip = new Rectangle(300, 180);
                clip.setArcWidth(14); clip.setArcHeight(14);
                iv.setClip(clip);
                imageArea.getChildren().add(iv);
                hasImage = true;
            }
        }

        if (!hasImage) {
            Label placeholder = new Label(t.getTypeIcon());
            placeholder.setStyle("-fx-font-size: 48; -fx-text-fill: #ccc;");
            imageArea.getChildren().add(placeholder);
        }

        Label typeBadge = new Label(t.getTypeIcon() + " " + t.getTypeLabel());
        typeBadge.setStyle("-fx-background-color: rgba(15,118,110,0.85);" +
                "-fx-text-fill: white; -fx-font-size: 10;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 6;" +
                "-fx-padding: 4 10 4 10;");
        StackPane.setAlignment(typeBadge, javafx.geometry.Pos.TOP_LEFT);
        StackPane.setMargin(typeBadge, new javafx.geometry.Insets(12, 0, 0, 12));
        imageArea.getChildren().add(typeBadge);

        VBox content = new VBox(8);
        content.setStyle("-fx-padding: 16 16 18 16;");

        Label company = new Label(t.getCompanyName());
        company.setStyle("-fx-font-size: 15; -fx-font-weight: bold;" +
                "-fx-font-family: Georgia; -fx-text-fill: #0D0D1A;");
        company.setWrapText(true);

        Label route = new Label(t.getDepartureCity() + "  →  " + t.getArrivalCity());
        route.setStyle("-fx-font-size: 13; -fx-text-fill: #555;");
        route.setWrapText(true);

        HBox metaRow = new HBox(16);
        metaRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label duration = new Label("🕐 " + t.getDurationFormatted());
        duration.setStyle("-fx-font-size: 12; -fx-text-fill: #888;");

        Label seats = new Label("💺 " + t.getAvailableSeats() + " seats");
        seats.setStyle("-fx-font-size: 12; -fx-text-fill: #888;");
        metaRow.getChildren().addAll(duration, seats);

        HBox priceRow = new HBox();
        priceRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        priceRow.setStyle("-fx-padding: 4 0 0 0;");

        Label price = new Label(String.format("%.0f TND", t.getPrice()));
        price.setStyle("-fx-font-size: 18; -fx-font-weight: bold;" +
                "-fx-font-family: Georgia; -fx-text-fill: #0f766e;");

        Label perSeat = new Label(" / seat");
        perSeat.setStyle("-fx-font-size: 11; -fx-text-fill: #aaa;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button viewBtn = new Button("View →");
        viewBtn.setStyle("-fx-background-color: #E6F7F5;" +
                "-fx-text-fill: #0f766e; -fx-font-weight: bold;" +
                "-fx-font-size: 12; -fx-cursor: hand;" +
                "-fx-background-radius: 8; -fx-padding: 7 14 7 14;");
        viewBtn.setOnAction(e -> goToTransports());

        priceRow.getChildren().addAll(price, perSeat, spacer, viewBtn);
        content.getChildren().addAll(company, route, metaRow, priceRow);
        card.getChildren().addAll(imageArea, content);

        card.setOnMouseEntered(e -> card.setStyle(card.getStyle() +
                "-fx-effect: dropshadow(gaussian,rgba(15,118,110,0.15),12,0,0,4);"));
        card.setOnMouseExited(e -> card.setStyle(
                "-fx-background-color: white; -fx-background-radius: 14;" +
                        "-fx-border-color: #E8E4DC; -fx-border-radius: 14;" +
                        "-fx-border-width: 1; -fx-cursor: hand;"));

        return card;
    }

    // ── RECOMMENDATION CARD ────────────────────────────────────────────────

    private VBox makeRecommendationCard(Recommendation r) {
        VBox card = new VBox(0);
        card.setPrefWidth(300);
        card.setStyle("-fx-background-color: white;" +
                "-fx-background-radius: 14;" +
                "-fx-border-color: #E8E4DC;" +
                "-fx-border-radius: 14;" +
                "-fx-border-width: 1;" +
                "-fx-cursor: hand;");

        HBox headerBar = new HBox();
        headerBar.setPrefHeight(80);
        headerBar.setStyle("-fx-background-color: linear-gradient(to right, #5B23FF, #9D4EDD);" +
                "-fx-background-radius: 14 14 0 0;");
        headerBar.setAlignment(javafx.geometry.Pos.CENTER);

        VBox headerContent = new VBox(4);
        headerContent.setAlignment(javafx.geometry.Pos.CENTER);

        Label destName = new Label(r.getDestination().getName());
        destName.setStyle("-fx-text-fill: white; -fx-font-size: 18; -fx-font-weight: bold; -fx-font-family: Georgia;");

        Label destCountry = new Label(r.getDestination().getCountry());
        destCountry.setStyle("-fx-text-fill: rgba(255,255,255,0.75); -fx-font-size: 12;");

        headerContent.getChildren().addAll(destName, destCountry);
        headerBar.getChildren().add(headerContent);

        Label scoreBadge = new Label("★ " + String.format("%.0f", r.getScore()));
        scoreBadge.setStyle("-fx-background-color: rgba(255,255,255,0.2);" +
                "-fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: bold;" +
                "-fx-background-radius: 20; -fx-padding: 4 12 4 12;");
        HBox.setMargin(scoreBadge, new javafx.geometry.Insets(12, 12, 0, 0));
        headerBar.getChildren().add(scoreBadge);
        HBox.setHgrow(scoreBadge, Priority.ALWAYS);

        VBox content = new VBox(10);
        content.setStyle("-fx-padding: 16 16 18 16;");

        Label reasonLabel = new Label(r.getReason());
        reasonLabel.setStyle("-fx-font-size: 13; -fx-text-fill: #555;");
        reasonLabel.setWrapText(true);
        reasonLabel.setPrefHeight(50);

        Button viewBtn = new Button("Discover →");
        viewBtn.setStyle("-fx-background-color: #EDE8FF;" +
                "-fx-text-fill: #5B23FF; -fx-font-weight: bold;" +
                "-fx-font-size: 12; -fx-cursor: hand;" +
                "-fx-background-radius: 8; -fx-padding: 7 14 7 14;");
        viewBtn.setMaxWidth(Double.MAX_VALUE);
        viewBtn.setOnAction(e -> goToRecommendations());

        content.getChildren().addAll(reasonLabel, viewBtn);
        card.getChildren().addAll(headerBar, content);

        card.setOnMouseEntered(e -> card.setStyle(card.getStyle() +
                "-fx-effect: dropshadow(gaussian,rgba(91,35,255,0.15),12,0,0,4);"));
        card.setOnMouseExited(e -> card.setStyle(
                "-fx-background-color: white; -fx-background-radius: 14;" +
                        "-fx-border-color: #E8E4DC; -fx-border-radius: 14;" +
                        "-fx-border-width: 1; -fx-cursor: hand;"));

        return card;
    }

    // ── NAVIGATION ─────────────────────────────────────────────────────────

    @FXML
    private void goToTourList() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/tn/esprit/views/ClientTourList.fxml"));
            Node content = loader.load();
            swapCenter(content);
        } catch (Exception e) { e.printStackTrace(); }
    }

    @FXML
    private void goToTransports() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/tn/esprit/TransportClientList.fxml"));
            Node content = loader.load();
            swapCenter(content);
        } catch (Exception e) { e.printStackTrace(); }
    }

    @FXML
    private void goToRecommendations() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/tn/esprit/recommendation_list.fxml"));
            Node content = loader.load();
            swapCenter(content);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void openTourDetail(Tour tour) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/tn/esprit/views/ClientTourDetail.fxml"));
            Node content = loader.load();

            tn.esprit.controllers.ClientTourDetailController controller = loader.getController();
            controller.setTour(tour);

            swapCenter(content);
        } catch (Exception e) { e.printStackTrace(); }
    }

    @FXML
    private void goToMyBookings() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/tn/esprit/views/ClientCheckout.fxml"));
            Node content = loader.load();
            swapCenter(content);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void swapCenter(Node content) {
        Node cur = heroStatTours.getParent();
        while (cur != null && !(cur instanceof BorderPane)) cur = cur.getParent();
        if (cur instanceof BorderPane) ((BorderPane) cur).setCenter(content);
    }
}