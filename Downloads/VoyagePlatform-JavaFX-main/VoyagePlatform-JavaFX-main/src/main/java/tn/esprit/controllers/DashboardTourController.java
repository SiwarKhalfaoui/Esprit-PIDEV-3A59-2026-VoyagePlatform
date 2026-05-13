package tn.esprit.controllers;

import tn.esprit.entities.Guide;
import tn.esprit.entities.Tour;
import tn.esprit.entities.TourCategory;
import tn.esprit.services.TourService;
import tn.esprit.services.GuideService;
import tn.esprit.services.CategoryService;
import tn.esprit.utils.DatabaseConnection;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.web.WebView;

import java.sql.ResultSet;
import java.sql.Statement;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;


public class DashboardTourController {

    // ─── Constants ────────────────────────────────────────────────────────
    private static final String CHARTJS =
            "https://cdn.jsdelivr.net/npm/chart.js@4.4.0/dist/chart.umd.min.js";

    private static final String ALL_CATEGORIES = "All Categories";
    private static final String ALL_GUIDES      = "All Guides";
    private static final String ALL_STATUS      = "All Status";

    // ─── Stat labels ──────────────────────────────────────────────────────
    @FXML private Label lblTotalTours;
    @FXML private Label lblActiveTours;
    @FXML private Label lblTotalGuides;
    @FXML private Label lblAvgPrice;
    @FXML private Label lblToursTrend;
    @FXML private Label lblActivePct;
    @FXML private Label legendActive;
    @FXML private Label legendInactive;
    @FXML private Label lblRequestBadge;
    @FXML private Label lblTableCount;



    // ─── Chart WebViews ───────────────────────────────────────────────────
    @FXML private WebView chartCategories;
    @FXML private WebView chartActiveStatus;
    @FXML private WebView chartPriceRange;

    // ─── Search / Filter ──────────────────────────────────────────────────
    @FXML private TextField        searchKeyword;
    @FXML private ComboBox<String> searchCategory;
    @FXML private ComboBox<String> searchGuide;
    @FXML private ComboBox<String> searchStatus;
    @FXML private TextField        searchMinPrice;
    @FXML private TextField        searchMaxPrice;
    @FXML private TextField        searchMinDuration;
    @FXML private TextField        searchMaxDuration;
    @FXML private Label            searchResultsLabel;

    // ─── Table ────────────────────────────────────────────────────────────
    @FXML private TableView<Tour>            searchTable;
    @FXML private TableColumn<Tour, String>  colTitle;
    @FXML private TableColumn<Tour, String>  colLocation;
    @FXML private TableColumn<Tour, Double>  colPrice;
    @FXML private TableColumn<Tour, Integer> colDuration;
    @FXML private TableColumn<Tour, String>  colGuide;
    @FXML private TableColumn<Tour, String>  colCategory;
    @FXML private TableColumn<Tour, String>  colStatus;

    // ─── Services ─────────────────────────────────────────────────────────
    private final TourService     tourService     = new TourService();
    private final GuideService    guideService    = new GuideService();
    private final CategoryService categoryService = new CategoryService();

    /** Single-thread executor for all background DB tasks. */
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "dashboard-worker");
        t.setDaemon(true);
        return t;
    });

    // ─────────────────────────────────────────────────────────────────────
    //  INIT
    // ─────────────────────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        setupTable();
        populateFilters();
        refreshDashboard();
        setupLiveSearch();
    }

    /** Wire up live filtering — any change in keyword or dropdowns triggers runSearch(). */
    private void setupLiveSearch() {
        searchKeyword.textProperty().addListener((obs, o, n) -> runSearch());
        searchCategory.valueProperty().addListener((obs, o, n) -> runSearch());
        searchStatus.valueProperty().addListener((obs, o, n) -> runSearch());
        searchGuide.valueProperty().addListener((obs, o, n) -> runSearch());
    }

    // ─────────────────────────────────────────────────────────────────────
    //  REFRESH
    // ─────────────────────────────────────────────────────────────────────
    @FXML
    public void refreshDashboard() {
        submitTask(() -> {
            loadStatsAsync();
            loadCategoryChartAsync();
            loadStatusChartAsync();
            loadPriceRangeChartAsync();
            loadAllToursAsync();
        });
    }

    // ─────────────────────────────────────────────────────────────────────
    //  STATS
    // ─────────────────────────────────────────────────────────────────────
    private void loadStatsAsync() {
        try (Statement st = DatabaseConnection.getInstance().getConnection().createStatement()) {

            final int[] totals = {0, 0, 0}; // [total, active, guides]
            final String[] avg = {""};

            ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM tour");
            if (rs.next()) totals[0] = rs.getInt(1);

            rs = st.executeQuery("SELECT COUNT(*) FROM tour WHERE is_active = 1");
            if (rs.next()) totals[1] = rs.getInt(1);

            rs = st.executeQuery("SELECT COUNT(*) FROM guide");
            if (rs.next()) totals[2] = rs.getInt(1);

            rs = st.executeQuery("SELECT ROUND(AVG(price), 0) FROM tour");
            if (rs.next()) avg[0] = rs.getString(1);

            final int inactive = totals[0] - totals[1];
            final int pct = totals[0] > 0
                    ? (int) Math.round(totals[1] * 100.0 / totals[0]) : 0;

            Platform.runLater(() -> {
                lblTotalTours.setText(String.valueOf(totals[0]));
                lblActiveTours.setText(String.valueOf(totals[1]));
                lblTotalGuides.setText(String.valueOf(totals[2]));
                lblAvgPrice.setText(avg[0] != null ? avg[0] : "—");
                lblToursTrend.setText(totals[0] + " total");
                lblActivePct.setText(pct + "% active");
                legendActive.setText("Active  " + totals[1]);
                legendInactive.setText("Inactive  " + inactive);
                lblTableCount.setText(totals[0] + " tours");

                // Fetch action needed count
                try (Statement s2 = DatabaseConnection.getInstance().getConnection().createStatement()) {
                    ResultSet rs2 = s2.executeQuery("SELECT COUNT(*) FROM tour_schedule WHERE status IN ('REJECTED','CHANGE_REQUESTED','CANCEL_REQUESTED')");
                    if (rs2.next()) {
                        int needsAction = rs2.getInt(1);
                        lblRequestBadge.setText(String.valueOf(needsAction));
                        lblRequestBadge.setVisible(needsAction > 0);
                    }
                } catch (Exception ex) {
                    lblRequestBadge.setVisible(false);
                }
            });

        } catch (Exception e) {
            System.err.println("[stats] " + e.getMessage());
            Platform.runLater(() -> {
                lblTotalTours.setText("—"); lblActiveTours.setText("—");
                lblTotalGuides.setText("—"); lblAvgPrice.setText("—");
            });
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    //  CHARTS
    // ─────────────────────────────────────────────────────────────────────

    /** Chart 1 — horizontal bar: tours per category */
    private void loadCategoryChartAsync() {
        List<String>  labels = new ArrayList<>();
        List<Integer> data   = new ArrayList<>();
        try (Statement st = DatabaseConnection.getInstance().getConnection().createStatement();
             ResultSet rs  = st.executeQuery(
                     "SELECT tc.name, COUNT(t.id) AS cnt " +
                             "FROM tour_category tc " +
                             "LEFT JOIN tour t ON t.category_id = tc.id " +
                             "GROUP BY tc.name ORDER BY cnt DESC LIMIT 8")) {
            while (rs.next()) {
                labels.add(esc(rs.getString(1)));
                data.add(rs.getInt(2));
            }
        } catch (Exception e) { System.err.println("[chart-cat] " + e.getMessage()); }

        String colors = buildColorArray(data.size(),
                new String[]{"#3B6FE8","#12B76A","#F79009","#9B8AFB",
                        "#F04438","#0BA5EC","#EE46BC","#2ED3B7"});

        String html = chartBase() +
                "new Chart(document.getElementById('c'),{type:'bar'," +
                "data:{labels:[" + joinEscaped(labels) + "]," +
                "datasets:[{data:[" + joinInts(data) + "]," +
                "backgroundColor:[" + colors + "]," +
                "borderRadius:6,borderSkipped:false}]}," +
                "options:{indexAxis:'y',responsive:true,maintainAspectRatio:false," +
                "plugins:{legend:{display:false}," +
                "tooltip:{callbacks:{label:ctx=>' '+ctx.raw+' tours'}}}," +
                "scales:{" +
                "  x:{beginAtZero:true,ticks:{stepSize:1,font:{size:10},color:'#98A2B3'},grid:{color:'rgba(0,0,0,0.04)'} }," +
                "  y:{ticks:{font:{size:10},color:'#667085'},grid:{display:false}}" +
                "}}});" +
                "</script></body></html>";

        Platform.runLater(() -> chartCategories.getEngine().loadContent(html));
    }

    /** Chart 2 — doughnut: active vs inactive */
    private void loadStatusChartAsync() {
        int[] counts = {0, 0}; // [active, inactive]
        try (Statement st = DatabaseConnection.getInstance().getConnection().createStatement();
             ResultSet rs  = st.executeQuery(
                     "SELECT is_active, COUNT(*) FROM tour GROUP BY is_active")) {
            while (rs.next()) {
                if (rs.getInt(1) == 1) counts[0] = rs.getInt(2);
                else                   counts[1] = rs.getInt(2);
            }
        } catch (Exception e) { System.err.println("[chart-status] " + e.getMessage()); }

        String html = chartBase() +
                "new Chart(document.getElementById('c'),{type:'doughnut'," +
                "data:{labels:['Active','Inactive']," +
                "datasets:[{data:[" + counts[0] + "," + counts[1] + "]," +
                "backgroundColor:['#12B76A','#E4E7EC']," +
                "borderColor:['#ECFDF3','#F9FAFB']," +
                "borderWidth:3,hoverOffset:6}]}," +
                "options:{responsive:true,maintainAspectRatio:false,cutout:'72%'," +
                "plugins:{legend:{display:false}," +
                "tooltip:{callbacks:{label:ctx=>' '+ctx.label+': '+ctx.raw}}}}});" +
                "</script></body></html>";

        Platform.runLater(() -> chartActiveStatus.getEngine().loadContent(html));
    }

    /** Chart 3 — vertical bar: price bucket distribution */
    private void loadPriceRangeChartAsync() {
        String[] bucketLabels = {"0–100","101–300","301–600","601–1000","1001+"};
        String[] ranges = {
                "price BETWEEN 0   AND 100",
                "price BETWEEN 101 AND 300",
                "price BETWEEN 301 AND 600",
                "price BETWEEN 601 AND 1000",
                "price > 1000"
        };
        int[] counts = new int[ranges.length];
        try (Statement st = DatabaseConnection.getInstance().getConnection().createStatement()) {
            for (int i = 0; i < ranges.length; i++) {
                ResultSet rs = st.executeQuery(
                        "SELECT COUNT(*) FROM tour WHERE " + ranges[i]);
                if (rs.next()) counts[i] = rs.getInt(1);
            }
        } catch (Exception e) { System.err.println("[chart-price] " + e.getMessage()); }

        StringBuilder labelsJs = new StringBuilder();
        StringBuilder dataJs   = new StringBuilder();
        for (int i = 0; i < bucketLabels.length; i++) {
            if (i > 0) { labelsJs.append(","); dataJs.append(","); }
            labelsJs.append("\"").append(bucketLabels[i]).append(" TND\"");
            dataJs.append(counts[i]);
        }

        String html = chartBase() +
                "new Chart(document.getElementById('c'),{type:'bar'," +
                "data:{labels:[" + labelsJs + "]," +
                "datasets:[{data:[" + dataJs + "]," +
                "backgroundColor:['#EEF4FF','#DBEAFE','#BFDBFE','#93C5FD','#60A5FA']," +
                "borderColor:['#3B6FE8','#3B6FE8','#3B6FE8','#3B6FE8','#3B6FE8']," +
                "borderWidth:2,borderRadius:6,borderSkipped:false}]}," +
                "options:{responsive:true,maintainAspectRatio:false," +
                "plugins:{legend:{display:false}," +
                "tooltip:{callbacks:{label:ctx=>' '+ctx.raw+' tours'}}}," +
                "scales:{" +
                "  y:{beginAtZero:true,ticks:{stepSize:1,font:{size:10},color:'#98A2B3'},grid:{color:'rgba(0,0,0,0.04)'} }," +
                "  x:{ticks:{font:{size:9},color:'#667085'},grid:{display:false}}" +
                "}}});" +
                "</script></body></html>";

        Platform.runLater(() -> chartPriceRange.getEngine().loadContent(html));
    }

    /** Shared HTML boilerplate for all Chart.js charts. */
    private String chartBase() {
        return "<!DOCTYPE html><html><head>" +
                "<script src='" + CHARTJS + "'></script>" +
                "<style>" +
                "  *{margin:0;padding:0;box-sizing:border-box}" +
                "  html,body{background:#fff;width:100%;height:100%;overflow:hidden}" +
                "  canvas{width:100%!important;height:100%!important}" +
                "</style></head><body>" +
                "<canvas id='c'></canvas><script>";
    }

    // ─────────────────────────────────────────────────────────────────────
    //  FILTERS & TABLE
    // ─────────────────────────────────────────────────────────────────────
    private void populateFilters() {
        searchStatus.setItems(FXCollections.observableArrayList(
                ALL_STATUS, "Active", "Inactive"));
        searchStatus.getSelectionModel().selectFirst();

        List<String> cats = new ArrayList<>();
        cats.add(ALL_CATEGORIES);
        try {
            categoryService.findAll().stream()
                    .map(TourCategory::getName)
                    .forEach(cats::add);
        } catch (Exception e) { System.err.println("[filters-cats] " + e.getMessage()); }
        searchCategory.setItems(FXCollections.observableArrayList(cats));
        searchCategory.getSelectionModel().selectFirst();

        List<String> guideNames = new ArrayList<>();
        guideNames.add(ALL_GUIDES);
        try {
            guideService.findAll().stream()
                    .map(Guide::getFullName)
                    .forEach(guideNames::add);
        } catch (Exception e) { System.err.println("[filters-guides] " + e.getMessage()); }
        searchGuide.setItems(FXCollections.observableArrayList(guideNames));
        searchGuide.getSelectionModel().selectFirst();
    }

    private void setupTable() {
        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colLocation.setCellValueFactory(new PropertyValueFactory<>("location"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        colDuration.setCellValueFactory(new PropertyValueFactory<>("duration"));

        // Status column — coloured dot prefix
        colStatus.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleStringProperty(
                        cell.getValue().isActive() ? "● Active" : "○ Inactive"));
        colStatus.setCellFactory(col -> new TableCell<Tour, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                setStyle(item.startsWith("●")
                        ? "-fx-text-fill: #027A48; -fx-font-weight: bold; -fx-font-size: 11px;"
                        : "-fx-text-fill: #98A2B3; -fx-font-size: 11px;");
            }
        });

        // Guide name (may be null)
        colGuide.setCellValueFactory(cell -> {
            Guide g = cell.getValue().getGuide();
            return new javafx.beans.property.SimpleStringProperty(
                    g != null ? g.getFullName() : "—");
        });

        // Category name (may be null)
        colCategory.setCellValueFactory(cell -> {
            TourCategory c = cell.getValue().getCategory();
            return new javafx.beans.property.SimpleStringProperty(
                    c != null ? c.getName() : "—");
        });

        // Price — formatted with TND suffix
        colPrice.setCellFactory(col -> new TableCell<Tour, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(String.format("%.0f TND", item));
                setStyle("-fx-text-fill: #344054; -fx-font-weight: bold;");
            }
        });
    }

    private void loadAllToursAsync() {
        try {
            List<Tour> all = tourService.findAll();
            ObservableList<Tour> items = FXCollections.observableArrayList(all);
            Platform.runLater(() -> {
                searchTable.setItems(items);
                lblTableCount.setText(all.size() + " tours");
            });
        } catch (Exception e) {
            System.err.println("[loadTours] " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    //  SEARCH  (stream-based filtering)
    // ─────────────────────────────────────────────────────────────────────
    @FXML
    private void runSearch() {
        String keyword     = searchKeyword != null ? searchKeyword.getText().trim().toLowerCase() : "";
        String catFilter   = searchCategory != null ? searchCategory.getValue() : ALL_CATEGORIES;
        String guideFilter = searchGuide    != null ? searchGuide.getValue()    : ALL_GUIDES;
        String statusVal   = searchStatus   != null ? searchStatus.getValue()   : ALL_STATUS;
        double minP = searchMinPrice    != null ? parseDouble(searchMinPrice.getText(),    0)                : 0;
        double maxP = searchMaxPrice    != null ? parseDouble(searchMaxPrice.getText(),    Double.MAX_VALUE) : Double.MAX_VALUE;
        int    minD = searchMinDuration != null ? parseInt(searchMinDuration.getText(),    0)                : 0;
        int    maxD = searchMaxDuration != null ? parseInt(searchMaxDuration.getText(),    Integer.MAX_VALUE): Integer.MAX_VALUE;

        submitTask(() -> {
            List<Tour> all;
            try { all = tourService.findAll(); }
            catch (Exception e) {
                if (searchResultsLabel != null)
                    Platform.runLater(() -> searchResultsLabel.setText("DB error"));
                return;
            }

            List<Tour> results = all.stream()
                    .filter(t -> keyword.isEmpty()
                            || contains(t.getTitle(),    keyword)
                            || contains(t.getLocation(), keyword))
                    .filter(t -> ALL_CATEGORIES.equals(catFilter)
                            || (t.getCategory() != null
                            && catFilter.equals(t.getCategory().getName())))
                    .filter(t -> ALL_GUIDES.equals(guideFilter)
                            || (t.getGuide() != null
                            && guideFilter.equals(t.getGuide().getFullName())))
                    .filter(t -> ALL_STATUS.equals(statusVal)
                            || t.isActive() == "Active".equals(statusVal))
                    .filter(t -> t.getPrice()    >= minP && t.getPrice()    <= maxP)
                    .filter(t -> t.getDuration() >= minD && t.getDuration() <= maxD)
                    .collect(Collectors.toList());

            ObservableList<Tour> obs = FXCollections.observableArrayList(results);
            String count = results.size() + " result" + (results.size() != 1 ? "s" : "");

            Platform.runLater(() -> {
                searchTable.setItems(obs);
                lblTableCount.setText(results.size() + " tours");
                if (searchResultsLabel != null) searchResultsLabel.setText(count);
            });
        });
    }

    @FXML
    private void clearSearch() {
        if (searchKeyword     != null) searchKeyword.clear();
        if (searchMinPrice    != null) searchMinPrice.clear();
        if (searchMaxPrice    != null) searchMaxPrice.clear();
        if (searchMinDuration != null) searchMinDuration.clear();
        if (searchMaxDuration != null) searchMaxDuration.clear();
        if (searchCategory    != null) searchCategory.getSelectionModel().selectFirst();
        if (searchGuide       != null) searchGuide.getSelectionModel().selectFirst();
        if (searchStatus      != null) searchStatus.getSelectionModel().selectFirst();
        if (searchResultsLabel!= null) searchResultsLabel.setText("");
        submitTask(this::loadAllToursAsync);
    }

    // ─────────────────────────────────────────────────────────────────────
    //  NAVIGATION
    // ─────────────────────────────────────────────────────────────────────
    @FXML private void goToTours()      { loadView("/tn/esprit/views/Tour.fxml"); }
    @FXML private void goToGuides()     { loadView("/tn/esprit/views/Guide.fxml"); }
    @FXML private void goToCategories() { loadView("/tn/esprit/views/Category.fxml"); }
    @FXML private void goToSchedules()  { loadView("/tn/esprit/views/ScheduleAdmin.fxml"); }

    private void loadView(String fxmlPath) {
        try {
            java.net.URL url = getClass().getResource(fxmlPath);
            if (url == null) { System.err.println("FXML not found: " + fxmlPath); return; }
            Node content = FXMLLoader.load(url);

            // 1) Try scene-level lookup for #centerPane (most reliable — same as GuideController)
            if (searchTable.getScene() != null) {
                Node center = searchTable.getScene().lookup("#centerPane");
                if (center instanceof StackPane) {
                    StackPane sp = (StackPane) center;
                    if (content instanceof Region) {
                        Region region = (Region) content;
                        region.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                        region.prefWidthProperty().bind(sp.widthProperty());
                        // FIX: REMOVED HEIGHT BINDING TO ALLOW SCROLLING
                        // region.prefHeightProperty().bind(sp.heightProperty());
                    }
                    sp.getChildren().setAll(content);
                    return;
                }
            }

            // 2) Fallback: walk up the parent tree
            Node cur = searchTable.getParent();
            while (cur != null) {
                if (cur instanceof javafx.scene.layout.BorderPane) {
                    ((javafx.scene.layout.BorderPane) cur).setCenter(content);
                    return;
                }
                if (cur instanceof StackPane) {
                    StackPane sp = (StackPane) cur;
                    if (content instanceof Region) {
                        Region region = (Region) content;
                        region.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                        region.prefWidthProperty().bind(sp.widthProperty());
                        // FIX: REMOVED HEIGHT BINDING
                        // region.prefHeightProperty().bind(sp.heightProperty());
                    }
                    sp.getChildren().setAll(content);
                    return;
                }
                cur = cur.getParent();
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ─────────────────────────────────────────────────────────────────────
    //  UTILS
    // ─────────────────────────────────────────────────────────────────────

    private void submitTask(Runnable task) {
        executor.submit(() -> {
            try { task.run(); }
            catch (Exception e) { System.err.println("[task-error] " + e.getMessage()); }
        });
    }

    private static boolean contains(String source, String keyword) {
        return source != null && source.toLowerCase().contains(keyword);
    }

    private static double parseDouble(String s, double fallback) {
        if (s == null || s.trim().isEmpty()) return fallback;
        try { return Double.parseDouble(s.trim()); }
        catch (NumberFormatException e) { return fallback; }
    }

    private static int parseInt(String s, int fallback) {
        if (s == null || s.trim().isEmpty()) return fallback;
        try { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { return fallback; }
    }

    private static String esc(String s) {
        if (s == null) return "\"\"";
        return "\"" + s.replace("\\", "").replace("\"", "'") + "\"";
    }

    private static String joinEscaped(List<String> list) {
        return String.join(",", list);
    }

    private static String joinInts(List<Integer> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    private static String buildColorArray(int count, String[] palette) {
        StringJoiner sj = new StringJoiner(",");
        for (int i = 0; i < count; i++) {
            sj.add("\"" + palette[i % palette.length] + "\"");
        }
        return sj.toString();
    }
}