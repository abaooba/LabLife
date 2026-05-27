package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.App;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class ClubQuizController implements Initializable {

    private static final Path SAVE_FILE =
            Path.of(System.getProperty("user.home"), ".lablife", "club-quiz-results.json");
    private static final DateTimeFormatter DISPLAY_FMT =
            DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a");

    @FXML private BorderPane rootPane;

    private final List<ClubQuizScorer.Question> questions = ClubQuizData.questions();
    private final List<ClubQuizScorer.Club> clubs = ClubQuizData.clubs();
    private final List<Integer> selectedAnswers = new ArrayList<>();
    private final Random random = new Random();

    private Runnable onBack;
    private int questionIndex = -1;
    private TextField nameField;
    private String studentName = "";
    private List<ClubQuizScorer.Result> latestResults = List.of();

    public void setOnBack(Runnable callback) {
        this.onBack = callback;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        while (selectedAnswers.size() < questions.size()) selectedAnswers.add(null);
        buildHeader();
        renderIntro();
    }

    private void buildHeader() {
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(12, 20, 12, 20));
        header.setStyle("-fx-background-color: #800000;");

        Button back = new Button("← Home");
        back.setOnAction(e -> {
            if (onBack != null) onBack.run();
        });
        back.setStyle("-fx-background-color: rgba(0,0,0,0.2); -fx-text-fill: white;"
                + "-fx-font-size: 12; -fx-padding: 6 14; -fx-background-radius: 4; -fx-cursor: hand;");

        Label title = new Label("LabLife");
        title.setStyle("-fx-text-fill: white; -fx-font-size: 19; -fx-font-weight: bold;");
        Label section = new Label("/ Club Match Quiz");
        section.setStyle("-fx-text-fill: #ffcccc; -fx-font-size: 13;");
        header.getChildren().addAll(back, title, section);
        rootPane.setTop(header);
    }

    private void renderIntro() {
        VBox card = baseCard(22);
        card.setMaxWidth(760);

        Label eyebrow = new Label("NEW STUDENT ONBOARDING");
        eyebrow.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: #9e1b32;");

        Label title = new Label("Find clubs that actually fit you");
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 30; -fx-font-weight: bold; -fx-text-fill: #222222;");

        Label body = new Label("Answer a few quick questions about your interests, social style, goals, and time. LabLife will suggest communities you may genuinely enjoy.");
        body.setWrapText(true);
        body.setStyle("-fx-font-size: 14; -fx-text-fill: #555555; -fx-line-spacing: 3;");

        nameField = new TextField(studentName);
        nameField.setPromptText("Your name (optional)");
        nameField.setStyle(inputStyle());

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button saved = secondaryButton("View saved result");
        saved.setOnAction(e -> showSavedResult());
        Button start = primaryButton("Start quiz");
        start.setOnAction(e -> {
            studentName = nameField.getText() == null ? "" : nameField.getText().trim();
            questionIndex = 0;
            renderQuestion(true);
        });
        actions.getChildren().addAll(saved, start);

        card.getChildren().addAll(eyebrow, title, body, nameField, actions);
        setCenter(card, true);
    }

    private void renderQuestion(boolean forward) {
        ClubQuizScorer.Question q = questions.get(questionIndex);
        VBox wrap = new VBox(18);
        wrap.setAlignment(Pos.TOP_CENTER);
        wrap.setPadding(new Insets(26, 36, 30, 36));

        HBox top = new HBox(12);
        top.setAlignment(Pos.CENTER_LEFT);
        Button backHome = secondaryButton("Back");
        backHome.setOnAction(e -> {
            if (questionIndex <= 0) renderIntro();
            else {
                questionIndex--;
                renderQuestion(false);
            }
        });
        Label count = new Label("Question " + (questionIndex + 1) + " of " + questions.size());
        count.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: #800000;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        ProgressBar progress = new ProgressBar((double) (questionIndex + 1) / questions.size());
        progress.setPrefWidth(220);
        progress.setStyle("-fx-accent: #800000;");
        top.getChildren().addAll(backHome, count, spacer, progress);

        VBox card = baseCard(18);
        card.setMaxWidth(820);
        Label prompt = new Label(q.prompt());
        prompt.setWrapText(true);
        prompt.setStyle("-fx-font-size: 24; -fx-font-weight: bold; -fx-text-fill: #222222;");

        VBox answers = new VBox(10);
        for (int i = 0; i < q.answers().size(); i++) {
            answers.getChildren().add(answerButton(q.answers().get(i), i));
        }

        HBox nav = new HBox(10);
        nav.setAlignment(Pos.CENTER_RIGHT);
        Button previous = secondaryButton("Back");
        previous.setDisable(questionIndex == 0);
        previous.setOnAction(e -> {
            questionIndex--;
            renderQuestion(false);
        });
        Button next = primaryButton(questionIndex == questions.size() - 1 ? "See results" : "Next");
        next.setDisable(selectedAnswers.get(questionIndex) == null);
        next.setOnAction(e -> {
            if (questionIndex == questions.size() - 1) showLoadingThenResults();
            else {
                questionIndex++;
                renderQuestion(true);
            }
        });
        nav.getChildren().addAll(previous, next);

        card.getChildren().addAll(prompt, answers, nav);
        wrap.getChildren().addAll(top, card);
        setCenter(wrap, forward);
    }

    private Button answerButton(ClubQuizScorer.Answer answer, int answerIndex) {
        boolean selected = selectedAnswers.get(questionIndex) != null && selectedAnswers.get(questionIndex) == answerIndex;
        Button button = new Button(answer.label());
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setWrapText(true);
        button.setStyle(answerStyle(selected));
        button.setOnAction(e -> {
            selectedAnswers.set(questionIndex, answerIndex);
            renderQuestion(true);
        });
        button.setOnMouseEntered(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(120), button);
            st.setToX(1.015);
            st.setToY(1.015);
            st.play();
        });
        button.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(120), button);
            st.setToX(1.0);
            st.setToY(1.0);
            st.play();
        });
        return button;
    }

    private void showLoadingThenResults() {
        VBox loading = new VBox(14);
        loading.setAlignment(Pos.CENTER);
        loading.setPadding(new Insets(80));
        ProgressBar bar = new ProgressBar();
        bar.setPrefWidth(260);
        bar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
        bar.setStyle("-fx-accent: #800000;");
        Label label = new Label("Finding your best club communities...");
        label.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #800000;");
        loading.getChildren().addAll(label, bar);
        setCenter(loading, true);

        PauseTransition pause = new PauseTransition(Duration.millis(850));
        pause.setOnFinished(e -> renderResults());
        pause.play();
    }

    private void renderResults() {
        latestResults = ClubQuizScorer.score(clubs, selectedAnswerObjects());
        saveResult();

        VBox content = new VBox(18);
        content.setPadding(new Insets(26, 36, 36, 36));

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox headerText = new VBox(3);
        Label title = new Label(greeting() + "Your top club matches");
        title.setStyle("-fx-font-size: 28; -fx-font-weight: bold; -fx-text-fill: #800000;");
        Label subtitle = new Label(profileLine());
        subtitle.setWrapText(true);
        subtitle.setStyle("-fx-font-size: 13; -fx-text-fill: #555555;");
        headerText.getChildren().addAll(title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button surprise = secondaryButton("Surprise me");
        surprise.setOnAction(e -> showSurpriseClub());
        Button retake = primaryButton("Retake quiz");
        retake.setOnAction(e -> resetQuiz());
        header.getChildren().addAll(headerText, spacer, surprise, retake);

        VBox resultList = new VBox(14);
        for (ClubQuizScorer.Result result : latestResults) {
            resultList.getChildren().add(resultCard(result));
        }

        content.getChildren().addAll(header, resultList);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent;");
        setCenter(scroll, true);
        playConfetti();
    }

    private VBox resultCard(ClubQuizScorer.Result result) {
        ClubQuizScorer.Club club = result.club();
        VBox card = baseCard(14);
        card.setStyle("-fx-background-color: white; -fx-padding: 18;"
                + "-fx-background-radius: 10; -fx-border-radius: 10;"
                + "-fx-border-color: #e6d7d7 #e6d7d7 #e6d7d7 #800000;"
                + "-fx-border-width: 1 1 1 5;");

        HBox top = new HBox(12);
        top.setAlignment(Pos.CENTER_LEFT);
        Label icon = new Label(iconFor(club.category()));
        icon.setStyle("-fx-font-size: 26;");
        VBox text = new VBox(3);
        Label name = new Label(club.name());
        name.setStyle("-fx-font-size: 19; -fx-font-weight: bold; -fx-text-fill: #222222;");
        Label desc = new Label(club.description());
        desc.setWrapText(true);
        desc.setStyle("-fx-font-size: 13; -fx-text-fill: #555555;");
        text.getChildren().addAll(name, desc);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label percent = new Label(result.percent() + "%");
        percent.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: #800000;");
        top.getChildren().addAll(icon, text, spacer, percent);

        Label why = new Label(result.why());
        why.setWrapText(true);
        why.setStyle("-fx-font-size: 13; -fx-text-fill: #333333; -fx-line-spacing: 3;");

        FlowPane tags = new FlowPane(7, 7);
        tags.getChildren().add(pill(club.category(), "#800000"));
        tags.getChildren().add(pill(cap(club.commitment()) + " commitment", commitmentColor(club.commitment())));
        for (String tag : club.tags().stream().limit(5).collect(Collectors.toList())) {
            tags.getChildren().add(pill("#" + tag, "#555555"));
        }

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button explore = secondaryButton("Explore club details");
        explore.setOnAction(e -> openClubsSearch(club.name()));
        Button search = primaryButton("Search in Clubs");
        search.setOnAction(e -> openClubsSearch(club.name()));
        actions.getChildren().addAll(explore, search);

        card.getChildren().addAll(top, tags, why, actions);
        return card;
    }

    private void showSurpriseClub() {
        ClubQuizScorer.Club club = clubs.get(random.nextInt(clubs.size()));
        Alert alert = new Alert(Alert.AlertType.INFORMATION,
                club.name() + "\n\n" + club.description() + "\n\n" + cap(club.commitment()) + " commitment");
        alert.setHeaderText("Surprise club: " + club.category());
        alert.setTitle("LabLife Club Quiz");
        alert.showAndWait();
    }

    private void showSavedResult() {
        if (!Files.exists(SAVE_FILE)) {
            Alert alert = new Alert(Alert.AlertType.INFORMATION, "No saved club quiz result yet.");
            alert.setHeaderText("Club Match Quiz");
            alert.showAndWait();
            return;
        }
        try {
            Type type = new TypeToken<SavedQuizResult>(){}.getType();
            SavedQuizResult saved = AssignmentCompletionController.GSON.fromJson(Files.readString(SAVE_FILE), type);
            studentName = saved.studentName == null ? "" : saved.studentName;
            for (int i = 0; i < selectedAnswers.size() && i < saved.answerIndexes.size(); i++) {
                selectedAnswers.set(i, saved.answerIndexes.get(i));
            }
            renderResults();
        } catch (Exception ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Unable to load the saved quiz result.");
            alert.setHeaderText("Club Match Quiz");
            alert.showAndWait();
        }
    }

    private void saveResult() {
        try {
            Files.createDirectories(SAVE_FILE.getParent());
            SavedQuizResult saved = new SavedQuizResult();
            saved.studentName = studentName;
            saved.answerIndexes = new ArrayList<>(selectedAnswers);
            saved.savedAt = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            saved.topClubNames = latestResults.stream().map(r -> r.club().name()).collect(Collectors.toList());
            Files.writeString(SAVE_FILE, AssignmentCompletionController.GSON.toJson(saved));
        } catch (IOException ignored) {
            // Quiz results are nice-to-have persistence; the live recommendations still work.
        }
    }

    private List<ClubQuizScorer.Answer> selectedAnswerObjects() {
        List<ClubQuizScorer.Answer> answers = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            Integer index = selectedAnswers.get(i);
            if (index == null) continue;
            answers.add(questions.get(i).answers().get(index));
        }
        return answers;
    }

    private void openClubsSearch(String query) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/planner/clubs-view.fxml"));
            Parent root = loader.load();
            ClubsController ctrl = loader.getController();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            ctrl.setOnBack(() -> {
                try {
                    FXMLLoader quizLoader = new FXMLLoader(App.class.getResource("fxml/planner/club-quiz.fxml"));
                    Parent quizRoot = quizLoader.load();
                    ClubQuizController quiz = quizLoader.getController();
                    quiz.setOnBack(onBack);
                    stage.setScene(new Scene(quizRoot, 1000, 700));
                    stage.setTitle("LabLife — Club Match Quiz");
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            });
            ctrl.setInitialSearch(query);
            stage.setScene(new Scene(root, 1000, 700));
            stage.setTitle("LabLife — Clubs");
        } catch (IOException ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Unable to open Clubs search.");
            alert.setHeaderText("Club Match Quiz");
            alert.showAndWait();
        }
    }

    private void resetQuiz() {
        for (int i = 0; i < selectedAnswers.size(); i++) selectedAnswers.set(i, null);
        questionIndex = -1;
        renderIntro();
    }

    private void setCenter(Node node, boolean forward) {
        rootPane.setCenter(node);
        FadeTransition fade = new FadeTransition(Duration.millis(220), node);
        fade.setFromValue(0);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(240), node);
        slide.setFromX(forward ? 28 : -28);
        slide.setToX(0);
        fade.play();
        slide.play();
    }

    private VBox baseCard(int spacing) {
        VBox card = new VBox(spacing);
        card.setPadding(new Insets(22));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 12;"
                + "-fx-border-color: #eadada; -fx-border-radius: 12; -fx-border-width: 1;"
                + "-fx-effect: dropshadow(gaussian, rgba(80,0,0,0.08), 14, 0, 0, 3);");
        return card;
    }

    private Button primaryButton(String text) {
        Button button = new Button(text);
        button.setStyle("-fx-background-color: #800000; -fx-text-fill: white;"
                + "-fx-font-size: 13; -fx-font-weight: bold; -fx-padding: 10 18;"
                + "-fx-background-radius: 6; -fx-cursor: hand;");
        return button;
    }

    private Button secondaryButton(String text) {
        Button button = new Button(text);
        button.setStyle("-fx-background-color: white; -fx-text-fill: #800000;"
                + "-fx-font-size: 13; -fx-font-weight: bold; -fx-padding: 9 16;"
                + "-fx-border-color: #800000; -fx-border-radius: 6;"
                + "-fx-background-radius: 6; -fx-cursor: hand;");
        return button;
    }

    private Label pill(String text, String color) {
        Label pill = new Label(text);
        pill.setStyle("-fx-background-color: " + color + "18; -fx-text-fill: " + color + ";"
                + "-fx-font-size: 11; -fx-font-weight: bold; -fx-padding: 4 10;"
                + "-fx-background-radius: 14;");
        return pill;
    }

    private String answerStyle(boolean selected) {
        if (selected) {
            return "-fx-background-color: #800000; -fx-text-fill: white;"
                    + "-fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 14 16;"
                    + "-fx-background-radius: 10; -fx-cursor: hand;";
        }
        return "-fx-background-color: #fbf8f8; -fx-text-fill: #222222;"
                + "-fx-font-size: 14; -fx-padding: 14 16;"
                + "-fx-background-radius: 10; -fx-border-color: #eadada;"
                + "-fx-border-radius: 10; -fx-border-width: 1; -fx-cursor: hand;";
    }

    private String inputStyle() {
        return "-fx-background-color: #fbf8f8; -fx-border-color: #eadada;"
                + "-fx-border-radius: 8; -fx-background-radius: 8;"
                + "-fx-padding: 10 12; -fx-font-size: 14;";
    }

    private String profileLine() {
        Map<String, Integer> profile = ClubQuizScorer.interestProfile(selectedAnswerObjects());
        String traits = profile.keySet().stream().limit(4).collect(Collectors.joining(", "));
        String saved = LocalDateTime.now().format(DISPLAY_FMT);
        return traits.isBlank()
                ? "Saved " + saved
                : "Your strongest signals: " + traits + ". Saved " + saved + ".";
    }

    private String greeting() {
        return studentName == null || studentName.isBlank() ? "" : studentName + ", ";
    }

    private String iconFor(String category) {
        if (category.contains("STEM")) return "⚙";
        if (category.contains("Creative")) return "🎬";
        if (category.contains("Cultural")) return "✦";
        if (category.contains("Service")) return "★";
        return "◆";
    }

    private String commitmentColor(String commitment) {
        return switch (commitment) {
            case "high" -> "#b91c1c";
            case "medium" -> "#a16207";
            default -> "#166534";
        };
    }

    private String cap(String value) {
        if (value == null || value.isBlank()) return "";
        return value.substring(0, 1).toUpperCase() + value.substring(1);
    }

    private void playConfetti() {
        StackPane overlay = new StackPane();
        overlay.setMouseTransparent(true);
        String[] bits = {"•", "✦", "★", "◆"};
        for (int i = 0; i < 24; i++) {
            Label bit = new Label(bits[random.nextInt(bits.length)]);
            bit.setStyle("-fx-text-fill: " + (i % 3 == 0 ? "#800000" : i % 3 == 1 ? "#0f766e" : "#ca8a04")
                    + "; -fx-font-size: " + (12 + random.nextInt(10)) + ";");
            StackPane.setAlignment(bit, Pos.TOP_CENTER);
            bit.setTranslateX(-280 + random.nextInt(560));
            overlay.getChildren().add(bit);
            TranslateTransition fall = new TranslateTransition(Duration.millis(900 + random.nextInt(600)), bit);
            fall.setFromY(-20);
            fall.setToY(190 + random.nextInt(140));
            FadeTransition fade = new FadeTransition(Duration.millis(1100), bit);
            fade.setFromValue(1);
            fade.setToValue(0);
            fall.play();
            fade.play();
        }
        rootPane.getChildren().add(overlay);
        PauseTransition remove = new PauseTransition(Duration.millis(1600));
        remove.setOnFinished(e -> rootPane.getChildren().remove(overlay));
        remove.play();
    }

    public static class SavedQuizResult {
        public String studentName;
        public List<Integer> answerIndexes = new ArrayList<>();
        public List<String> topClubNames = new ArrayList<>();
        public String savedAt;
    }
}
