package edu.uchicago.ucls.lablife.controllers;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.*;
import java.util.*;

public class OrientationHubController implements Initializable {

    public static final int  CHECKLIST_SIZE = 14;
    public static final Path SAVE_FILE = Paths.get(System.getProperty("user.home"), ".lablife", "orientation.json");

    @FXML private BorderPane rootPane;
    @FXML private ProgressBar progressBar;
    @FXML private Label lblProgress;
    @FXML private VBox checklistBox;
    @FXML private VBox faqBox;
    @FXML private TextField tfFaqSearch;
    @FXML private TextField searchBar;
    @FXML private Label lblSearchCount;

    private final TextHighlighter highlighter = new TextHighlighter();

    private Runnable onBack;
    private Set<Integer> completed = new HashSet<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final String[][] CHECKLIST = {
        {"Pick up your student ID",              "Visit the Main Office to get your ID card"},
        {"Find your locker",                     "Locate your assigned locker and test the combination"},
        {"Locate the library",                   "Great for studying, printing, and quiet work"},
        {"Find the gym",                         "Know where PE classes and sports practices are held"},
        {"Find the cafeteria",                   "Know where to grab lunch every day"},
        {"Find the Main Office",                 "The go-to place for help with any school questions"},
        {"Add your class schedule to LabLife",   "Tap More → My Schedule to enter your weekly classes"},
        {"Add your first homework assignment",   "Open the Planner and log something due this week"},
        {"Meet a Peer Leader or Maroon Key",     "Check the Peer Leaders tab above to find someone to reach out to"},
        {"Explore Hyde Park",                    "Tap More → Hyde Park to see spots for food and studying nearby"},
        {"Find a quiet study space",             "Scope out a spot in the library or a classroom after school"},
        {"Know your counselor's name",           "Your counselor is your main contact for academic advice"},
        {"Check out clubs that interest you",    "Tap More → Clubs to browse what's available this year"},
        {"Try the Focus Timer",                  "Open the Planner → Focus Timer to set up your first study session"},
    };

    public static final String[][] FAQ = {
        {"Where do I get my student ID?",          "Visit the Main Office — they issue IDs at the start of the year and can replace lost ones."},
        {"What is a Peer Leader?",                 "Peer Leaders are upperclassmen trained to help new students get oriented. Check the Peer Leaders tab to find one."},
        {"What is a Maroon Key?",                  "Maroon Keys are student ambassadors who help with tours and new-student events. Great people to reach out to."},
        {"How do I find my next class?",           "Use the Map feature (More → Map) to search any room number or teacher name."},
        {"Where is the library?",                  "The library is on the second floor of the Upper School building, near the main staircase."},
        {"What time does school start and end?",   "Upper School typically starts at 8:00 AM and ends around 3:15 PM. Check your schedule in the Planner."},
        {"How do I add homework?",                 "Open the Planner → tap 'Add Assignment' to enter the title, subject, type, and due date."},
        {"Where can I eat lunch?",                 "The cafeteria is on the ground floor. See More → Hyde Park for nearby off-campus options too."},
        {"What do I do if I'm lost?",              "Any faculty or staff member can help. The Main Office is always a safe starting point."},
        {"How do I find clubs?",                   "Tap More → Clubs. Club fairs typically happen in September — check the school calendar."},
        {"Who is my counselor?",                   "Your counselor is assigned by grade. Check More → Faculty Directory and filter by Counseling."},
        {"What is Schoology?",                     "Schoology is the school's platform for assignments and grades. Sync it via Planner → Schoology Sync."},
        {"Is there a free period or study hall?",  "Free periods depend on your schedule. The library and empty classrooms are available for studying."},
        {"What sports teams can I join?",          "Lab offers sports by season. Check the directory for coaches or ask your PE teacher."},
        {"How do I get help with schoolwork?",     "Reach out to your teacher during office hours, ask a Peer Leader, or visit your counselor."},
    };

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        loadCompleted();
        buildChecklist();
        buildFaq(null);
        tfFaqSearch.textProperty().addListener((obs, old, val) ->
                buildFaq(val == null || val.isBlank() ? null : val.toLowerCase()));

        searchBar.textProperty().addListener((obs, oldVal, newVal) -> {
            String q = newVal.trim();
            if (q.isEmpty()) {
                highlighter.clear();
                lblSearchCount.setText("");
            } else {
                int count = highlighter.highlight(rootPane.getCenter(), q);
                lblSearchCount.setText(count > 0 ? count + " found" : "No results");
            }
        });
    }

    private void buildChecklist() {
        checklistBox.getChildren().clear();
        for (int i = 0; i < CHECKLIST.length; i++) {
            final int idx = i;
            CheckBox cb = new CheckBox(CHECKLIST[i][0]);
            cb.setSelected(completed.contains(idx));
            cb.setStyle("-fx-font-size: 14; -fx-font-weight: bold;");
            cb.selectedProperty().addListener((obs, old, val) -> {
                if (val) completed.add(idx); else completed.remove(idx);
                saveCompleted();
                updateProgress();
            });

            Label hint = new Label(CHECKLIST[i][1]);
            hint.setStyle("-fx-font-size: 12; -fx-text-fill: #888888; -fx-padding: 0 0 0 24;");
            hint.setWrapText(true);

            VBox item = new VBox(2, cb, hint);
            item.setStyle("-fx-background-color: white; -fx-padding: 12 14;"
                    + "-fx-background-radius: 6; -fx-border-color: #e0e0e0; -fx-border-radius: 6;");
            checklistBox.getChildren().add(item);
        }
        updateProgress();
    }

    private void updateProgress() {
        int done  = completed.size();
        int total = CHECKLIST.length;
        lblProgress.setText(done + " of " + total + " complete");
        progressBar.setProgress((double) done / total);
    }

    private void buildFaq(String filter) {
        faqBox.getChildren().clear();
        for (String[] qa : FAQ) {
            if (filter != null
                    && !qa[0].toLowerCase().contains(filter)
                    && !qa[1].toLowerCase().contains(filter)) continue;

            VBox card = new VBox(6);
            card.setStyle("-fx-background-color: white; -fx-padding: 12 14;"
                    + "-fx-background-radius: 6; -fx-border-color: #e0e0e0; -fx-border-radius: 6;");

            Label q = new Label(qa[0]);
            q.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: #800000;");
            q.setWrapText(true);

            Label a = new Label(qa[1]);
            a.setStyle("-fx-font-size: 13; -fx-text-fill: #333333;");
            a.setWrapText(true);

            card.getChildren().addAll(q, a);
            faqBox.getChildren().add(card);
        }
        if (faqBox.getChildren().isEmpty()) {
            Label empty = new Label("No results for \"" + filter + "\"");
            empty.setStyle("-fx-font-size: 13; -fx-text-fill: #999999;");
            faqBox.getChildren().add(empty);
        }
    }

    private void loadCompleted() {
        if (!Files.exists(SAVE_FILE)) return;
        try {
            String json = Files.readString(SAVE_FILE);
            Type type = new TypeToken<Set<Integer>>(){}.getType();
            Set<Integer> loaded = GSON.fromJson(json, type);
            if (loaded != null) completed = loaded;
        } catch (IOException ignored) {}
    }

    private void saveCompleted() {
        try {
            Files.createDirectories(SAVE_FILE.getParent());
            Files.writeString(SAVE_FILE, GSON.toJson(completed));
        } catch (IOException ignored) {}
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }
}
