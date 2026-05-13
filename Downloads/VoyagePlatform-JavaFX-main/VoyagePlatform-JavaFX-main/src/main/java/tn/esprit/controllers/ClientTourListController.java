package tn.esprit.controllers;



import tn.esprit.entities.Tour;
import tn.esprit.entities.TourCategory;
import tn.esprit.services.TourService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import javafx.geometry.Insets;
import javafx.geometry.Pos;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class ClientTourListController {

    @FXML private FlowPane  toursPane;
    @FXML private Label     lblResultCount;
    @FXML private TextField tfMinPrice;
    @FXML private TextField tfMaxPrice;
    @FXML private CheckBox  chkActiveOnly;
    @FXML private ComboBox<String> cbSort;
    @FXML private VBox      categoryFilters;
    @FXML private VBox      durationFilters;
    @FXML private StackPane heroPane;
    @FXML private ImageView heroImage;

    private final TourService tourService = new TourService();
    private List<Tour>        allTours    = new ArrayList<>();
    private List<CheckBox>    catCheckBoxes = new ArrayList<>();
    private List<CheckBox>    durCheckBoxes = new ArrayList<>();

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
        loadAllTours();
        setupCategoryFilters();
        setupDurationFilters();
        setupSort();
        renderTours(allTours);
    }

    public void setInitialSearch(String query) {
        if (query != null && !query.trim().isEmpty()) {
            String q = query.toLowerCase();
            List<Tour> filtered = allTours.stream().filter(t ->
                    t.isActive() && (
                            t.getTitle().toLowerCase().contains(q) ||
                                    t.getLocation().toLowerCase().contains(q) ||
                                    t.getGuideName().toLowerCase().contains(q)
                    )
            ).collect(Collectors.toList());
            renderTours(filtered);
        }
    }

    // ── DATA ───────────────────────────────────────────────────────────────

    private void loadAllTours() {
        try { allTours = tourService.findAll(); }
        catch (Exception e) { allTours = new ArrayList<>(); }
    }

    // ── FILTERS SETUP ──────────────────────────────────────────────────────

    private void setupCategoryFilters() {
        categoryFilters.getChildren().clear();
        catCheckBoxes.clear();
        try {
            for (TourCategory cat : tourService.findAllCategories()) {
                CheckBox cb = new CheckBox(cat.getName());
                cb.setStyle("-fx-font-size: 12; -fx-text-fill: #444;");
                cb.setOnAction(e -> applyFilters());
                catCheckBoxes.add(cb);
                categoryFilters.getChildren().add(cb);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void setupDurationFilters() {
        durationFilters.getChildren().clear();
        durCheckBoxes.clear();
        String[][] ranges = {{"1 day","1","1"},{"2–3 days","2","3"},
                {"4–7 days","4","7"},{"7+ days","8","999"}};
        for (String[] r : ranges) {
            CheckBox cb = new CheckBox(r[0]);
            cb.setUserData(new int[]{Integer.parseInt(r[1]), Integer.parseInt(r[2])});
            cb.setStyle("-fx-font-size: 12; -fx-text-fill: #444;");
            cb.setOnAction(e -> applyFilters());
            durCheckBoxes.add(cb);
            durationFilters.getChildren().add(cb);
        }
        chkActiveOnly.setOnAction(e -> applyFilters());
    }

    private void setupSort() {
        cbSort.setItems(FXCollections.observableArrayList(
                "Recommended","Price: Low to High","Price: High to Low",
                "Duration: Short first","Name A–Z"));
        cbSort.setValue("Recommended");
        cbSort.setOnAction(e -> applyFilters());
    }

    // ── APPLY FILTERS ──────────────────────────────────────────────────────

    @FXML
    public void applyFilters() {
        double minPrice  = parseDouble(tfMinPrice.getText(), 0);
        double maxPrice  = parseDouble(tfMaxPrice.getText(), Double.MAX_VALUE);
        boolean activeOnly = chkActiveOnly.isSelected();

        List<String> selectedCats = catCheckBoxes.stream()
                .filter(CheckBox::isSelected).map(CheckBox::getText)
                .collect(Collectors.toList());

        List<int[]> selectedDurs = durCheckBoxes.stream()
                .filter(CheckBox::isSelected)
                .map(cb -> (int[]) cb.getUserData())
                .collect(Collectors.toList());

        List<Tour> filtered = allTours.stream().filter(t -> {
            if (activeOnly && !t.isActive()) return false;
            if (t.getPrice() < minPrice || t.getPrice() > maxPrice) return false;
            if (!selectedCats.isEmpty() && !selectedCats.contains(t.getCategoryName())) return false;
            if (!selectedDurs.isEmpty()) {
                boolean inRange = selectedDurs.stream()
                        .anyMatch(r -> t.getDuration() >= r[0] && t.getDuration() <= r[1]);
                if (!inRange) return false;
            }
            return true;
        }).collect(Collectors.toList());

        String sort = cbSort.getValue();
        if ("Price: Low to High".equals(sort))
            filtered.sort(Comparator.comparingDouble(Tour::getPrice));
        else if ("Price: High to Low".equals(sort))
            filtered.sort(Comparator.comparingDouble(Tour::getPrice).reversed());
        else if ("Duration: Short first".equals(sort))
            filtered.sort(Comparator.comparingInt(Tour::getDuration));
        else if ("Name A–Z".equals(sort))
            filtered.sort(Comparator.comparing(Tour::getTitle));

        renderTours(filtered);
    }

    @FXML
    public void resetFilters() {
        tfMinPrice.clear(); tfMaxPrice.clear();
        chkActiveOnly.setSelected(true);
        catCheckBoxes.forEach(cb -> cb.setSelected(false));
        durCheckBoxes.forEach(cb -> cb.setSelected(false));
        cbSort.setValue("Recommended");
        renderTours(allTours.stream().filter(Tour::isActive).collect(Collectors.toList()));
    }

    // ── RENDER CARDS ───────────────────────────────────────────────────────

    private void renderTours(List<Tour> tours) {
        toursPane.getChildren().clear();
        lblResultCount.setText(tours.size() + " tour" + (tours.size() != 1 ? "s" : "") + " found");

        if (tours.isEmpty()) {
            VBox empty = new VBox(12);
            empty.setAlignment(Pos.CENTER);
            empty.setPrefWidth(500);
            empty.setStyle("-fx-padding: 60 0 60 0;");
            Label icon = new Label("🔍");
            icon.setStyle("-fx-font-size: 36;");
            Label msg = new Label("No tours match your filters.");
            msg.setStyle("-fx-font-size: 14; -fx-text-fill: #aaa;");
            empty.getChildren().addAll(icon, msg);
            toursPane.getChildren().add(empty);
            return;
        }

        for (Tour tour : tours) {
            toursPane.getChildren().add(makeTourCard(tour));
        }
    }

    // ── TOUR CARD ──────────────────────────────────────────────────────────

    private VBox makeTourCard(Tour tour) {
        VBox card = new VBox(0);
        card.setPrefWidth(340);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 14;" +
                "-fx-border-color: #E8E4DC; -fx-border-radius: 14;" +
                "-fx-border-width: 1; -fx-cursor: hand;");

        // ── Image area ────────────────────────────────────────────────────
        StackPane imageArea = new StackPane();
        imageArea.setPrefHeight(200);
        imageArea.setStyle("-fx-background-color: #EEEBE5; -fx-background-radius: 14 14 0 0;");

        if (tour.getImagePath() != null && !tour.getImagePath().trim().isEmpty()) {
            File f = new File(tour.getImagePath());
            if (f.exists()) {
                ImageView iv = new ImageView(new Image(f.toURI().toString()));
                iv.setFitWidth(340); iv.setFitHeight(200);
                iv.setPreserveRatio(false);
                Rectangle clip = new Rectangle(340, 200);
                clip.setArcWidth(14); clip.setArcHeight(14);
                iv.setClip(clip);
                imageArea.getChildren().add(iv);
            }
        } else {
            Label noImg = new Label("🌍");
            noImg.setStyle("-fx-font-size: 40; -fx-text-fill: #ccc;");
            imageArea.getChildren().add(noImg);
        }

        HBox badges = new HBox(6);
        badges.setStyle("-fx-padding: 12;");
        Label catBadge = new Label(tour.getCategoryName());
        catBadge.setStyle("-fx-background-color: rgba(91,35,255,0.85);" +
                "-fx-text-fill: white; -fx-font-size: 10;" +
                "-fx-font-weight: bold; -fx-background-radius: 6;" +
                "-fx-padding: 4 10 4 10;");
        badges.getChildren().add(catBadge);

        if (!tour.isActive()) {
            Label inactiveBadge = new Label("Unavailable");
            inactiveBadge.setStyle("-fx-background-color: rgba(0,0,0,0.5);" +
                    "-fx-text-fill: white; -fx-font-size: 10;" +
                    "-fx-background-radius: 6; -fx-padding: 4 10 4 10;");
            badges.getChildren().add(inactiveBadge);
        }
        StackPane.setAlignment(badges, Pos.TOP_LEFT);
        imageArea.getChildren().add(badges);

        // ── Content ────────────────────────────────────────────────────────
        VBox content = new VBox(8);
        content.setStyle("-fx-padding: 16 18 20 18;");

        Label title = new Label(tour.getTitle());
        title.setStyle("-fx-font-size: 15; -fx-font-weight: bold;" +
                "-fx-font-family: Georgia; -fx-text-fill: #0D0D1A;");
        title.setWrapText(true);

        HBox meta = new HBox(16);
        meta.setAlignment(Pos.CENTER_LEFT);
        Label loc = new Label("📍 " + tour.getLocation());
        loc.setStyle("-fx-font-size: 12; -fx-text-fill: #666;");
        Label dur = new Label("🕐 " + tour.getDuration() + (tour.getDuration() == 1 ? " day" : " days"));
        dur.setStyle("-fx-font-size: 12; -fx-text-fill: #666;");
        meta.getChildren().addAll(loc, dur);

        Label guideLabel = new Label("By " + tour.getGuideName());
        guideLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #aaa;");

        String desc = tour.getDescription();
        if (desc != null && desc.length() > 80) desc = desc.substring(0, 80) + "…";
        Label descLabel = new Label(desc);
        descLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #777;");
        descLabel.setWrapText(true);

        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: #F0EDE8; -fx-padding: 4 0 4 0;");

        HBox priceRow = new HBox(0);
        priceRow.setAlignment(Pos.CENTER_LEFT);
        priceRow.setStyle("-fx-padding: 8 0 0 0;");

        VBox priceBox = new VBox(1);
        Label perPerson = new Label("from");
        perPerson.setStyle("-fx-font-size: 10; -fx-text-fill: #aaa;");
        Label price = new Label(String.format("%.0f TND", tour.getPrice()));
        price.setStyle("-fx-font-size: 20; -fx-font-weight: bold;" +
                "-fx-font-family: Georgia; -fx-text-fill: #5B23FF;");
        priceBox.getChildren().addAll(perPerson, price);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btn = new Button(tour.isActive() ? "View Details" : "View Details");
        btn.setStyle(tour.isActive()
                ? "-fx-background-color: #5B23FF; -fx-text-fill: white;" +
                "-fx-font-weight: bold; -fx-font-size: 12; -fx-cursor: hand;" +
                "-fx-background-radius: 8; -fx-padding: 10 18 10 18;"
                : "-fx-background-color: #F0EDE8; -fx-text-fill: #999;" +
                "-fx-font-size: 12; -fx-cursor: hand;" +
                "-fx-background-radius: 8; -fx-padding: 10 18 10 18;");

        // ── "View Details" button click ────────────────────────────────────
        btn.setOnAction(e -> {
            e.consume();             // prevent card-level click from firing twice
            openTourDetail(tour);
        });

        priceRow.getChildren().addAll(priceBox, spacer, btn);
        content.getChildren().addAll(title, meta, guideLabel, descLabel, sep, priceRow);
        card.getChildren().addAll(imageArea, content);

        // ── Hover effect ──────────────────────────────────────────────────
        card.setOnMouseEntered(e -> card.setStyle(
                "-fx-background-color: white; -fx-background-radius: 14;" +
                        "-fx-border-color: #5B23FF; -fx-border-radius: 14;" +
                        "-fx-border-width: 1.5; -fx-cursor: hand;" +
                        "-fx-effect: dropshadow(gaussian,rgba(91,35,255,0.12),18,0,0,6);"));
        card.setOnMouseExited(e -> card.setStyle(
                "-fx-background-color: white; -fx-background-radius: 14;" +
                        "-fx-border-color: #E8E4DC; -fx-border-radius: 14;" +
                        "-fx-border-width: 1; -fx-cursor: hand;"));

        // ── Whole-card click (anywhere on the card) ───────────────────────
        card.setOnMouseClicked(e -> openTourDetail(tour));

        return card;
    }

    // ── OPEN DETAIL VIEW ───────────────────────────────────────────────────

    /**
     * Loads ClientTourDetail.fxml, passes the selected tour to its controller,
     * then swaps it into the parent BorderPane's center.
     */
    private void openTourDetail(Tour tour) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/tn/esprit/views/ClientTourDetail.fxml"));
            Node detailView = loader.load();

            ClientTourDetailController ctrl = loader.getController();
            ctrl.setTour(tour);

            swapCenter(detailView);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ── NAVIGATION ─────────────────────────────────────────────────────────

    @FXML
    private void goBack() {
        try {
            javafx.scene.Parent content = FXMLLoader.load(
                    getClass().getResource("/tn/esprit/views/ClientLanding.fxml"));
            lblResultCount.getScene().setRoot(content);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void swapCenter(Node content) {
        Node root = lblResultCount.getScene().getRoot();
        if (root instanceof BorderPane) {
            BorderPane bp = (BorderPane) root;
            bp.setCenter(content);
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private double parseDouble(String s, double fallback) {
        try { return Double.parseDouble(s.trim()); }
        catch (Exception e) { return fallback; }
    }
}
