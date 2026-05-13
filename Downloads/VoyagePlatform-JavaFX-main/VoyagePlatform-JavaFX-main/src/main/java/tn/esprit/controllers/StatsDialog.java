package tn.esprit.controllers;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import tn.esprit.services.TransportService;

import java.sql.SQLException;
import java.util.List;

public class StatsDialog {

    public static void show() {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Statistiques — Module Transport");
        stage.setMinWidth(860);
        stage.setMinHeight(620);
        // FIXED: Set a good initial size so content is visible immediately
        stage.setWidth(920);
        stage.setHeight(780);
        stage.setResizable(true);

        VBox root = new VBox(0);
        root.setStyle("-fx-background-color: #F4F6F8;");

        TransportService service = new TransportService();

        // ── TOP HEADER BAR with close button ──────────────────────────
        HBox topBar = new HBox();
        topBar.setStyle("-fx-background-color: white; -fx-padding: 16 24 16 24;" +
                "-fx-border-color: #E4E7EC; -fx-border-width: 0 0 1 0;");
        topBar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label titleLabel = new Label("📊  Statistiques du Module Transport");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #101828;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeBtn = new Button("✕  Fermer");
        closeBtn.setStyle("-fx-background-color: #F2F4F7; -fx-text-fill: #344054;" +
                "-fx-font-size: 13px; -fx-font-weight: bold; -fx-background-radius: 8;" +
                "-fx-cursor: hand; -fx-padding: 8 20 8 20;");
        closeBtn.setOnAction(e -> stage.close());

        topBar.getChildren().addAll(titleLabel, spacer, closeBtn);

        // ── SCROLLABLE CONTENT ────────────────────────────────────────
        VBox content = new VBox(24);
        content.setStyle("-fx-padding: 28 32 28 32;");
        // FIXED: Prevent content from being squished — let it keep its natural height
        content.setPrefWidth(Region.USE_COMPUTED_SIZE);

        try {
            // ── Fetch data ─────────────────────────────────────────────
            String summary = service.getStatsSummary();
            int totalTransports = 0;
            double avgPrice = 0;
            int totalSeats = 0;

            for (String line : summary.split("\n")) {
                line = line.trim();
                if (line.startsWith("Total transports")) {
                    String num = line.replaceAll("[^0-9]", "");
                    if (!num.isEmpty()) totalTransports = Integer.parseInt(num);
                } else if (line.startsWith("Prix moyen")) {
                    String num = line.replaceAll("[^0-9.,]", "").replace(",", ".");
                    if (!num.isEmpty()) avgPrice = Double.parseDouble(num);
                } else if (line.startsWith("Places totales")) {
                    String num = line.replaceAll("[^0-9]", "");
                    if (!num.isEmpty()) totalSeats = Integer.parseInt(num);
                }
            }

            List<Object[]> typeData = service.getCountByType();

            // ── STAT CARDS ─────────────────────────────────────────────
            HBox cardsRow = new HBox(16);

            cardsRow.getChildren().add(makeStatCard(
                    "🚌", "#EEF2FF",
                    String.valueOf(totalTransports),
                    "Total Transports"
            ));

            cardsRow.getChildren().add(makeStatCard(
                    "💰", "#ECFDF3",
                    String.format("%.2f TND", avgPrice),
                    "Prix Moyen"
            ));

            cardsRow.getChildren().add(makeStatCard(
                    "💺", "#FFF7ED",
                    String.valueOf(totalSeats),
                    "Places Totales"
            ));

            cardsRow.getChildren().add(makeStatCard(
                    "🚀", "#FDF2F8",
                    String.valueOf(typeData.size()),
                    "Types Disponibles"
            ));

            content.getChildren().add(cardsRow);

            // ── CHARTS ROW ─────────────────────────────────────────────
            HBox chartsRow = new HBox(20);

            // Pie Chart card
            VBox pieCard = new VBox(0);
            pieCard.setStyle("-fx-background-color: white; -fx-background-radius: 14;" +
                    "-fx-border-color: #E4E7EC; -fx-border-radius: 14;" +
                    "-fx-effect: dropshadow(gaussian,rgba(16,24,40,0.05),10,0,0,3);");
            HBox.setHgrow(pieCard, Priority.ALWAYS);

            VBox pieHeader = new VBox(0);
            pieHeader.setStyle("-fx-padding: 20 24 12 24;" +
                    "-fx-border-color: #E4E7EC; -fx-border-width: 0 0 1 0;");
            pieHeader.getChildren().addAll(
                    new Label("📈  Répartition par Type"),
                    new Label("Nombre de transports par catégorie")
            );
            ((Label) pieHeader.getChildren().get(0)).setStyle(
                    "-fx-font-size: 15; -fx-font-weight: bold; -fx-text-fill: #101828;");
            ((Label) pieHeader.getChildren().get(1)).setStyle(
                    "-fx-font-size: 12; -fx-text-fill: #667085;");

            PieChart pieChart = new PieChart();
            pieChart.setLegendVisible(true);
            // FIXED: Constrain pie chart height so it doesn't push everything off screen
            pieChart.setPrefHeight(240);
            pieChart.setMaxHeight(300);
            pieChart.setMinHeight(180);
            pieChart.setStyle("-fx-background-color: transparent; -fx-padding: 12;");
            for (Object[] row : typeData) {
                pieChart.getData().add(new PieChart.Data(
                        row[0].toString(), ((Number) row[1]).doubleValue()));
            }

            pieCard.getChildren().addAll(pieHeader, pieChart);

            // Bar Chart card
            VBox barCard = new VBox(0);
            barCard.setStyle("-fx-background-color: white; -fx-background-radius: 14;" +
                    "-fx-border-color: #E4E7EC; -fx-border-radius: 14;" +
                    "-fx-effect: dropshadow(gaussian,rgba(16,24,40,0.05),10,0,0,3);");
            HBox.setHgrow(barCard, Priority.ALWAYS);

            VBox barHeader = new VBox(0);
            barHeader.setStyle("-fx-padding: 20 24 12 24;" +
                    "-fx-border-color: #E4E7EC; -fx-border-width: 0 0 1 0;");
            barHeader.getChildren().addAll(
                    new Label("💰  Distribution des Prix"),
                    new Label("Nombre de transports par tranche de prix")
            );
            ((Label) barHeader.getChildren().get(0)).setStyle(
                    "-fx-font-size: 15; -fx-font-weight: bold; -fx-text-fill: #101828;");
            ((Label) barHeader.getChildren().get(1)).setStyle(
                    "-fx-font-size: 12; -fx-text-fill: #667085;");

            List<Object[]> barData = service.getPriceDistribution();
            CategoryAxis xAxis = new CategoryAxis();
            xAxis.setStyle("-fx-tick-label-font-size: 11;");
            NumberAxis yAxis = new NumberAxis();
            yAxis.setLabel("Nombre");
            yAxis.setStyle("-fx-tick-label-font-size: 11;");
            yAxis.setMinorTickVisible(false);

            BarChart<String, Number> barChart = new BarChart<>(xAxis, yAxis);
            barChart.setLegendVisible(false);
            barChart.setAnimated(false);
            // FIXED: Constrain bar chart height
            barChart.setPrefHeight(240);
            barChart.setMaxHeight(300);
            barChart.setMinHeight(180);
            barChart.setStyle("-fx-background-color: transparent; -fx-padding: 12 12 0 12;");

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            for (Object[] row : barData) {
                series.getData().add(new XYChart.Data<>(
                        row[0].toString(), ((Number) row[1]).intValue()));
            }
            barChart.getData().add(series);

            barCard.getChildren().addAll(barHeader, barChart);

            chartsRow.getChildren().addAll(pieCard, barCard);
            content.getChildren().add(chartsRow);

            // ── TYPE BREAKDOWN CARDS ───────────────────────────────────
            VBox breakdownSection = new VBox(0);
            breakdownSection.setStyle("-fx-background-color: white; -fx-background-radius: 14;" +
                    "-fx-border-color: #E4E7EC; -fx-border-radius: 14;" +
                    "-fx-effect: dropshadow(gaussian,rgba(16,24,40,0.05),10,0,0,3);");

            VBox breakdownHeader = new VBox(0);
            breakdownHeader.setStyle("-fx-padding: 20 24 14 24;" +
                    "-fx-border-color: #E4E7EC; -fx-border-width: 0 0 1 0;");
            breakdownHeader.getChildren().addAll(
                    new Label("🚌  Détail par Type de Transport"),
                    new Label("Répartition complète de la flotte")
            );
            ((Label) breakdownHeader.getChildren().get(0)).setStyle(
                    "-fx-font-size: 15; -fx-font-weight: bold; -fx-text-fill: #101828;");
            ((Label) breakdownHeader.getChildren().get(1)).setStyle(
                    "-fx-font-size: 12; -fx-text-fill: #667085;");

            HBox typeCardsRow = new HBox(12);
            typeCardsRow.setStyle("-fx-padding: 16 24 20 24;");

            String[] typeIcons = {"✈", "🚂", "🚌", "⛴", "🚗"};
            String[] typeColors = {"#EEF2FF", "#ECFDF3", "#FFF7ED", "#F0F9FF", "#FDF2F8"};
            int iconIdx = 0;
            for (Object[] row : typeData) {
                String typeLabel = row[0].toString();
                int count = ((Number) row[1]).intValue();
                String color = iconIdx < typeColors.length ? typeColors[iconIdx] : "#F4F6F8";
                String icon = iconIdx < typeIcons.length ? typeIcons[iconIdx] : "🚀";

                HBox typeCard = new HBox(14);
                typeCard.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                typeCard.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 10;" +
                        "-fx-padding: 14 18 14 18;");
                HBox.setHgrow(typeCard, Priority.ALWAYS);

                StackPane iconBox = new StackPane();
                iconBox.setStyle("-fx-background-color: white; -fx-background-radius: 8;" +
                        "-fx-min-width: 36; -fx-min-height: 36; -fx-max-width: 36; -fx-max-height: 36;");
                iconBox.getChildren().add(new Label(icon));

                VBox textBox = new VBox(2);
                Label countLabel = new Label(String.valueOf(count));
                countLabel.setStyle("-fx-font-size: 22; -fx-font-weight: bold; -fx-text-fill: #101828;");
                Label nameLabel = new Label(typeLabel);
                nameLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #667085;");
                textBox.getChildren().addAll(countLabel, nameLabel);

                typeCard.getChildren().addAll(iconBox, textBox);
                typeCardsRow.getChildren().add(typeCard);
                iconIdx++;
            }

            breakdownSection.getChildren().addAll(breakdownHeader, typeCardsRow);
            content.getChildren().add(breakdownSection);

        } catch (SQLException e) {
            Label errLabel = new Label("Erreur chargement statistiques : " + e.getMessage());
            errLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 14;");
            content.getChildren().add(errLabel);
        }

        // ── Wrap content in ScrollPane ────────────────────────────────
        ScrollPane scroll = new ScrollPane(content);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;" +
                "-fx-border-color: transparent;");
        scroll.setFitToWidth(true);
        // ════════════════════════════════════════════════════════════════
        // THE FIX: Changed from TRUE to FALSE
        // TRUE  = Force content to fit viewport height → NO SCROLL → CLIPPED
        // FALSE = Let content keep natural size → SCROLLBAR APPEARS → VISIBLE
        // ════════════════════════════════════════════════════════════════
        scroll.setFitToHeight(false);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        // FIXED: Let the ScrollPane expand to fill all available vertical space
        VBox.setVgrow(scroll, Priority.ALWAYS);

        root.getChildren().addAll(topBar, scroll);

        stage.setScene(new Scene(root));
        stage.showAndWait();
    }

    // ── Helper: create a stat card matching Guide dashboard style ──────

    private static HBox makeStatCard(String icon, String bgColor, String value, String label) {
        HBox card = new HBox(16);
        card.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 14;" +
                "-fx-border-color: #E4E7EC; -fx-border-radius: 14;" +
                "-fx-padding: 20 24 20 24;" +
                "-fx-effect: dropshadow(gaussian,rgba(16,24,40,0.05),10,0,0,3);");
        HBox.setHgrow(card, Priority.ALWAYS);

        StackPane iconBox = new StackPane();
        iconBox.setStyle("-fx-background-color: " + bgColor + "; -fx-background-radius: 12;" +
                "-fx-min-width: 48; -fx-min-height: 48; -fx-max-width: 48; -fx-max-height: 48;");
        iconBox.getChildren().add(new Label(icon));

        VBox textBox = new VBox(2);
        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-font-size: 28; -fx-font-weight: bold; -fx-text-fill: #101828;");
        Label nameLabel = new Label(label);
        nameLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #667085;");
        textBox.getChildren().addAll(valueLabel, nameLabel);

        card.getChildren().addAll(iconBox, textBox);
        return card;
    }
}