package com.example.aiquiz;

import javafx.scene.paint.RadialGradient;
import javafx.animation.*;
import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.GaussianBlur;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.io.File;

public class AiSearchQuizGUI extends Application {

    private static GeminiChatClient geminiClient;
    private static UserData userData;
    private static String currentUser;
    private static int currentUserId;

    
    private String currentSummaryText = ""; 

    private Stage primaryStage;
    private StackPane root;
    private VBox mainContent;
    private Image logoImage;

    
    private TextField loginUserField;
    private PasswordField loginPassField;
    private Label loginErrorLabel;

    
    private TextField searchField;
    private ScrollPane resultScrollPane;
    private TextFlow resultTextFlow;
    private Button quizBtn, searchBtn, historyBtn, logoutBtn, adminBtn;

    
    private List<Question> currentQuestions = new ArrayList<>();
    private int currentQuestionIndex = 0;
    private int score = 0;
    private VBox currentQuizCard = null;


    private TextField historySearchField;
    private VBox historyEntriesList;

    
    private ToggleGroup difficultyGroup;
    private VBox difficultyOptionsBox;
    private String selectedDifficulty = "Moderate";

    
    private TextField adminUserSearchField;
    private VBox adminUsersList;
    private ProgressIndicator loadingSpinner;

    private static class Question {
        String question, a, b, c, d, correct;
        Question(String q, String a, String b, String c, String d, String correct) {
            this.question = q; this.a = a; this.b = b; this.c = c; this.d = d; this.correct = correct;
        }
    }

    public static void launchApp(GeminiChatClient client) {
        if (client != null) geminiClient = client;
        currentUser = null;
        userData = null;
        new Thread(() -> Application.launch(AiSearchQuizGUI.class)).start();
    }

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        primaryStage.setTitle("Elysium");

        
        try {
            final String fileName = "4a5f8830-264b-4ae8-8d80-0da78abb709a.jpg";
            String homeDir = System.getProperty("user.home");
            String fullPath = homeDir + File.separator + "Downloads" + File.separator + fileName;
            String imageURL = new File(fullPath).toURI().toURL().toExternalForm();
            logoImage = new Image(imageURL);
        } catch (Exception e) {
            System.out.println("⚠️ Logo not found. Continuing without it.");
            logoImage = null;
        }

        primaryStage.setOnCloseRequest(e -> {
            if (showConfirmDialog("Exit Application", "Are you sure you want to exit?")) {
                System.exit(0);
            } else {
                e.consume();
            }
        });

        root = new StackPane();
        setupGradientBackground(root);
        showLoginView();

        Scene scene = new Scene(root, 1200, 900);
        scene.getStylesheets().add(getStylesheet());
        primaryStage.setScene(scene);
        
        primaryStage.setFullScreen(true);
       
        primaryStage.setFullScreenExitHint(""); 

        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.F11) {
                primaryStage.setFullScreen(!primaryStage.isFullScreen());
            } else if (e.getCode() == KeyCode.ESCAPE) {
                if (showConfirmDialog("Exit Application", "Are you sure you want to exit?")) {
                    System.exit(0);
                }
            }
        });

        primaryStage.show();
        primaryStage.toFront();
    }

    private void setupGradientBackground(StackPane pane) {
        Rectangle bg = new Rectangle();
        bg.widthProperty().bind(pane.widthProperty());
        bg.heightProperty().bind(pane.heightProperty());

        LinearGradient gradient = new LinearGradient(
            0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.rgb(10, 15, 30)),
            new Stop(0.3, Color.rgb(20, 30, 50)),
            new Stop(0.5, Color.rgb(0, 102, 77)),
            new Stop(0.7, Color.rgb(30, 41, 59)),
            new Stop(1, Color.rgb(15, 23, 42))
        );
        bg.setFill(gradient);
        bg.setMouseTransparent(true);

        Rectangle overlay = new Rectangle();
        overlay.widthProperty().bind(pane.widthProperty());
        overlay.heightProperty().bind(pane.heightProperty());

        LinearGradient overlayGradient = new LinearGradient(
            0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.rgb(0, 204, 153, 0.05)),
            new Stop(0.5, Color.rgb(52, 152, 219, 0.05)),
            new Stop(1, Color.rgb(0, 204, 153, 0.05))
        );
        overlay.setFill(overlayGradient);
        overlay.setMouseTransparent(true);

        pane.getChildren().addAll(bg, overlay);

        FadeTransition pulse = new FadeTransition(Duration.seconds(4), overlay);
        pulse.setFromValue(0.3);
        pulse.setToValue(0.7);
        pulse.setCycleCount(Timeline.INDEFINITE);
        pulse.setAutoReverse(true);
        pulse.play();
    }

    private String getStylesheet() {
        return "data:text/css," + """
            .root{
                -fx-font-family:'Segoe UI','Helvetica Neue',Arial,sans-serif;
            }
            .main-title{
                -fx-font-size: 52px;
                -fx-font-weight: bold;
            }
            .main-subtitle{
                -fx-font-size: 18px;
                -fx-font-style: italic;
            }
            .card{-fx-background-color:rgba(38,55,71,0.95);-fx-background-radius:20;-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.4),20,0.3,0,8);-fx-padding:35;}
            .text-field,.password-field{-fx-background-color:#1E293B;-fx-text-fill:white;-fx-font-size:16px;-fx-border-color:#00CC99;-fx-border-width:2;-fx-border-radius:10;-fx-background-radius:10;-fx-padding:12 15;-fx-prompt-text-fill:#94A3B8;}
            .text-field:focused,.password-field:focused{-fx-border-color:#00E5B0;-fx-effect:dropshadow(gaussian,rgba(0,204,153,0.6),15,0.4,0,0);}
            .btn-primary{-fx-background-color:linear-gradient(to bottom right,#00CC99,#00B386);-fx-text-fill:white;-fx-font-weight:bold;-fx-font-size:16px;-fx-background-radius:12;-fx-padding:14 28;-fx-cursor:hand;-fx-effect:dropshadow(gaussian,rgba(0,204,153,0.4),10,0.3,0,4);}
            .btn-primary:hover{-fx-background-color:linear-gradient(to bottom right,#00E5B0,#00CC99);}
            .btn-secondary{-fx-background-color:linear-gradient(to bottom right,#3498DB,#2980B9);-fx-text-fill:white;-fx-font-weight:bold;-fx-font-size:16px;-fx-background-radius:12;-fx-padding:14 28;-fx-cursor:hand;-fx-effect:dropshadow(gaussian,rgba(52,152,219,0.4),10,0.3,0,4);}
            .btn-secondary:hover{-fx-background-color:linear-gradient(to bottom right,#5DADE2,#3498DB);}
            .btn-danger{-fx-background-color:linear-gradient(to bottom right,#EF4444,#DC2626);-fx-text-fill:white;-fx-font-weight:bold;-fx-font-size:16px;-fx-background-radius:12;-fx-padding:14 28;-fx-cursor:hand;-fx-effect:dropshadow(gaussian,rgba(239,68,68,0.4),10,0.3,0,4);}
            .btn-danger:hover{-fx-background-color:linear-gradient(to bottom right,#F87171,#EF4444);}
            .btn-small{-fx-font-size:14px;-fx-padding:10 20;}
            .scroll-pane{-fx-background-color:transparent; -fx-background: transparent;}
            .scroll-pane .viewport{-fx-background-color:transparent;}
            """.replaceAll("\n", " ");
    }

   
    private boolean showConfirmDialog(String title, String message) {
        Stage dialogStage = new Stage();
        dialogStage.initStyle(StageStyle.TRANSPARENT);
        dialogStage.initOwner(primaryStage);

       
        Rectangle blurOverlay = new Rectangle();
        blurOverlay.widthProperty().bind(root.widthProperty());
        blurOverlay.heightProperty().bind(root.heightProperty());
        blurOverlay.setFill(Color.rgb(0, 0, 0, 0.6));
        blurOverlay.setEffect(new GaussianBlur(20)); // Stronger blur
        StackPane overlayPane = new StackPane(blurOverlay);
        root.getChildren().add(overlayPane);

       
        VBox dialogBox = new VBox(25);
        dialogBox.setAlignment(Pos.CENTER);
        dialogBox.setPadding(new Insets(40));
        dialogBox.setMaxWidth(450);
        
       
        dialogBox.setStyle(
            "-fx-background-color: linear-gradient(135deg, rgba(30, 41, 59, 0.95), rgba(15, 23, 42, 0.98));" +
            "-fx-background-radius: 25;" +
            "-fx-border-color: rgba(255, 255, 255, 0.1);" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 25;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.6), 50, 0.5, 0, 20);"
        );

       
        StackPane iconStack = new StackPane();
        Circle glow = new Circle(40);
        
       
        boolean isDestructive = title.toLowerCase().contains("exit") || title.toLowerCase().contains("delete");
        String glowColor = isDestructive ? "#EF4444" : "#3498DB";
        
        glow.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE, 
            new Stop(0, Color.web(glowColor, 0.3)), new Stop(1, Color.TRANSPARENT)));
        
        Label iconLabel = new Label(isDestructive ? (title.contains("Delete") ? "🗑" : "🚪") : "⚠️");
        iconLabel.setFont(Font.font(50));
        iconStack.getChildren().addAll(glow, iconLabel);

       
        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 26));
        titleLabel.setTextFill(Color.WHITE);

        Label messageLabel = new Label(message);
        messageLabel.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 16));
        messageLabel.setTextFill(Color.web("#94A3B8"));
        messageLabel.setWrapText(true);
        messageLabel.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

       
        HBox buttonBox = new HBox(20);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(10, 0, 0, 0));

        final boolean[] result = {false};
        
        
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 15));
        cancelBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #94A3B8; -fx-border-color: #475569; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 10 25; -fx-cursor: hand;");
        cancelBtn.setOnMouseEntered(e -> cancelBtn.setStyle("-fx-background-color: rgba(255,255,255,0.05); -fx-text-fill: white; -fx-border-color: #94A3B8; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 10 25; -fx-cursor: hand;"));
        cancelBtn.setOnMouseExited(e -> cancelBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #94A3B8; -fx-border-color: #475569; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 10 25; -fx-cursor: hand;"));
        cancelBtn.setOnAction(e -> animateDialogClose(dialogBox, overlayPane, dialogStage));

        
        Button confirmBtn = createStyledButton("Confirm", isDestructive ? "btn-danger" : "btn-primary");
        confirmBtn.setPrefWidth(120);
        confirmBtn.setOnAction(e -> { result[0] = true; animateDialogClose(dialogBox, overlayPane, dialogStage); });

        buttonBox.getChildren().addAll(cancelBtn, confirmBtn);
        dialogBox.getChildren().addAll(iconStack, titleLabel, messageLabel, buttonBox);

        
        StackPane dialogRoot = new StackPane(dialogBox);
        dialogRoot.setStyle("-fx-background-color: transparent;");
        dialogRoot.setPadding(new Insets(50));

        Scene dialogScene = new Scene(dialogRoot);
        dialogScene.setFill(Color.TRANSPARENT);
        dialogStage.setScene(dialogScene);

        
        dialogBox.setOpacity(0); dialogBox.setScaleX(0.7); dialogBox.setScaleY(0.7);
        FadeTransition ft = new FadeTransition(Duration.millis(300), dialogBox); ft.setToValue(1);
        ScaleTransition st = new ScaleTransition(Duration.millis(300), dialogBox); st.setToX(1); st.setToY(1); st.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(ft, st).play();

        dialogStage.showAndWait();
        return result[0];
    }

    private void animateDialogClose(VBox dialogBox, StackPane overlay, Stage stage) {
        FadeTransition ft = new FadeTransition(Duration.millis(200), dialogBox); ft.setToValue(0);
        ScaleTransition st = new ScaleTransition(Duration.millis(200), dialogBox); st.setToX(0.9); st.setToY(0.9);
        ParallelTransition pt = new ParallelTransition(ft, st);
        pt.setOnFinished(e -> {
            root.getChildren().remove(overlay);
            stage.close();
        });
        pt.play();
    }

    private void showLoginView() {
        VBox loginBox = new VBox(25);
        loginBox.setAlignment(Pos.CENTER);
        loginBox.setMaxWidth(500);
        loginBox.getStyleClass().add("card");
        loginBox.setPadding(new Insets(50));

        if (logoImage != null && !logoImage.isError()) {
            ImageView logoView = new ImageView(logoImage);
            logoView.setFitWidth(120); 
            logoView.setFitHeight(120); 
            logoView.setPreserveRatio(true);
            logoView.setStyle("-fx-effect:dropshadow(gaussian,rgba(0,204,153,0.4),15,0.4,0,5);");
            loginBox.getChildren().add(logoView);
        }

       
        Label title = new Label("Elysium");
        title.getStyleClass().add("main-title");               
        title.setTextFill(Color.web("#00CC99"));

        
        Label subtitle = new Label("AI-Powered Learning Platform");
        subtitle.getStyleClass().add("main-subtitle");
        subtitle.setTextFill(Color.web("#94A3B8"));

        Region spacer1 = new Region(); 
        spacer1.setPrefHeight(20);

        loginUserField = new TextField();
        loginUserField.setPromptText("Enter username");
        loginUserField.setPrefHeight(50);
        loginUserField.getStyleClass().add("text-field");

        loginPassField = new PasswordField();
        loginPassField.setPromptText("Enter password");
        loginPassField.setPrefHeight(50);
        loginPassField.getStyleClass().add("password-field");
        loginPassField.setOnAction(e -> handleLogin());

        loginErrorLabel = new Label();
        loginErrorLabel.setWrapText(true);
        loginErrorLabel.setMaxWidth(400);
        loginErrorLabel.setAlignment(Pos.CENTER);

        Button loginBtn = createStyledButton("Login", "btn-primary");
        loginBtn.setPrefWidth(400); 
        loginBtn.setPrefHeight(50);
        loginBtn.setOnAction(e -> handleLogin());

        Button signupBtn = createStyledButton("Create Account", "btn-secondary");
        signupBtn.setPrefWidth(400); 
        signupBtn.setPrefHeight(50);
        signupBtn.setOnAction(e -> handleSignup());

        Label escHint = new Label("💡 Press ESC to exit • F11 for fullscreen");
        escHint.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 13));
        escHint.setTextFill(Color.web("#64748B"));

        Button exitBtn = createStyledButton("✕ Exit Application", "btn-danger");
        exitBtn.setPrefWidth(400); 
        exitBtn.setPrefHeight(50);
        exitBtn.setOnAction(e -> {
            if (showConfirmDialog("Exit Application", "Are you sure you want to exit?")) System.exit(0);
        });

        loginBox.getChildren().addAll(title, subtitle, spacer1, loginUserField, loginPassField, loginErrorLabel, loginBtn, signupBtn, exitBtn, escHint);
        transitionToView(loginBox); 
        animateEntrance(loginBox);
    }
    
    private void handleLogin() {
        String u = loginUserField.getText().trim();
        String p = loginPassField.getText().trim();
        if (u.isEmpty() || p.isEmpty()) {
            showLoginError("Please enter both username and password", true);
            shakeNode(loginUserField);
            return;
        }
        UserData user = DatabaseManager.authenticateUser(u, DatabaseManager.hashPassword(p));
        if (user != null) {
            userData = user; currentUser = u; currentUserId = user.userId;
            showMainAppView();
        } else {
            showLoginError("Invalid credentials. Please try again.", true);
            shakeNode(loginPassField);
        }
    }

    private void handleSignup() {
        String u = loginUserField.getText().trim();
        String p = loginPassField.getText().trim();
        if (u.length() < 3 || p.length() < 4) {
            showLoginError("Username: 3+ chars | Password: 4+ chars", true);
            return;
        }
        if (DatabaseManager.createUser(u, DatabaseManager.hashPassword(p))) {
            showLoginError("✓ Account created! You can now login.", false);
            loginPassField.clear();
        } else {
            showLoginError("Username already exists. Choose another.", true);
        }
    }

    private void showLoginError(String msg, boolean isError) {
        loginErrorLabel.setText(msg);
        loginErrorLabel.setStyle("-fx-font-size:14px;-fx-text-fill:" + (isError ? "#EF4444;" : "#00CC99;") + "-fx-font-weight:bold;");
        FadeTransition fade = new FadeTransition(Duration.millis(300), loginErrorLabel);
        fade.setFromValue(0); fade.setToValue(1); fade.play();
    }

    private void showMainAppView() {
        VBox leftColumn = new VBox(25);
        VBox searchSection = createSearchSection();
        VBox resultsCard = createResultsCard();
        VBox.setVgrow(resultsCard, Priority.ALWAYS);
        leftColumn.getChildren().addAll(searchSection, resultsCard);
        HBox.setHgrow(leftColumn, Priority.ALWAYS);
        
        VBox rightColumn = new VBox(20);
        rightColumn.setMinWidth(300); rightColumn.setMaxWidth(350);
        rightColumn.setAlignment(Pos.TOP_CENTER);
        
        VBox difficultySection = createDifficultySection();
        
        quizBtn = createStyledButton("🎯 Start Quiz!", "btn-secondary");
        quizBtn.setPrefSize(280, 60);
        quizBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        quizBtn.setDisable(true);
        quizBtn.setOnAction(e -> startQuizWithDifficulty(selectedDifficulty));
        
        VBox extraButtons = new VBox(10);
        extraButtons.setAlignment(Pos.CENTER);
        
        historyBtn = createStyledButton("📚 History", "btn-secondary");
        historyBtn.setPrefWidth(280);
        historyBtn.setOnAction(e -> showHistoryView());
        extraButtons.getChildren().add(historyBtn);
        
        if ("admin".equalsIgnoreCase(currentUser)) {
            adminBtn = createStyledButton("⚙️ Admin", "btn-primary");
            adminBtn.setPrefWidth(280);
            adminBtn.setOnAction(e -> showAdminView());
            extraButtons.getChildren().add(adminBtn);
        }

        logoutBtn = createStyledButton("🚪 Logout", "btn-danger");
        logoutBtn.setPrefWidth(280);
        logoutBtn.setOnAction(e -> performLogout());
        extraButtons.getChildren().add(logoutBtn);

        rightColumn.getChildren().addAll(difficultySection, quizBtn, extraButtons);
        
        HBox bodyLayout = new HBox(30);
        bodyLayout.setAlignment(Pos.TOP_CENTER);
        bodyLayout.getChildren().addAll(leftColumn, rightColumn);
        VBox.setVgrow(bodyLayout, Priority.ALWAYS);

        mainContent = new VBox(20);
        mainContent.setAlignment(Pos.TOP_CENTER);
        mainContent.setPadding(new Insets(20, 40, 40, 40));
        mainContent.setMaxWidth(1400);
        
        HBox header = createHeader();
        mainContent.getChildren().addAll(header, bodyLayout);

        transitionToView(mainContent);
        animateEntrance(mainContent);
    }

    private HBox createHeader() {
        HBox header = new HBox(15);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10));

        if (logoImage != null && !logoImage.isError()) {
            ImageView logoView = new ImageView(logoImage);
            logoView.setFitWidth(50); logoView.setFitHeight(50); logoView.setPreserveRatio(true);
            header.getChildren().add(logoView);
        }

        Label welcome = new Label("Welcome, " + currentUser + " 👋");
        welcome.setFont(Font.font("Segoe UI", FontWeight.BOLD, 26));
        welcome.setTextFill(Color.web("#00CC99"));
        header.getChildren().add(welcome);
        return header;
    }

    private VBox createSearchSection() {
        VBox section = new VBox(15); section.setAlignment(Pos.CENTER);
        HBox searchBox = new HBox(15); searchBox.setAlignment(Pos.CENTER);

        searchField = new TextField();
        searchField.setPromptText("Enter a topic (e.g., Quantum Physics)...");
        searchField.setPrefHeight(55);
        searchField.getStyleClass().add("text-field");
        searchField.setFont(Font.font("Segoe UI", 16));
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setOnAction(e -> performSearch());

        searchBtn = createStyledButton("🔍 SEARCH", "btn-primary");
        searchBtn.setPrefHeight(55); searchBtn.setPrefWidth(150);
        searchBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        searchBtn.setOnAction(e -> performSearch());

        searchBox.getChildren().addAll(searchField, searchBtn);
        section.getChildren().add(searchBox);
        return section;
    }

    private VBox createDifficultySection() {
        VBox difficultyCard = new VBox(20);
        difficultyCard.setAlignment(Pos.TOP_CENTER);
        difficultyCard.setPadding(new Insets(25));
        difficultyCard.setStyle("-fx-background-color: linear-gradient(135deg, rgba(0, 204, 153, 0.1), rgba(52, 152, 219, 0.1)); -fx-background-radius: 20; -fx-border-color: #00CC99; -fx-border-width: 2; -fx-border-radius: 20;");

        Label label = new Label("⚡ Select Difficulty");
        label.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        label.setTextFill(Color.web("#00CC99"));

        difficultyGroup = new ToggleGroup();
        difficultyOptionsBox = new VBox(15); difficultyOptionsBox.setAlignment(Pos.CENTER);

        String[][] difficulties = {{"Easy", "🌱", "#10B981", "Beginner"}, {"Moderate", "⚡", "#F59E0B", "Balanced"}, {"Hard", "🔥", "#EF4444", "Expert"}};
        for (String[] diff : difficulties) difficultyOptionsBox.getChildren().add(createDifficultyOption(diff[0], diff[1], diff[2], diff[3]));

        difficultyCard.getChildren().addAll(label, difficultyOptionsBox);
        return difficultyCard;
    }

    private VBox createDifficultyOption(String level, String emoji, String color, String description) {
        VBox box = new VBox(5); box.setAlignment(Pos.CENTER_LEFT); box.setPadding(new Insets(10, 15, 10, 15)); box.setPrefWidth(250);
        String baseStyle = "-fx-background-color: rgba(30, 41, 59, 0.6); -fx-background-radius: 12; -fx-border-color: " + color + "; -fx-border-width: 2; -fx-border-radius: 12; -fx-cursor: hand;";
        box.setStyle(baseStyle);

        HBox header = new HBox(10); header.setAlignment(Pos.CENTER_LEFT);
        Label emojiLabel = new Label(emoji); emojiLabel.setFont(Font.font(24));
        Label nameLabel = new Label(level); nameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16)); nameLabel.setTextFill(Color.web(color));
        header.getChildren().addAll(emojiLabel, nameLabel);

        Label descLabel = new Label(description); descLabel.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 11)); descLabel.setTextFill(Color.web("#94A3B8"));

        RadioButton radio = new RadioButton(); radio.setToggleGroup(difficultyGroup); radio.setUserData(level); radio.setVisible(false);
        if (level.equals("Moderate")) { radio.setSelected(true); box.setStyle(baseStyle.replace("rgba(30, 41, 59, 0.6)", "rgba(" + hexToRgb(color) + ", 0.2)")); }

        box.getChildren().addAll(header, descLabel, radio);
        box.setOnMouseClicked(e -> radio.setSelected(true));
        
        radio.selectedProperty().addListener((obs, wasSelected, isSelected) -> {
            if (isSelected) { selectedDifficulty = level; updateDifficultyBoxStyles(); }
        });
        
       
        box.setOnMouseEntered(e -> { 
            if(!radio.isSelected()) {
                box.setStyle(baseStyle + "-fx-background-color: rgba(" + hexToRgb(color) + ", 0.15);"); 
                ScaleTransition st = new ScaleTransition(Duration.millis(150), box); st.setToX(1.03); st.setToY(1.03); st.play();
            }
        });
        box.setOnMouseExited(e -> { 
            if(!radio.isSelected()) {
                box.setStyle(baseStyle); 
                ScaleTransition st = new ScaleTransition(Duration.millis(150), box); st.setToX(1); st.setToY(1); st.play();
            }
        });
        
        return box;
    }

    private void updateDifficultyBoxStyles() {
        String[][] difficulties = {{"Easy", "#10B981"}, {"Moderate", "#F59E0B"}, {"Hard", "#EF4444"}};
        for (int i = 0; i < difficultyOptionsBox.getChildren().size(); i++) {
            VBox box = (VBox) difficultyOptionsBox.getChildren().get(i);
            RadioButton radio = (RadioButton) box.getChildren().get(2);
            String color = difficulties[i][1];
            if (radio.isSelected()) box.setStyle("-fx-background-color: rgba(" + hexToRgb(color) + ", 0.25); -fx-background-radius: 12; -fx-border-color: " + color + "; -fx-border-width: 2; -fx-border-radius: 12; -fx-cursor: hand;");
            else box.setStyle("-fx-background-color: rgba(30, 41, 59, 0.6); -fx-background-radius: 12; -fx-border-color: " + color + "; -fx-border-width: 2; -fx-border-radius: 12; -fx-cursor: hand;");
        }
    }

    private String hexToRgb(String hex) {
        Color color = Color.web(hex);
        return (int)(color.getRed() * 255) + ", " + (int)(color.getGreen() * 255) + ", " + (int)(color.getBlue() * 255);
    }

    private VBox createResultsCard() {
        VBox card = new VBox(15);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(30));

        Label cardTitle = new Label("📖 Information");
        cardTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        cardTitle.setTextFill(Color.web("#00CC99"));

        resultTextFlow = new TextFlow();
        resultTextFlow.setPadding(new Insets(15));
        Text initialText = new Text("Enter a topic above and click SEARCH to begin.\n\nRead the summary here, then use the panel on the right to start a quiz!");
        initialText.setFill(Color.web("#94A3B8"));
        initialText.setFont(Font.font("Segoe UI", 16));
        resultTextFlow.getChildren().add(initialText);

        resultScrollPane = new ScrollPane(resultTextFlow);
        resultScrollPane.getStyleClass().add("scroll-pane");
        resultScrollPane.setFitToWidth(true);
        resultScrollPane.setFitToHeight(true);
        resultScrollPane.setStyle("-fx-background:transparent;-fx-background-color:rgba(30,41,59,0.5);-fx-border-radius:10;-fx-background-radius:10;-fx-padding:10;");
        VBox.setVgrow(resultScrollPane, Priority.ALWAYS);

        card.getChildren().addAll(cardTitle, resultScrollPane);
        return card;
    }

    
    private void performSearch() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) { shakeNode(searchField); return; }

        showLoadingSpinner(true);
        quizBtn.setDisable(true); searchBtn.setDisable(true);

        
        String difficultyContext = switch(selectedDifficulty) {
            case "Hard" -> "advanced, technical, and detailed summary exploring complex concepts";
            case "Easy" -> "simple, beginner-friendly summary explaining the basics";
            default -> "informative and balanced summary";
        };

        String prompt = "Write an " + difficultyContext + " about \"" + query + "\" (150-180 words). 5-6 clear sentences. NO markdown.";

        Task<String> task = new Task<>() {
            @Override protected String call() { return geminiClient.generateContent(prompt); }
        };

        task.setOnSucceeded(e -> {
            showLoadingSpinner(false);
            
           
            currentSummaryText = task.getValue();
            
            updateResultText(currentSummaryText, "#E2E8F0", false);
            quizBtn.setDisable(false); searchBtn.setDisable(false);
            DatabaseManager.addHistoryEntry(currentUserId, query, null, new SimpleDateFormat("MMM dd, HH:mm").format(new Date()));
            pulseNode(quizBtn);
        });

        task.setOnFailed(e -> {
            showLoadingSpinner(false);
            updateResultText("❌ Search error: " + task.getException().getMessage(), "#EF4444", true);
            searchBtn.setDisable(false); quizBtn.setDisable(false);
        });
        new Thread(task).start();
    }

    
    private void startQuizWithDifficulty(String difficulty) {
        if (currentSummaryText.isEmpty()) { showToast("⚠️ Please search for a topic first!", "#F59E0B"); return; }

        showLoadingSpinner(true);
        quizBtn.setDisable(true); quizBtn.setText("Generating...");

        Task<Void> task = new Task<>() {
            @Override protected Void call() {
                
                String prompt = String.format(
                    "Based strictly on this text: \"%s\"\n" +
                    "Generate 5 multiple-choice questions at %s difficulty. " +
                    "The answers MUST be found in the text provided. " +
                    "Format: 1. Q?\\nA) a\\nB) b\\nC) c\\nD) d\\nCorrect answer: C",
                    currentSummaryText, difficulty
                );
                
                String raw = geminiClient.generateContent(prompt);
                currentQuestions = parseQuestions(raw);
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            showLoadingSpinner(false);
            quizBtn.setText("🎯 Start Quiz!"); quizBtn.setDisable(false);
            if (currentQuestions.size() < 5) { showToast("❌ Failed to generate questions.", "#EF4444"); return; }
            currentQuestionIndex = 0; score = 0;
            showQuizQuestion();
        });

        task.setOnFailed(e -> {
            showLoadingSpinner(false); showToast("❌ Quiz generation failed.", "#EF4444");
            quizBtn.setText("🎯 Start Quiz!"); quizBtn.setDisable(false);
        });
        new Thread(task).start();
    }

    private List<Question> parseQuestions(String text) {
        List<Question> list = new ArrayList<>();
        String[] blocks = text.split("(?m)^\\s*\\d+\\.|\\n\\s*\\d+\\.");
        for (String block : blocks) {
            block = block.trim(); if (block.length() < 20) continue;
            String question = block.split("\\n[Aa]\\)")[0].trim();
            if (!question.endsWith("?")) question += "?";
            String a = "", b = "", c = "", d = "";
            String[] lines = block.split("\\n");
            for (String line : lines) {
                line = line.trim();
                if (line.startsWith("A)") || line.startsWith("a)")) a = line.substring(2).trim();
                else if (line.startsWith("B)") || line.startsWith("b)")) b = line.substring(2).trim();
                else if (line.startsWith("C)") || line.startsWith("c)")) c = line.substring(2).trim();
                else if (line.startsWith("D)") || line.startsWith("d)")) d = line.substring(2).trim();
            }
            String correct = "A";
            Matcher m = Pattern.compile("Correct answer[:\\s]+([A-D])", Pattern.CASE_INSENSITIVE).matcher(block);
            if (m.find()) correct = m.group(1).toUpperCase();
            if (!a.isEmpty()) list.add(new Question(question, a, b, c, d, correct));
        }
        return list;
    }

    private void showQuizQuestion() {
        if (currentQuestionIndex >= currentQuestions.size()) { showQuizResult(); return; }
        Question q = currentQuestions.get(currentQuestionIndex);

        VBox quizCard = new VBox(35);
        quizCard.setAlignment(Pos.TOP_CENTER);
        quizCard.setPadding(new Insets(50, 60, 50, 60));
        quizCard.setMaxWidth(1000);
        quizCard.setStyle("-fx-background-color: linear-gradient(135deg, rgba(30, 41, 59, 0.98), rgba(15, 23, 42, 0.98)); -fx-background-radius: 25; -fx-border-color: linear-gradient(to bottom right, #00CC99, #3498DB); -fx-border-width: 3; -fx-border-radius: 25; -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.5), 30, 0.4, 0, 10);");
        currentQuizCard = quizCard;

        HBox topRow = new HBox(); topRow.setAlignment(Pos.CENTER);
        Button backBtn = new Button("← Exit Quiz");
        backBtn.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 14));
        backBtn.setStyle("-fx-background-color: rgba(239, 68, 68, 0.2); -fx-text-fill: #EF4444; -fx-background-radius: 10; -fx-border-color: #EF4444; -fx-border-width: 2; -fx-border-radius: 10; -fx-padding: 10 20; -fx-cursor: hand;");
        backBtn.setOnAction(e -> { if (showConfirmDialog("Exit Quiz", "Are you sure you want to exit?")) resetToSearchMode(); });

        HBox progressBox = new HBox(8); progressBox.setAlignment(Pos.CENTER);
        for (int i = 0; i < 5; i++) {
            Circle dot = new Circle(8);
            if (i < currentQuestionIndex) dot.setFill(Color.web("#10B981"));
            else if (i == currentQuestionIndex) { dot.setFill(Color.web("#00CC99")); ScaleTransition pulse = new ScaleTransition(Duration.millis(800), dot); pulse.setToX(1.3); pulse.setToY(1.3); pulse.setCycleCount(Timeline.INDEFINITE); pulse.setAutoReverse(true); pulse.play(); }
            else dot.setFill(Color.web("#334155"));
            progressBox.getChildren().add(dot);
        }

        topRow.getChildren().addAll(backBtn, new Region(), progressBox, new Region());
        HBox.setHgrow(topRow.getChildren().get(1), Priority.ALWAYS); HBox.setHgrow(topRow.getChildren().get(3), Priority.ALWAYS);

        Label qNum = new Label("Question " + (currentQuestionIndex + 1) + " / 5");
        qNum.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18)); qNum.setTextFill(Color.web("#94A3B8"));
        qNum.setStyle("-fx-background-color: rgba(0, 204, 153, 0.1); -fx-padding: 8 20; -fx-background-radius: 20; -fx-border-color: #00CC99; -fx-border-width: 1.5; -fx-border-radius: 20;");

        Label qText = new Label(q.question);
        qText.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 28)); qText.setTextFill(Color.web("#F1F5F9")); qText.setWrapText(true); qText.setMaxWidth(900);
        qText.setStyle("-fx-padding: 20 0; -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.3), 2, 0.1, 0, 1);");

        VBox optionsBox = new VBox(18); optionsBox.setAlignment(Pos.CENTER); optionsBox.setMaxWidth(900);
        String[] opts = {q.a, q.b, q.c, q.d}; char[] letters = {'A', 'B', 'C', 'D'};
        List<Button> optionButtons = new ArrayList<>();

        for (int i = 0; i < 4; i++) {
            Button optBtn = createSolidQuizOption((i+1) + ". " + letters[i] + ") " + opts[i], letters[i], q.correct, optionsBox);
            optionsBox.getChildren().add(optBtn);
            optionButtons.add(optBtn);
            
            
            optBtn.setOpacity(0); optBtn.setTranslateX(-30);
            FadeTransition ft = new FadeTransition(Duration.millis(400), optBtn); ft.setToValue(1); ft.setDelay(Duration.millis(100 * i));
            TranslateTransition tt = new TranslateTransition(Duration.millis(400), optBtn); tt.setToX(0); tt.setDelay(Duration.millis(100 * i));
            new ParallelTransition(ft, tt).play();
        }

        Label keyHint = new Label("💡 Press 1-4 on your keyboard to select");
        keyHint.setTextFill(Color.web("#64748B")); keyHint.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 15)); keyHint.setStyle("-fx-font-style: italic;");

        quizCard.getChildren().addAll(topRow, qNum, qText, optionsBox, keyHint);
        quizCard.setFocusTraversable(true);
        quizCard.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DIGIT1 || e.getCode() == KeyCode.NUMPAD1) optionButtons.get(0).fire();
            else if (e.getCode() == KeyCode.DIGIT2 || e.getCode() == KeyCode.NUMPAD2) optionButtons.get(1).fire();
            else if (e.getCode() == KeyCode.DIGIT3 || e.getCode() == KeyCode.NUMPAD3) optionButtons.get(2).fire();
            else if (e.getCode() == KeyCode.DIGIT4 || e.getCode() == KeyCode.NUMPAD4) optionButtons.get(3).fire();
        });

        transitionToView(quizCard); animateQuizEntrance(quizCard);
        quizCard.requestFocus();
    }

    private Button createSolidQuizOption(String text, char choice, String correct, VBox container) {
        Button btn = new Button(text);
        btn.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 18)); btn.setTextFill(Color.WHITE);
        btn.setMaxWidth(Double.MAX_VALUE); btn.setWrapText(true);
        
        String normalStyle = "-fx-background-color: #334155; -fx-background-radius: 12; -fx-padding: 20 25; -fx-alignment: center-left; -fx-cursor: hand; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 5, 0.2, 0, 2);";
        String hoverStyle = "-fx-background-color: #475569; -fx-background-radius: 12; -fx-padding: 20 25; -fx-alignment: center-left; -fx-cursor: hand; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 8, 0.2, 0, 3);";
        
        btn.setStyle(normalStyle);

        btn.setOnMouseEntered(e -> {
            if (!btn.isDisabled()) {
                btn.setStyle(hoverStyle);
                ScaleTransition st = new ScaleTransition(Duration.millis(100), btn); st.setToX(1.02); st.setToY(1.02); st.play();
            }
        });

        btn.setOnMouseExited(e -> {
            if (!btn.isDisabled()) {
                btn.setStyle(normalStyle);
                ScaleTransition st = new ScaleTransition(Duration.millis(100), btn); st.setToX(1); st.setToY(1); st.play();
            }
        });

        btn.setOnAction(e -> {
            container.getChildren().forEach(n -> n.setDisable(true));
            if (String.valueOf(choice).equals(correct)) {
                btn.setStyle("-fx-background-color: #10B981; -fx-background-radius: 12; -fx-padding: 20 25; -fx-alignment: center-left; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 10, 0.2, 0, 2);");
                score++; showModernQuizFeedback("✓ Correct!", true, btn);
            } else {
                btn.setStyle("-fx-background-color: #EF4444; -fx-background-radius: 12; -fx-padding: 20 25; -fx-alignment: center-left; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 10, 0.2, 0, 2);");
                showModernQuizFeedback("✗ Incorrect! Answer: " + correct, false, btn);
            }
            TranslateTransition shake = new TranslateTransition(Duration.millis(50), btn); shake.setByX(5); shake.setCycleCount(4); shake.setAutoReverse(true); shake.play();
            PauseTransition pause = new PauseTransition(Duration.millis(2200));
            pause.setOnFinished(ev -> { currentQuestionIndex++; showQuizQuestion(); });
            pause.play();
        });
        return btn;
    }

    private void showModernQuizFeedback(String message, boolean correct, Button sourceBtn) {
        VBox feedbackBox = new VBox(15); feedbackBox.setAlignment(Pos.CENTER); feedbackBox.setPadding(new Insets(25, 40, 25, 40));
        feedbackBox.setStyle("-fx-background-color: linear-gradient(135deg, " + (correct ? "#10B981" : "#EF4444") + ", " + (correct ? "#059669" : "#DC2626") + "); -fx-background-radius: 18; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 25, 0.4, 0, 8);");

        Label icon = new Label(correct ? "✓" : "✗"); icon.setFont(Font.font("Segoe UI", FontWeight.BOLD, 48)); icon.setTextFill(Color.WHITE);
        Label feedback = new Label(message); feedback.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20)); feedback.setTextFill(Color.WHITE); feedback.setWrapText(true); feedback.setMaxWidth(500); feedback.setAlignment(Pos.CENTER);
        feedbackBox.getChildren().addAll(icon, feedback);

        StackPane overlay = new StackPane(feedbackBox); overlay.setAlignment(Pos.CENTER); overlay.setPadding(new Insets(20)); overlay.setMouseTransparent(true);
        root.getChildren().add(overlay);

        feedbackBox.setOpacity(0); feedbackBox.setScaleX(0.5); feedbackBox.setScaleY(0.5);
        FadeTransition ft = new FadeTransition(Duration.millis(200), feedbackBox); ft.setToValue(1);
        ScaleTransition st = new ScaleTransition(Duration.millis(200), feedbackBox); st.setToX(1); st.setToY(1);
        new ParallelTransition(ft, st).play();

        PauseTransition pause = new PauseTransition(Duration.millis(1500));
        pause.setOnFinished(e -> root.getChildren().remove(overlay));
        pause.play();
    }

    private void showQuizResult() {
        VBox resultBox = new VBox(40); resultBox.setAlignment(Pos.CENTER); resultBox.setPadding(new Insets(70, 80, 70, 80)); resultBox.setMaxWidth(700);
        resultBox.setStyle("-fx-background-color: linear-gradient(135deg, rgba(30, 41, 59, 0.98), rgba(15, 23, 42, 0.98)); -fx-background-radius: 30; -fx-border-color: linear-gradient(to bottom right, " + (score == 5 ? "#F59E0B, #EAB308" : score >= 3 ? "#00CC99, #3498DB" : "#3498DB, #2980B9") + "); -fx-border-width: 4; -fx-border-radius: 30; -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.6), 40, 0.5, 0, 15);");

        StackPane emojiContainer = new StackPane();
        Circle emojiGlow = new Circle(70); emojiGlow.setFill(Color.web(score == 5 ? "#F59E0B" : score >= 3 ? "#00CC99" : "#3498DB", 0.2));
        Label emojiLabel = new Label(score == 5 ? "🏆" : score >= 3 ? "🎉" : "📚"); emojiLabel.setFont(Font.font(100));
        emojiContainer.getChildren().addAll(emojiGlow, emojiLabel);

        ScaleTransition ep = new ScaleTransition(Duration.millis(1500), emojiLabel); ep.setToX(1.15); ep.setToY(1.15); ep.setCycleCount(Timeline.INDEFINITE); ep.setAutoReverse(true); ep.play();
        
        Label header = new Label(score == 5 ? "PERFECT SCORE!" : score >= 3 ? "Great Job!" : "Keep Learning!");
        header.setFont(Font.font("Segoe UI", FontWeight.BOLD, 42)); header.setTextFill(Color.web(score == 5 ? "#F59E0B" : score >= 3 ? "#00CC99" : "#3498DB"));
        
        Label scoreLabel = new Label("Score: " + score + " / 5"); scoreLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28)); scoreLabel.setTextFill(Color.WHITE);

        Button continueBtn = createStyledButton("Continue", "btn-primary"); continueBtn.setPrefSize(200, 50);
        continueBtn.setOnAction(e -> {
            DatabaseManager.addHistoryEntry(currentUserId, searchField.getText(), score, new SimpleDateFormat("MMM dd, HH:mm").format(new Date()));
            resetToSearchMode();
        });

        resultBox.getChildren().addAll(emojiContainer, header, scoreLabel, continueBtn);
        transitionToView(resultBox); animateEntrance(resultBox);
    }

    private void resetToSearchMode() {
        currentQuestions.clear(); currentQuestionIndex = 0; score = 0; currentQuizCard = null;
        if(quizBtn != null) { quizBtn.setText("🎯 Start Quiz!"); quizBtn.setDisable(false); }
        showMainAppView();
    }

    

    private void showAdminView() {
        VBox adminBox = new VBox(25);
        adminBox.getStyleClass().add("card");
        adminBox.setPadding(new Insets(40));
        adminBox.setMaxWidth(900);
        adminBox.setMaxHeight(700);
        adminBox.setAlignment(Pos.TOP_CENTER);
        
        HBox header = new HBox(15);
        header.setAlignment(Pos.CENTER_LEFT);
        Label icon = new Label("⚙️");
        icon.setFont(Font.font("Segoe UI", 40));
        
        VBox titles = new VBox(5);
        Label title = new Label("Admin Dashboard");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 32));
        title.setTextFill(Color.web("#00CC99"));
        Label subtitle = new Label("Manage users and view activity logs");
        subtitle.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 14));
        subtitle.setTextFill(Color.web("#94A3B8"));
        titles.getChildren().addAll(title, subtitle);
        header.getChildren().addAll(icon, titles);

        HBox searchContainer = new HBox(10);
        searchContainer.setAlignment(Pos.CENTER);
        
        adminUserSearchField = new TextField();
        adminUserSearchField.setPromptText("🔍 Search users by name...");
        adminUserSearchField.setPrefHeight(50);
        adminUserSearchField.getStyleClass().add("text-field");
        HBox.setHgrow(adminUserSearchField, Priority.ALWAYS);
        adminUserSearchField.textProperty().addListener((o, ol, nv) -> updateAdminUserList(nv.trim()));
        searchContainer.getChildren().add(adminUserSearchField);

        adminUsersList = new VBox(15);
        adminUsersList.setPadding(new Insets(10));
        ScrollPane scroll = new ScrollPane(adminUsersList);
        scroll.getStyleClass().add("scroll-pane");
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background:transparent; -fx-background-color:transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        updateAdminUserList("");

        Button back = createStyledButton("← Return to Dashboard", "btn-secondary");
        back.setPrefWidth(Double.MAX_VALUE);
        back.setOnAction(e -> showMainAppView());

        adminBox.getChildren().addAll(header, searchContainer, scroll, back);
        transitionToView(adminBox); animateEntrance(adminBox);
    }

    private void updateAdminUserList(String filter) {
        adminUsersList.getChildren().clear();
        List<String> users = DatabaseManager.getAllUsernames();
        int delay = 0;
        for (String u : users) {
            if (!filter.isEmpty() && !u.toLowerCase().contains(filter.toLowerCase())) continue;
            if (u.equalsIgnoreCase("admin") && currentUser.equalsIgnoreCase("admin")) continue;

            VBox userCard = createAdminUserCard(u);
            userCard.setOpacity(0); userCard.setTranslateX(-20);
            
            FadeTransition ft = new FadeTransition(Duration.millis(300), userCard); ft.setToValue(1); ft.setDelay(Duration.millis(delay));
            TranslateTransition tt = new TranslateTransition(Duration.millis(300), userCard); tt.setToX(0); tt.setDelay(Duration.millis(delay));
            new ParallelTransition(ft, tt).play();
            
            adminUsersList.getChildren().add(userCard);
            delay += 50;
        }
        if (adminUsersList.getChildren().isEmpty()) {
            Label empty = new Label("No users found matching \"" + filter + "\"");
            empty.setTextFill(Color.web("#64748B")); empty.setFont(Font.font("Segoe UI", 16));
            adminUsersList.getChildren().add(empty);
        }
    }

    private VBox createAdminUserCard(String u) {
        VBox card = new VBox(0); 
        card.setStyle("-fx-background-color: rgba(30, 41, 59, 0.6); -fx-background-radius: 12; -fx-border-color: #334155; -fx-border-width: 1; -fx-border-radius: 12;");
        
        HBox row = new HBox(15);
        row.setAlignment(Pos.CENTER_LEFT); row.setPadding(new Insets(15)); row.setCursor(javafx.scene.Cursor.HAND);
        
        StackPane avatarObj = new StackPane();
        Circle bg = new Circle(20, Color.web("#00CC99"));
        Label initial = new Label(u.substring(0, 1).toUpperCase());
        initial.setTextFill(Color.WHITE); initial.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        avatarObj.getChildren().addAll(bg, initial);

        Label name = new Label(u);
        name.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16)); name.setTextFill(Color.WHITE);
        
        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);

        Button historyBtn = new Button("📜 History");
        historyBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #38BDF8; -fx-border-color: #38BDF8; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand;");
        
        Button delBtn = new Button("🗑 Delete");
        delBtn.setStyle("-fx-background-color: rgba(239, 68, 68, 0.15); -fx-text-fill: #EF4444; -fx-background-radius: 8; -fx-cursor: hand;");

        row.getChildren().addAll(avatarObj, name, spacer, historyBtn, delBtn);

        VBox historyContainer = new VBox(10);
        historyContainer.setPadding(new Insets(0, 15, 15, 15));
        historyContainer.setVisible(false); historyContainer.setManaged(false);
        historyContainer.setStyle("-fx-background-color: rgba(15, 23, 42, 0.3); -fx-background-radius: 0 0 12 12;");

        delBtn.setOnAction(e -> {
            e.consume();
            if(showConfirmDialog("Delete User", "Permanently delete user '" + u + "'?")) {
                DatabaseManager.deleteUser(u);
                updateAdminUserList(adminUserSearchField.getText());
            }
        });

        Runnable toggleHistory = () -> {
            boolean isExpanded = historyContainer.isVisible();
            if (!isExpanded) {
                historyContainer.getChildren().clear();
                Label load = new Label("Loading history..."); load.setTextFill(Color.GRAY);
                historyContainer.getChildren().add(load);
                
                
                int targetId = DatabaseManager.getUserId(u); 
                List<UserData.HistoryEntry> history = DatabaseManager.loadUserHistory(targetId);
                
                historyContainer.getChildren().clear();
                if (history.isEmpty()) {
                    Label noData = new Label("No quiz history found.");
                    noData.setTextFill(Color.web("#94A3B8")); noData.setPadding(new Insets(10));
                    historyContainer.getChildren().add(noData);
                } else {
                    HBox hHeader = new HBox(10);
                    Label dH = new Label("Date"); dH.setPrefWidth(120); dH.setTextFill(Color.web("#00CC99")); dH.setStyle("-fx-font-weight:bold;");
                    Label tH = new Label("Topic"); tH.setPrefWidth(200); tH.setTextFill(Color.web("#00CC99")); tH.setStyle("-fx-font-weight:bold;");
                    Label sH = new Label("Score"); sH.setTextFill(Color.web("#00CC99")); sH.setStyle("-fx-font-weight:bold;");
                    hHeader.getChildren().addAll(dH, tH, sH); hHeader.setPadding(new Insets(0,0,5,0));
                    historyContainer.getChildren().add(hHeader);

                    for (UserData.HistoryEntry entry : history) {
                        HBox item = new HBox(10); item.setPadding(new Insets(5));
                        item.setStyle("-fx-border-color: rgba(255,255,255,0.1); -fx-border-width: 0 0 1 0;");
                        Label d = new Label(entry.timestamp); d.setPrefWidth(120); d.setTextFill(Color.web("#CBD5E1"));
                        Label t = new Label(entry.topic); t.setPrefWidth(200); t.setTextFill(Color.WHITE);
                        Label s = new Label(entry.score != null ? entry.score + "/5" : "-"); s.setTextFill(entry.score != null && entry.score >= 3 ? Color.web("#10B981") : Color.web("#EF4444"));
                        item.getChildren().addAll(d, t, s);
                        historyContainer.getChildren().add(item);
                    }
                }
                
                historyContainer.setVisible(true); historyContainer.setManaged(true);
                card.setStyle("-fx-background-color: rgba(30, 41, 59, 0.8); -fx-background-radius: 12; -fx-border-color: #00CC99; -fx-border-width: 1; -fx-border-radius: 12;");
                historyBtn.setText("▼ Close");
                FadeTransition ft = new FadeTransition(Duration.millis(300), historyContainer); ft.setFromValue(0); ft.setToValue(1); ft.play();
            } else {
                historyContainer.setVisible(false); historyContainer.setManaged(false);
                card.setStyle("-fx-background-color: rgba(30, 41, 59, 0.6); -fx-background-radius: 12; -fx-border-color: #334155; -fx-border-width: 1; -fx-border-radius: 12;");
                historyBtn.setText("📜 History");
            }
        };

        historyBtn.setOnAction(e -> toggleHistory.run());
        row.setOnMouseClicked(e -> toggleHistory.run()); 

        row.setOnMouseEntered(e -> {
            if (!historyContainer.isVisible()) {
                card.setStyle("-fx-background-color: rgba(30, 41, 59, 0.8); -fx-background-radius: 12; -fx-border-color: #475569; -fx-border-width: 1; -fx-border-radius: 12;");
                ScaleTransition st = new ScaleTransition(Duration.millis(150), avatarObj); st.setToX(1.1); st.setToY(1.1); st.play();
            }
        });
        row.setOnMouseExited(e -> {
            if (!historyContainer.isVisible()) {
                card.setStyle("-fx-background-color: rgba(30, 41, 59, 0.6); -fx-background-radius: 12; -fx-border-color: #334155; -fx-border-width: 1; -fx-border-radius: 12;");
                ScaleTransition st = new ScaleTransition(Duration.millis(150), avatarObj); st.setToX(1); st.setToY(1); st.play();
            }
        });

        card.getChildren().addAll(row, historyContainer);
        return card;
    }

    private void showHistoryView() {
        VBox historyBox = new VBox(20); historyBox.getStyleClass().add("card"); historyBox.setPadding(new Insets(40)); historyBox.setMaxWidth(900); historyBox.setAlignment(Pos.TOP_CENTER);
        Label title = new Label("📚 Your History"); title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 32)); title.setTextFill(Color.web("#00CC99"));
        
        historySearchField = new TextField(); historySearchField.setPromptText("🔍 Filter..."); historySearchField.setPrefHeight(45); historySearchField.getStyleClass().add("text-field");
        historySearchField.textProperty().addListener((obs, old, nv) -> updateHistoryList(nv.trim()));
        
        historyEntriesList = new VBox(15); updateHistoryList("");
        ScrollPane scroll = new ScrollPane(historyEntriesList); scroll.getStyleClass().add("scroll-pane"); scroll.setFitToWidth(true); VBox.setVgrow(scroll, Priority.ALWAYS);
        
        Button backBtn = createStyledButton("← Back", "btn-secondary"); backBtn.setOnAction(e -> showMainAppView());
        historyBox.getChildren().addAll(title, historySearchField, scroll, backBtn);
        transitionToView(historyBox); animateEntrance(historyBox);
    }

    private void updateHistoryList(String filter) {
        historyEntriesList.getChildren().clear();
        List<UserData.HistoryEntry> history = DatabaseManager.loadUserHistory(currentUserId);
        if(!filter.isEmpty()) history = history.stream().filter(e -> e.topic.toLowerCase().contains(filter.toLowerCase())).toList();
        if(history.isEmpty()) { Label l = new Label("No history found."); l.setTextFill(Color.web("#94A3B8")); historyEntriesList.getChildren().add(l); }
        else for(UserData.HistoryEntry entry : history) historyEntriesList.getChildren().add(createHistoryEntry(entry));
    }

    private HBox createHistoryEntry(UserData.HistoryEntry entry) {
        HBox box = new HBox(15); box.setPadding(new Insets(15)); box.setStyle("-fx-background-color:rgba(38,55,71,0.8); -fx-background-radius:12; -fx-border-color:#00CC99;");
        VBox info = new VBox(5); HBox.setHgrow(info, Priority.ALWAYS);
        info.getChildren().addAll(new Label(entry.topic), new Label(entry.score != null ? "Score: " + entry.score : "Search"));
        
        HBox btns = new HBox(10);
        if (entry.score != null) {
            Button retake = createStyledButton("Retake", "btn-primary btn-small");
            retake.setOnAction(e -> {
                showMainAppView();
                PauseTransition pt = new PauseTransition(Duration.millis(100));
                pt.setOnFinished(ev -> { searchField.setText(entry.topic); startQuizWithDifficulty(selectedDifficulty); });
                pt.play();
            });
            btns.getChildren().add(retake);
        }
        
        Button review = createStyledButton("Review", "btn-secondary btn-small");
        review.setOnAction(e -> { showMainAppView(); PauseTransition pt = new PauseTransition(Duration.millis(100)); pt.setOnFinished(ev -> { searchField.setText(entry.topic); performSearch(); }); pt.play(); });
        
        Button del = createStyledButton("Del", "btn-danger btn-small");
        del.setOnAction(e -> { if(showConfirmDialog("Delete", "Delete entry?")) { if(DatabaseManager.deleteHistoryEntry(currentUserId, entry.topic, entry.timestamp)) updateHistoryList(""); }});
        
        btns.getChildren().addAll(review, del);
        box.getChildren().addAll(info, btns);
        return box;
    }

    private void showLoadingSpinner(boolean show) {
        if (show) { 
            if (loadingSpinner == null) { loadingSpinner = new ProgressIndicator(); loadingSpinner.setMaxSize(50, 50); loadingSpinner.setStyle("-fx-progress-color: #00CC99;"); }
            StackPane sp = new StackPane(loadingSpinner); sp.setAlignment(Pos.CENTER); sp.prefHeightProperty().bind(resultScrollPane.heightProperty());
            resultScrollPane.setContent(sp); 
        } else resultScrollPane.setContent(resultTextFlow);
    }

    private void updateResultText(String text, String color, boolean isLoading) {
        resultTextFlow.getChildren().clear();
        Text t = new Text(text); t.setFill(Color.web(color)); t.setFont(Font.font("Segoe UI", 16));
        resultTextFlow.getChildren().add(t);
    }

    private void showToast(String message, String color) {
        Label toast = new Label(message); 
        toast.setStyle("-fx-background-color:" + color + "; -fx-padding:15 25; -fx-background-radius:10; -fx-text-fill:white;");
        StackPane pane = new StackPane(toast); 
        pane.setAlignment(Pos.BOTTOM_CENTER); 
        pane.setPadding(new Insets(0,0,50,0)); 
        pane.setMouseTransparent(true);
        
        root.getChildren().add(pane); 
        toast.setOpacity(0); 
        toast.setTranslateY(20);
        
        FadeTransition f = new FadeTransition(Duration.millis(300), toast); 
        f.setToValue(1);
        TranslateTransition t = new TranslateTransition(Duration.millis(300), toast); 
        t.setToY(0);
        ParallelTransition entrance = new ParallelTransition(f, t);
        entrance.play();
        
        
        PauseTransition pause = new PauseTransition(Duration.seconds(2));
        pause.setOnFinished(e -> {
            FadeTransition fadeOut = new FadeTransition(Duration.millis(300), toast);
            fadeOut.setToValue(0);
            fadeOut.setOnFinished(ev -> root.getChildren().remove(pane));
            fadeOut.play();
        });
        pause.play();
    }
    private void performLogout() { currentUser = null; userData = null; showLoginView(); }
    
    private Button createStyledButton(String text, String classes) { 
        Button btn = new Button(text); btn.getStyleClass().addAll(classes.split(" ")); 
        btn.setOnMouseEntered(e -> { ScaleTransition st = new ScaleTransition(Duration.millis(150), btn); st.setToX(1.05); st.setToY(1.05); st.play(); });
        btn.setOnMouseExited(e -> { ScaleTransition st = new ScaleTransition(Duration.millis(150), btn); st.setToX(1); st.setToY(1); st.play(); });
        return btn; 
    }

    private void transitionToView(Region view) {
        if (root.getChildren().size() > 2) {
            Region old = (Region) root.getChildren().get(2);
            FadeTransition f = new FadeTransition(Duration.millis(200), old); f.setToValue(0);
            f.setOnFinished(e -> { root.getChildren().remove(2); root.getChildren().add(2, view); }); f.play();
        } else root.getChildren().add(2, view);
    }
    
    private void animateEntrance(Region node) {
        node.setOpacity(0); node.setTranslateY(30);
        FadeTransition f = new FadeTransition(Duration.millis(500), node); f.setToValue(1);
        TranslateTransition t = new TranslateTransition(Duration.millis(500), node); t.setToY(0);
        new ParallelTransition(f, t).play();
    }
    
    private void animateQuizEntrance(Region node) {
        node.setOpacity(0); node.setScaleX(0.9); node.setScaleY(0.9);
        FadeTransition f = new FadeTransition(Duration.millis(400), node); f.setToValue(1);
        ScaleTransition s = new ScaleTransition(Duration.millis(400), node); s.setToX(1.0); s.setToY(1.0); s.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(f, s).play();
    }

    private void shakeNode(Region node) { TranslateTransition t = new TranslateTransition(Duration.millis(50), node); t.setByX(10); t.setCycleCount(6); t.setAutoReverse(true); t.play(); }
    private void pulseNode(Button node) { ScaleTransition s = new ScaleTransition(Duration.millis(200), node); s.setToX(1.1); s.setToY(1.1); s.setCycleCount(2); s.setAutoReverse(true); s.play(); }

    public static void main(String[] args) {
        if (DatabaseManager.getAllUsernames().isEmpty()) DatabaseManager.createUser("admin", DatabaseManager.hashPassword("password"));
        launch(args);
    }
}