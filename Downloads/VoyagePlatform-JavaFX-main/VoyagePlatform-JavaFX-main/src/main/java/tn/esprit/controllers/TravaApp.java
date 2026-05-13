package tn.esprit.controllers;


import javafx.application.Application;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.effect.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.*;
import javafx.scene.text.*;
import javafx.stage.*;

public class TravaApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        BorderPane root = new BorderPane();
        root.setTop(buildNavBar());
        root.setCenter(buildHero());

        Scene scene = new Scene(root, 1210, 520);
        scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());

        primaryStage.setTitle("TRAVA - Explore your amazing city");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private HBox buildNavBar() {
        HBox nav = new HBox();
        nav.setAlignment(Pos.CENTER_LEFT);
        nav.setPadding(new Insets(14, 30, 14, 30));
        nav.setSpacing(0);
        nav.setStyle("-fx-background-color: #1a2a4a;");

        // Logo
        HBox logo = new HBox(6);
        logo.setAlignment(Pos.CENTER_LEFT);

        // Triangle icon (SVG-like using Polygon)
        Polygon triangle = new Polygon(0.0, 12.0, 6.0, 0.0, 12.0, 12.0);
        triangle.setFill(Color.web("#ef5a3a"));

        Label logoText = new Label("TRAVA");
        logoText.setStyle("-fx-font-family: 'Arial'; -fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: white; -fx-letter-spacing: 2px;");

        logo.getChildren().addAll(triangle, logoText);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Nav links
        HBox navLinks = new HBox(30);
        navLinks.setAlignment(Pos.CENTER);
        String[] links = {"Home", "Recommandations", "Tour", "Destinations"};
        for (String link : links) {
            Label lbl = new Label(link);
            lbl.setStyle("-fx-text-fill: white; -fx-font-family: 'Arial'; -fx-font-size: 13px; -fx-cursor: hand;");
            lbl.setOnMouseEntered(e -> lbl.setStyle("-fx-text-fill: #ef5a3a; -fx-font-family: 'Arial'; -fx-font-size: 13px; -fx-cursor: hand;"));
            lbl.setOnMouseExited(e -> lbl.setStyle("-fx-text-fill: white; -fx-font-family: 'Arial'; -fx-font-size: 13px; -fx-cursor: hand;"));
            navLinks.getChildren().add(lbl);
        }

        // Transports with dropdown arrow
        HBox transports = new HBox(4);
        transports.setAlignment(Pos.CENTER);
        Label transLbl = new Label("Transports");
        transLbl.setStyle("-fx-text-fill: white; -fx-font-family: 'Arial'; -fx-font-size: 13px; -fx-cursor: hand;");
        Label arrow = new Label("▾");
        arrow.setStyle("-fx-text-fill: white; -fx-font-size: 10px;");
        transports.getChildren().addAll(transLbl, arrow);
        navLinks.getChildren().add(transports);

        Label contact = new Label("Contact");
        contact.setStyle("-fx-text-fill: white; -fx-font-family: 'Arial'; -fx-font-size: 13px; -fx-cursor: hand;");
        navLinks.getChildren().add(contact);

        // Login button
        Button loginBtn = new Button("Login");
        loginBtn.setStyle("-fx-background-color: #ef5a3a; -fx-text-fill: white; -fx-font-family: 'Arial'; " +
                "-fx-font-size: 13px; -fx-font-weight: bold; -fx-background-radius: 20px; " +
                "-fx-padding: 7 20 7 20; -fx-cursor: hand; -fx-border-radius: 20px;");
        loginBtn.setOnMouseEntered(e -> loginBtn.setStyle("-fx-background-color: #d94e30; -fx-text-fill: white; -fx-font-family: 'Arial'; " +
                "-fx-font-size: 13px; -fx-font-weight: bold; -fx-background-radius: 20px; " +
                "-fx-padding: 7 20 7 20; -fx-cursor: hand;"));
        loginBtn.setOnMouseExited(e -> loginBtn.setStyle("-fx-background-color: #ef5a3a; -fx-text-fill: white; -fx-font-family: 'Arial'; " +
                "-fx-font-size: 13px; -fx-font-weight: bold; -fx-background-radius: 20px; " +
                "-fx-padding: 7 20 7 20; -fx-cursor: hand;"));

        HBox rightSection = new HBox(30);
        rightSection.setAlignment(Pos.CENTER);
        rightSection.getChildren().addAll(navLinks, loginBtn);

        nav.getChildren().addAll(logo, spacer, rightSection);
        return nav;
    }

    private StackPane buildHero() {
        StackPane hero = new StackPane();
        hero.setPrefHeight(460);

        // Background gradient (simulating the beach/tropical image)
        Rectangle bgGradient = new Rectangle();
        bgGradient.widthProperty().bind(hero.widthProperty());
        bgGradient.heightProperty().bind(hero.heightProperty());
        bgGradient.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#0d3060")),
                new Stop(0.35, Color.web("#1565a0")),
                new Stop(0.55, Color.web("#2196c4")),
                new Stop(0.75, Color.web("#4db6e0")),
                new Stop(1.0, Color.web("#87ceeb"))
        ));

        // Simulated island/palm trees area - green blob
        Ellipse islandGreen = new Ellipse(420, 130, 210, 150);
        islandGreen.setFill(Color.web("#2d7a2d"));

        Ellipse islandGreen2 = new Ellipse(380, 120, 160, 120);
        islandGreen2.setFill(Color.web("#3a8f3a"));

        Ellipse islandGreen3 = new Ellipse(460, 110, 180, 130);
        islandGreen3.setFill(Color.web("#256025"));

        // Sand / beach
        Ellipse beach = new Ellipse(430, 230, 220, 60);
        beach.setFill(Color.web("#e8d5a3"));

        // Water shimmer
        Rectangle water = new Rectangle();
        water.widthProperty().bind(hero.widthProperty());
        water.setHeight(120);
        water.setY(340);
        water.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#40b4e0", 0.6)),
                new Stop(1, Color.web("#0d80b0", 0.8))
        ));

        // Sailboat shape (simple)
        Polygon sailboat = new Polygon(1100.0, 310.0, 1115.0, 280.0, 1130.0, 310.0);
        sailboat.setFill(Color.WHITE);
        Rectangle boatHull = new Rectangle(1097, 310, 36, 8);
        boatHull.setFill(Color.web("#cccccc"));

        // Sky clouds (simple circles)
        Circle cloud1 = new Circle(700, 60, 35);
        cloud1.setFill(Color.web("#f0f8ff", 0.8));
        Circle cloud2 = new Circle(740, 50, 28);
        cloud2.setFill(Color.web("#f0f8ff", 0.8));
        Circle cloud3 = new Circle(760, 65, 22);
        cloud3.setFill(Color.web("#f0f8ff", 0.7));
        Circle cloud4 = new Circle(850, 45, 30);
        cloud4.setFill(Color.web("#f0f8ff", 0.7));
        Circle cloud5 = new Circle(880, 38, 22);
        cloud5.setFill(Color.web("#f0f8ff", 0.6));
        Circle cloud6 = new Circle(900, 52, 18);
        cloud6.setFill(Color.web("#f0f8ff", 0.6));

        // Overlay for text readability
        Rectangle overlay = new Rectangle();
        overlay.widthProperty().bind(hero.widthProperty());
        overlay.heightProperty().bind(hero.heightProperty());
        overlay.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.web("#0d2040", 0.5)),
                new Stop(0.4, Color.web("#0d2040", 0.15)),
                new Stop(1.0, Color.TRANSPARENT)
        ));

        // Content overlay
        VBox content = new VBox(16);
        content.setPadding(new Insets(50, 0, 0, 60));
        content.setAlignment(Pos.TOP_LEFT);
        content.setMaxWidth(Double.MAX_VALUE);
        StackPane.setAlignment(content, Pos.TOP_LEFT);

        // Hero Title
        Label explore = new Label("Explore");
        explore.setStyle("-fx-font-family: 'Georgia'; -fx-font-size: 62px; -fx-font-weight: bold; " +
                "-fx-text-fill: white; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 4, 0, 1, 1);");

        Label subtitle = new Label("your amazing city");
        subtitle.setStyle("-fx-font-family: 'Georgia'; -fx-font-size: 46px; -fx-font-weight: normal; " +
                "-fx-text-fill: white; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 4, 0, 1, 1);");

        Label tagline = new Label("Find great places to stay, eat, shop, or visit from local experts");
        tagline.setStyle("-fx-font-family: 'Arial'; -fx-font-size: 14px; -fx-text-fill: rgba(255,255,255,0.9);");

        // Search Bar
        HBox searchBar = new HBox(0);
        searchBar.setMaxWidth(650);
        searchBar.setStyle("-fx-background-color: white; -fx-background-radius: 4px; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 10, 0, 0, 3);");

        TextField searchField = new TextField();
        searchField.setPromptText("Search location (Tunis, Zaghouan, Sahar...");
        searchField.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; " +
                "-fx-font-family: 'Arial'; -fx-font-size: 13px; -fx-text-fill: #555; -fx-padding: 14 16 14 16;");
        searchField.setPrefWidth(320);

        Separator sep = new Separator(Orientation.VERTICAL);
        sep.setStyle("-fx-background-color: #ddd;");

        ComboBox<String> whereBox = new ComboBox<>();
        whereBox.setPromptText("Where");
        whereBox.getItems().addAll("Tunis", "Zaghouan", "Sfax", "Sousse", "Monastir", "Nabeul");
        whereBox.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; " +
                "-fx-font-family: 'Arial'; -fx-font-size: 13px;");
        whereBox.setPrefWidth(220);

        Button searchBtn = new Button("Search");
        searchBtn.setStyle("-fx-background-color: #ef5a3a; -fx-text-fill: white; -fx-font-family: 'Arial'; " +
                "-fx-font-size: 15px; -fx-font-weight: bold; -fx-background-radius: 0 4 4 0; " +
                "-fx-padding: 14 30 14 30; -fx-cursor: hand;");
        searchBtn.setOnMouseEntered(e -> searchBtn.setStyle("-fx-background-color: #d94e30; -fx-text-fill: white; -fx-font-family: 'Arial'; " +
                "-fx-font-size: 15px; -fx-font-weight: bold; -fx-background-radius: 0 4 4 0; " +
                "-fx-padding: 14 30 14 30; -fx-cursor: hand;"));
        searchBtn.setOnMouseExited(e -> searchBtn.setStyle("-fx-background-color: #ef5a3a; -fx-text-fill: white; -fx-font-family: 'Arial'; " +
                "-fx-font-size: 15px; -fx-font-weight: bold; -fx-background-radius: 0 4 4 0; " +
                "-fx-padding: 14 30 14 30; -fx-cursor: hand;"));

        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchBar.getChildren().addAll(searchField, sep, whereBox, searchBtn);

        // Browse highlights
        Label browseLabel = new Label("Or browse the highlights");
        browseLabel.setStyle("-fx-font-family: 'Arial'; -fx-font-size: 13px; -fx-text-fill: rgba(255,255,255,0.9);");

        HBox highlightBtns = new HBox(10);
        highlightBtns.setAlignment(Pos.CENTER_LEFT);

        String[][] highlights = {
                {"👤", "Destination"},
                {"🏛", "Accommodation"},
                {"🚌", "Transport"},
                {"✂", "Tour"}
        };

        for (String[] h : highlights) {
            Button btn = buildHighlightButton(h[0], h[1]);
            highlightBtns.getChildren().add(btn);
        }

        content.getChildren().addAll(explore, subtitle, tagline, searchBar, browseLabel, highlightBtns);

        hero.getChildren().addAll(
                bgGradient,
                cloud1, cloud2, cloud3, cloud4, cloud5, cloud6,
                islandGreen, islandGreen2, islandGreen3,
                beach, water,
                sailboat, boatHull,
                overlay,
                content
        );

        return hero;
    }

    private Button buildHighlightButton(String icon, String label) {
        Button btn = new Button(icon + "  " + label);
        btn.setStyle("-fx-background-color: white; -fx-text-fill: #333; -fx-font-family: 'Arial'; " +
                "-fx-font-size: 13px; -fx-background-radius: 4px; -fx-border-radius: 4px; " +
                "-fx-padding: 10 18 10 18; -fx-cursor: hand; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 4, 0, 0, 2);");
        btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: #f5f5f5; -fx-text-fill: #333; -fx-font-family: 'Arial'; " +
                "-fx-font-size: 13px; -fx-background-radius: 4px; -fx-border-radius: 4px; " +
                "-fx-padding: 10 18 10 18; -fx-cursor: hand; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.25), 6, 0, 0, 3);"));
        btn.setOnMouseExited(e -> btn.setStyle("-fx-background-color: white; -fx-text-fill: #333; -fx-font-family: 'Arial'; " +
                "-fx-font-size: 13px; -fx-background-radius: 4px; -fx-border-radius: 4px; " +
                "-fx-padding: 10 18 10 18; -fx-cursor: hand; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 4, 0, 0, 2);"));
        return btn;
    }

    public static void main(String[] args) {
        launch(args);
    }
}