package edu.uchicago.ucls.lablife.controllers;

import edu.uchicago.ucls.lablife.App;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.input.MouseEvent;

import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class DirectoryController implements Initializable {

    @FXML private VBox      deptBox;
    @FXML private VBox      teacherBox;
    @FXML private Label     lblDeptTitle;
    @FXML private Label     lblDeptCount;
    @FXML private Button    btnBack;
    @FXML private Button    btnSettings;
    @FXML private HBox      topHeaderBar;
    @FXML private Label     lblHeaderTitle;
    @FXML private Label     lblHeaderSubTitle;
    @FXML private TextField searchField;

    private Runnable onBack;
    public void setOnBack(Runnable cb) { this.onBack = cb; }
    private int textSize = 12;
    private String accentColor = "#800000";
    private int lastActiveDept = 0;

    private static final String BASE_URL = "https://www.ucls.uchicago.edu";
    private static final String BTN_IDLE =
        "-fx-background-color: #2e2e2e; -fx-text-fill: #dddddd; " +
        "-fx-alignment: CENTER_LEFT; -fx-padding: 9 14; " +
        "-fx-cursor: hand; -fx-background-radius: 4;";
    private static final String BTN_ACTIVE =
        "-fx-background-color: #800000; -fx-text-fill: white; " +
        "-fx-alignment: CENTER_LEFT; -fx-padding: 9 14; " +
        "-fx-cursor: hand; -fx-background-radius: 4;";
    private static final String SECTION_LABEL =
        "-fx-text-fill: #555555; -fx-font-size: 10; -fx-font-weight: bold;" +
        "-fx-padding: 12 0 4 4;";

    public record Teacher(String name, String title, String email, String photoPath) {
        Teacher(String name, String title, String email) { this(name, title, email, ""); }
        Teacher(String name, String title)               { this(name, title, "", ""); }
    }
    public record Department(String name, String color, List<Teacher> teachers) {}

    // ── Photo path shorthands ────────────────────────────────────────────────

    private static final String PL  = "/uploaded/facultystaffphotos/2024/School_Leadershiop/400x600/";
    private static final String P25 = "/uploaded/facultystaffphotos/2025-2026/";
    private static final String PC  = "/uploaded/athletics/Coaches/";
    private static final String P2425 = "/uploaded/athletics/Coaches/Coaches_24-25/200x300/";
    private static final String P2324 = "/uploaded/athletics/Coaches/Coaches_23-24/";

    // ── Department data ──────────────────────────────────────────────────────

    public static final List<Department> DEPARTMENTS = List.of(

        // ── U-HIGH ADMINISTRATION ─────────────────────────────────────────────

        new Department("High School Office", "#800000", List.of(
            new Teacher("Martin Woods",          "Principal, High School",           "", PL + "Woods-Martin-L.jpg"),
            new Teacher("Zilkia Rivera-Vazquez", "Assistant Principal, High School", "", PL + "Rivera-Zilkia.jpg"),
            new Teacher("Ana Campos",            "Dean of Students, High School",    "", PL + "Campos-Ana.jpg")
        )),

        new Department("College Counseling", "#1565C0", List.of(
            new Teacher("Christian Brown",  "College Counselor",       "cbrown@ucls.uchicago.edu"),
            new Teacher("Stephan Golas",    "College Counselor",       "sgolas@ucls.uchicago.edu"),
            new Teacher("Matt Mettille",    "College Counselor",       "mmettille@ucls.uchicago.edu"),
            new Teacher("Sharon Williams",  "College Counselor",       "swilliams@ucls.uchicago.edu"),
            new Teacher("Jeannie Grbavac",  "Administrative Assistant", "jgrbava@ucls.uchicago.edu")
        )),

        new Department("High School Counseling", "#6a1b9a", List.of(
            new Teacher("Laura Doto",               "Learning Coordinator"),
            new Teacher("Heavenly Hicks",           "Learning Coordinator"),
            new Teacher("Lesley Scott",             "Learning Coordinator"),
            new Teacher("Camille Baughn-Cunningham","Counselor"),
            new Teacher("Aria Choi",                "Counselor"),
            new Teacher("Lavon Robinson",           "Counselor"),
            new Teacher("Tracy Santoro",            "Counselor"),
            new Teacher("Teddy Stripling",          "Counselor"),
            new Teacher("Brittney Barrow",          "Assessment Coordinator"),
            new Teacher("Megan Hubbard",            "Accommodations Coordinator"),
            new Teacher("Kelly Shephard",           "Testing Center Coordinator")
        )),

        // ── ACADEMIC DEPARTMENTS ─────────────────────────────────────────────
        // Note: the school website does not publicly list academic faculty by name.
        // Add teachers below as you learn them — only confirmed names are shown.

        new Department("Mathematics", "#1976D2", List.of(
            new Teacher("David Hartigan",   "Mathematics Teacher"),
            new Teacher("Carrie Prystalski","Mathematics Teacher"),
            new Teacher("Bosi Kinar",       "Mathematics Teacher"),
            new Teacher("Joseph Scroll",    "Mathematics Teacher"),
            new Teacher("Farukh Khan",      "Mathematics Teacher"),
            new Teacher("Ross Hunefeld",    "Mathematics Teacher"),
            new Teacher("Fatema Burhani",   "Mathematics Teacher")
        )),

        new Department("English", "#2e7d32", List.of(
            new Teacher("Carrie Koenen",       "English Teacher"),
            new Teacher("Sari Hernandez",      "English Teacher"),
            new Teacher("Christine Himmelfarb","English Teacher"),
            new Teacher("Arney Bray",          "English Teacher"),
            new Teacher("Katharine McJimsey",  "English Teacher"),
            new Teacher("Rachel Nielsen",      "English Teacher"),
            new Teacher("Ian Taylor",          "English Teacher"),
            new Teacher("Mark Krewatch",       "English Teacher"),
            new Teacher("Daniel Jones",        "English Teacher")
        )),

        new Department("Science", "#00838f", List.of(
            new Teacher("Elizabeth Hubin",    "Science Teacher"),
            new Teacher("Daniel Bobo-Jones",  "Science Teacher"),
            new Teacher("Daniel Calleri",     "Science Teacher"),
            new Teacher("Jim Catlett",        "Science Teacher"),
            new Teacher("Kevin Nihil",        "Science Teacher"),
            new Teacher("Sharon Housinger",   "Science Teacher"),
            new Teacher("Kenny Fournillier",  "Science Teacher"),
            new Teacher("Zachary Hund",       "Science Teacher")
        )),

        new Department("History & Social Studies", "#e65100", List.of(
            new Teacher("Gabriel Baker",    "History Teacher"),
            new Teacher("Christine Fojtik", "History Teacher"),
            new Teacher("Christy Gerst",    "History Teacher"),
            new Teacher("Charles DiSantis", "History Teacher"),
            new Teacher("Peter Samuel",     "History Teacher"),
            new Teacher("Holly Johnston",   "History Teacher"),
            new Teacher("Cindy Jurisson",   "History Teacher")
        )),

        new Department("World Languages", "#558b2f", List.of(
            new Teacher("Catherine Collet-Jarard", "World Languages Teacher"),
            new Teacher("Mythili Venkataraman",    "World Languages Teacher"),
            new Teacher("Suzanne Baum",            "World Languages Teacher"),
            new Teacher("Treena Larson",           "World Languages Teacher"),
            new Teacher("Tom Pozen",               "World Languages Teacher"),
            new Teacher("Jean-Franklin Magrou",    "World Languages Teacher")
        )),

        new Department("Visual Arts", "#ad1457", List.of(
            new Teacher("To be added", "Art Teacher"),
            new Teacher("To be added", "Art Teacher")
        )),

        new Department("Music", "#283593", List.of(
            new Teacher("To be added", "Music Teacher"),
            new Teacher("To be added", "Band Director"),
            new Teacher("To be added", "Choir Director")
        )),

        new Department("Physical Education", "#37474f", List.of(
            new Teacher("Zachary Zavala",  "Physical Education Teacher"),
            new Teacher("Joseph Potter",   "Physical Education Teacher"),
            new Teacher("Tina Rivera",     "Physical Education Teacher"),
            new Teacher("Meghan Janda",    "Physical Education Teacher")
        )),

        new Department("Computer Science", "#4e342e", List.of(
            new Teacher("Eric Rizzi",          "Computer Science Teacher"),
            new Teacher("Daniel Wheadon",      "Computer Science Teacher"),
            new Teacher("Jeremy Schwartz",     "Computer Science Teacher"),
            new Teacher("Marty E. Billingsley","Computer Science Teacher", "", "/uploaded/facultyphotos/BILLINGSLEY_MARTY.png")
        )),

        // ── ATHLETICS (COACHES) ──────────────────────────────────────────────

        new Department("Soccer", "#1b5e20", List.of(
            new Teacher("David Vadeboncœur",     "Varsity Head Coach — Boys & Girls Soccer", "", PC + "Fall_2019/David_V.jpg"),
            new Teacher("Elan Weiner",            "Varsity Assistant Coach — Soccer",         "", P2324 + "Weiner,_Elan.jpg"),
            new Teacher("Aléjandro Avilla-Lopez", "JV Head Coach — Boys Soccer",              "", P2425 + "Alejandro_Lopez-Avila_JV_Boys_Soccer_002.jpg"),
            new Teacher("Edgar Alfaro",           "Frosh/Soph Head Coach — Boys Soccer",      "", P2425 + "Edgar_Alfaro_Asst_Frosh-Soph_Boys_Soccer_046.jpg"),
            new Teacher("Andrew Lechuga",         "JV Assistant Coach — Boys Soccer"),
            new Teacher("Adam Justice",           "7th Grade Head Coach — Soccer",            "", P2425 + "Adam_Justice_104.jpg"),
            new Teacher("Khader Michael Rantisi", "8th Grade Head Coach — Boys Soccer",       "", P2425 + "Khader_Rantisi_Frosh-Soph_Boys_Soccer_033.jpg")
        )),

        new Department("Basketball", "#e65100", List.of(
            new Teacher("Andre Battle",   "Varsity Head Coach — Boys Basketball",       "", PC + "Battle_Andre.jpg"),
            new Teacher("Jordan Moran",   "Varsity Assistant Coach — Boys Basketball"),
            new Teacher("Darryl Simmons", "JV Head Coach — Boys Basketball",            "", PC + "Coaches_21-22/DarrylSimmons.JPG"),
            new Teacher("Xavier Smith",   "JV Assistant Coach — Boys Basketball",       "", P2425 + "Xavier_Smith_097.jpg"),
            new Teacher("Alexis Jenkins", "Varsity Head Coach — Girls Basketball"),
            new Teacher("Ahmad Starks",   "Varsity Assistant Coach — Girls Basketball", "", P2425 + "Ahmad_Starks_Varsity_Girls_Basketball_050.jpg")
        )),

        new Department("Volleyball", "#7b1fa2", List.of(
            new Teacher("Lisa Kirchhoff",  "Varsity Head Coach",    "", P2425 + "Lisa_Kirchhoff_116.jpg"),
            new Teacher("Anissa Sanders",  "Varsity Assistant",     "", P2425 + "Anissa_Sanders_Asst_Varisty_Volleyball_052.jpg"),
            new Teacher("Averie Miller",   "JV Head Coach",         "", PC    + "Coaches_24-25/Averie_Miller_122.jpg"),
            new Teacher("Charlotte Henderson","JV Assistant Coach"),
            new Teacher("Mandy K. Bunte",  "Frosh/Soph Head Coach"),
            new Teacher("Carra Gray",      "Frosh/Soph Assistant Coach")
        )),

        new Department("Tennis", "#00695c", List.of(
            new Teacher("Dawuad Talib",  "Varsity Head Coach — Boys & Girls Tennis", "", PC + "coaches_22-23/Talib,_Coach_Dawuad.jpg"),
            new Teacher("Sarah Johnson", "Varsity Assistant — Girls Tennis"),
            new Teacher("Asa Townsend",  "JV Head Coach — Boys & Girls Tennis",     "", P2425 + "Asa_Townsend_080.jpg"),
            new Teacher("Sharon Flamon", "Frosh/Soph Assistant — Girls Tennis",     "", P2425 + "Sharon_Flamon_Frosh-Soph_Girls_Tennis_015.jpg"),
            new Teacher("Andrew Norte",  "JV Assistant Coach — Boys Tennis")
        )),

        new Department("Track & Cross Country", "#5d4037", List.of(
            new Teacher("Marty E. Billingsley", "Head Coach — Cross Country / Track", "", "/uploaded/facultyphotos/BILLINGSLEY_MARTY.png"),
            new Teacher("Austin Warner",         "Head Coach — Track & Field",        "", P2425 + "Austin_Warner_Varsity_Boys_Cross_Ctry_HS_Indor_TRF067.jpg"),
            new Teacher("Alexys Napper",         "Assistant Coach",                   "", P2425 + "Alexys_Napper_100.jpg"),
            new Teacher("Lynne Ingalls",         "Head Coach — Track & MS Cross Country"),
            new Teacher("Matthew Landa",         "Middle School Cross Country",       "", P2425 + "Matt_Landa_082.jpg"),
            new Teacher("Joy Smith",             "Assistant Coach — Indoor Track",    "", P2425 + "Joy_Smith_Asst_Coach_HS_Indoor_Track_and_Field_040.jpg"),
            new Teacher("Tina Rivera",           "MS Track Head Coach"),
            new Teacher("Erin Walsh",            "MS Track Head Coach")
        )),

        new Department("Swimming & Diving", "#006064", List.of(
            new Teacher("Roberto Rodriguez", "Head Coach — Boys & Girls Swimming"),
            new Teacher("Dar Novak",         "Diving Coach — Boys & Girls",         "", P2425 + "Dar_Novak_Varisty_Girls_and_Boys_Diving_034.jpg"),
            new Teacher("Joy Smith",         "JV Head Coach",                       "", P2425 + "Joy_Smith_Asst_Coach_HS_Indoor_Track_and_Field_040.jpg"),
            new Teacher("Joseph Del Campo",  "JV Head Coach — Boys Swimming")
        )),

        new Department("Baseball", "#bf360c", List.of(
            new Teacher("Lucas Zavala",     "Varsity Head Coach",   "", P2425 + "Luke_Zavala_095.jpg"),
            new Teacher("Theodore Ratliff", "Varsity Assistant",    "", PC    + "Spring_2019/Ratliff.jpg"),
            new Teacher("Darryl Simmons",   "JV Head Coach",        "", PC    + "Coaches_21-22/DarrylSimmons.JPG"),
            new Teacher("Duane Martin",     "JV Assistant Coach"),
            new Teacher("Anthony Baker",    "MS Head Coach"),
            new Teacher("AJ Baker",         "MS Assistant Coach")
        )),

        new Department("Golf", "#33691e", List.of(
            new Teacher("Marco Fajardo",  "Head Coach — Boys Golf", "", PC + "Spring_2019/Fajardo.jpg"),
            new Teacher("Darryl Simmons", "Head Coach — Girls Golf", "", PC + "Coaches_21-22/DarrylSimmons.JPG"),
            new Teacher("Duane Martin",   "Assistant Coach")
        )),

        new Department("Fencing", "#37474f", List.of(
            new Teacher("Bakhyt Abdikulov",  "Head Coach", "", PC + "Abdikulov_Bakhyt.jpg"),
            new Teacher("Jerry Lebiedzinski","Assistant Coach")
        )),

        new Department("Dance Team", "#880e4f", List.of(
            new Teacher("Nichole Magliocco", "Head Coach", "", P2425 + "Nichole_Magliocco_Dance_Troupe_061.jpg")
        )),

        // ── SCHOOL-WIDE ───────────────────────────────────────────────────────

        new Department("School Leadership", "#4a148c", List.of(
            new Teacher("Ethan Bueno de Mesquita","Interim Director of Schools",                        "", P25 + "Bueno-de-Mesquita_Ethan.jpg"),
            new Teacher("Carla Ellis",            "Associate Director of Schools",                      "", PL  + "Ellis-Carla.jpg"),
            new Teacher("Marsha East",            "Associate Director — Finance & Operations",          "", PL  + "East-Marsha.jpg"),
            new Teacher("Nicole Neal",            "Director, Student Services, Learning & Counseling",  "", PL  + "Neal-Nicole.jpg"),
            new Teacher("Brian Hewlett",          "Director of Information, Registrar & Compliance",    "", PL  + "Hewlett-Brian.jpg"),
            new Teacher("Irene Reed",             "Director, Enrollment Management",                    "", PL  + "Reed-Irene.jpg"),
            new Teacher("Valerie Reynolds",       "Director, Marketing & Communications",               "", PL  + "Reynolds-Valerie.jpg"),
            new Teacher("Curtrice White Scott",   "Director, Alumni Relations & Development",           "", PL  + "Scott-Curtrice-W.jpg"),
            new Teacher("Chantal Thornberry",     "Director, Equal Opportunity & Title IX",             "", PL  + "Thornberry-Chantel.jpg"),
            new Teacher("Nicole Williams",        "Director, Diversity, Equity & Inclusion",            "", PL  + "Williams-Nicole.jpg"),
            new Teacher("Kimberly Williamson",    "Director, Human Resources",                          "", PL  + "Williamson-Kimberly.jpg"),
            new Teacher("Juliana Zavala",         "Director, Athletics",                                "", PL  + "Zavala-Juliana.jpg"),
            new Teacher("Tom Burke",              "Director of Family Life Programs",                   "", PL  + "Burke-Tom.jpg"),
            new Teacher("Brianna King",           "Assistant Director, Human Resources",                "", PL  + "King-Brianna.jpg"),
            new Teacher("Brian Lipinski",         "Director, Finance & Business Office",                "", PL  + "Lipinski-Brian.jpg"),
            new Teacher("Mike McGehee",           "Director, Safety & Security",             "mmcgehee@ucls.uchicago.edu", PL + "McGeHee-Mike.jpg"),
            new Teacher("Andrew Miller",          "Assistant Director, Student Services",               "", PL  + "Miller-Andrew.jpg"),
            new Teacher("Rebecca Reaves",         "Assistant Director, Diversity, Equity & Inclusion",  "", PL  + "Reaves-Rebecca.jpg"),
            new Teacher("Kristen Szewczyk",       "Lead School Nurse, Health Services",                 "", PL  + "Szewczyk-Kristen.jpg"),
            new Teacher("Joseph Wachowski",       "Director, Operations",                               "", PL  + "Wachowski-Joe.jpg")
        )),

        new Department("Middle School", "#00695c", List.of(
            new Teacher("Zackary Livingston","Principal, Middle School",            "", PL + "Livingston-Zackary.jpg"),
            new Teacher("Abbey Cullen",      "Assistant Principal, Middle School",  "", PL + "Cullen-Abby.jpg"),
            new Teacher("Matthew Stephens",  "Dean of Students, Middle School",     "", PL + "Stephens-Matthew2.jpg"),
            new Teacher("Meghan Gilbert",    "Learning Coordinator"),
            new Teacher("Maureen Schmidt",   "Learning Coordinator"),
            new Teacher("Sylvia Aschliman",  "Counselor"),
            new Teacher("Matt Landa",        "Counselor"),
            new Teacher("Lyneth Torres",     "Counselor")
        )),

        new Department("Lower School", "#5d4037", List.of(
            new Teacher("Sylvie A. Anglin", "Principal, Lower School",            "", PL + "Anglin-Sylvie.jpg"),
            new Teacher("Riva Cohen",       "Assistant Principal, Lower School",  "", PL + "Cohen-Riva.jpg"),
            new Teacher("Kevin Kooienga",   "Dean of Students, Lower School",     "", PL + "Kooinga-Kevin2.jpg"),
            new Teacher("Terri Nitahara",   "Learning Coordinator"),
            new Teacher("Mandy Bunte",      "Academic Specialist"),
            new Teacher("Keren Faling",     "Academic Specialist"),
            new Teacher("Nicole Ruelas",    "Academic Specialist"),
            new Teacher("Teresa Serangeli", "Academic Specialist"),
            new Teacher("Mariaelena Lozano","Counselor"),
            new Teacher("Melissa Steger",   "Counselor"),
            new Teacher("Christine Sullivan","Counselor")
        )),

        new Department("Early Childhood", "#827717", List.of(
            new Teacher("Heather Duncan",       "Principal, Early Childhood",                    "", PL + "Duncan-Heather.jpg"),
            new Teacher("Arlene Lewis",         "Assistant Principal, Early Childhood",          "", PL + "Reed-Arlene.jpg"),
            new Teacher("Heidi Byrnes-Cloët",   "Dean of Students, Early Childhood",            "", PL + "Cloet-Heidi2.jpg"),
            new Teacher("Elizabeth Johnson",    "Interim Dean of Teaching & Learning, EC",      "", PL + "Johnson-Eli.jpg"),
            new Teacher("Foley Burckardt",      "Learning Coordinator"),
            new Teacher("Karen Andersen",       "Academic Specialist"),
            new Teacher("Susan Olander",        "Academic Specialist"),
            new Teacher("Siesan Reich",         "Academic Specialist"),
            new Teacher("Lydia Friedman-Siddique","Academic Specialist"),
            new Teacher("Cristina Alvarado",    "Counselor"),
            new Teacher("Anna Dietz",           "Counselor"),
            new Teacher("Lauren Snelling",      "Counselor"),
            new Teacher("Kate Surmeier",        "Counselor"),
            new Teacher("Maria Torres",         "Counselor")
        ))
    );

    private record Section(String label, int[] indices) {}

    private static final Section[] SECTIONS = {
        new Section("U-HIGH",      new int[]{0, 1, 2}),
        new Section("ACADEMICS",   new int[]{3, 4, 5, 6, 7, 8, 9, 10, 11}),
        new Section("ATHLETICS",   new int[]{12, 13, 14, 15, 16, 17, 18, 19, 20}),
        new Section("SCHOOL-WIDE", new int[]{21, 22, 23, 24})
    };

    // ── Init ────────────────────────────────────────────────────────────────

    private final Button[] deptButtons = new Button[DEPARTMENTS.size()];

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        textSize = SharedUiSettings.getFontSize(textSize);
        accentColor = SharedUiSettings.getAccentColor(accentColor);
        applyTheme();
        for (Section section : SECTIONS) {
            Label sectionLabel = new Label(section.label());
            sectionLabel.setStyle(SECTION_LABEL);
            deptBox.getChildren().add(sectionLabel);
            for (int idx : section.indices()) {
                addDeptButton(idx);
            }
        }
        activateDept(0);

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            String q = newVal.trim().toLowerCase();
            if (q.isEmpty()) {
                activateDept(lastActiveDept);
            } else {
                showSearchResults(q);
            }
        });
    }

    private void addDeptButton(int index) {
        Department dept = DEPARTMENTS.get(index);
        Button btn = new Button(dept.name());
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setStyle(styleIdleButton());
        btn.setOnAction(e -> activateDept(index));
        btn.setOnMouseEntered(this::onFeatureHoverIn);
        btn.setOnMouseExited(this::onFeatureHoverOut);
        deptButtons[index] = btn;
        deptBox.getChildren().add(btn);
    }

    @FXML
    private void onFeatureHoverIn(MouseEvent event) {
        if (event.getSource() instanceof Button btn) {
            btn.setScaleX(1.06);
            btn.setScaleY(1.06);
        }
    }

    @FXML
    private void onFeatureHoverOut(MouseEvent event) {
        if (event.getSource() instanceof Button btn) {
            btn.setScaleX(1.0);
            btn.setScaleY(1.0);
        }
    }

    private void activateDept(int index) {
        lastActiveDept = index;
        for (Button b : deptButtons) {
            if (b != null) b.setStyle(styleIdleButton());
        }
        deptButtons[index].setStyle(styleActiveButton());
        showDepartment(DEPARTMENTS.get(index));
    }

    private void showSearchResults(String query) {
        teacherBox.getChildren().clear();
        for (Button b : deptButtons) {
            if (b != null) b.setStyle(styleIdleButton());
        }
        int count = 0;
        for (Department dept : DEPARTMENTS) {
            for (Teacher t : dept.teachers()) {
                if (matches(t, dept.name(), query)) {
                    teacherBox.getChildren().add(buildCard(t, dept.color(), dept.name()));
                    count++;
                }
            }
        }
        lblDeptTitle.setText("Search Results");
        lblDeptCount.setText(count + " result" + (count == 1 ? "" : "s"));
    }

    private boolean matches(Teacher t, String deptName, String query) {
        return t.name().toLowerCase().contains(query)
            || t.title().toLowerCase().contains(query)
            || (t.email() != null && t.email().toLowerCase().contains(query))
            || deptName.toLowerCase().contains(query);
    }

    // ── Rendering ────────────────────────────────────────────────────────────

    private void showDepartment(Department dept) {
        teacherBox.getChildren().clear();
        lblDeptTitle.setText(dept.name());
        long real  = dept.teachers().stream().filter(t -> !t.name().startsWith("To be")).count();
        long total = dept.teachers().size();
        lblDeptCount.setText(real + " of " + total + " filled in");
        for (Teacher t : dept.teachers()) {
            teacherBox.getChildren().add(buildCard(t, dept.color()));
        }
    }

    private HBox buildCard(Teacher t, String color) {
        return buildCard(t, color, null);
    }

    private HBox buildCard(Teacher t, String color, String deptLabel) {
        HBox card = new HBox(14);
        card.setPadding(new Insets(14, 18, 14, 18));
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("motion-card");
        card.setStyle("-fx-background-color: white;" +
            "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + color + ";" +
            "-fx-border-width: 1 1 1 4; -fx-background-radius: 6; -fx-border-radius: 6;");

        if (t.photoPath() != null && !t.photoPath().isBlank()) {
            try {
                String fullUrl = BASE_URL + t.photoPath();
                Image img = new Image(fullUrl, 54, 72, true, true, true);
                ImageView iv = new ImageView(img);
                iv.setFitWidth(54);
                iv.setFitHeight(72);
                iv.setPreserveRatio(true);
                card.getChildren().add(iv);
            } catch (Exception ignored) {}
        }

        VBox textBox = new VBox(4);
        HBox.setHgrow(textBox, Priority.ALWAYS);

        boolean placeholder = t.name().startsWith("To be");
        Label name = new Label(t.name());
        name.setStyle("-fx-font-size: " + (textSize + 2) + "; -fx-font-weight: bold; -fx-text-fill: "
                + (placeholder ? "#aaaaaa" : "#222222") + ";");
        textBox.getChildren().add(name);

        if (t.title() != null && !t.title().isBlank()) {
            Label title = new Label(t.title());
            title.setStyle("-fx-font-size: " + textSize + "; -fx-text-fill: #666666;");
            textBox.getChildren().add(title);
        }

        if (t.email() != null && !t.email().isBlank()) {
            Label email = new Label(t.email());
            email.setStyle("-fx-font-size: " + Math.max(10, textSize - 1) + "; -fx-text-fill: " + accentColor + ";");
            textBox.getChildren().add(email);
        }

        if (deptLabel != null) {
            Label dept = new Label(deptLabel);
            dept.setStyle("-fx-font-size: 10; -fx-text-fill: #aaaaaa; -fx-font-style: italic;");
            textBox.getChildren().add(dept);
        }

        card.getChildren().add(textBox);
        return card;
    }

    @FXML private void onBack() {
        if (onBack != null) { onBack.run(); return; }
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/planner/today-dashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) btnBack.getScene().getWindow();
            stage.setScene(new Scene(root, 900, 640));
            stage.setTitle("LabLife — Today's Overview");
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML
    private void onSettings() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Directory Settings - LabLife");
        dialog.setHeaderText("Customize Directory");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<Integer> fontBox = new ComboBox<>();
        fontBox.getItems().addAll(11, 12, 13, 14, 15, 16);
        fontBox.setValue(textSize);

        ComboBox<String> colorBox = new ComboBox<>();
        colorBox.getItems().addAll(
                "Classic Maroon",
                "Rosewood",
                "Brick Red",
                "Wine",
                "Cranberry",
                "Royal Blue",
                "Sky Blue",
                "Teal",
                "Forest Green",
                "Orange",
                "Golden Yellow",
                "Purple",
                "Crimson",
                "Black"
        );
        colorBox.setValue(colorNameFromHex(accentColor));

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(12));
        grid.add(new Label("Text size"), 0, 0);
        grid.add(fontBox, 1, 0);
        grid.add(new Label("Accent color"), 0, 1);
        grid.add(colorBox, 1, 1);

        dialog.getDialogPane().setContent(grid);
        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: white; -fx-font-weight: bold;");

        dialog.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                textSize = fontBox.getValue();
                accentColor = colorHexFromName(colorBox.getValue());
                SharedUiSettings.setFontSize(textSize);
                SharedUiSettings.setAccentColor(accentColor);
                applyTheme();
                refreshDepartmentButtons();
                int active = findActiveDepartmentIndex();
                if (active >= 0) {
                    showDepartment(DEPARTMENTS.get(active));
                }
            }
        });
    }

    private void refreshDepartmentButtons() {
        for (int i = 0; i < deptButtons.length; i++) {
            if (deptButtons[i] == null) continue;
            if (DEPARTMENTS.get(i).name().equals(lblDeptTitle.getText())) {
                deptButtons[i].setStyle(styleActiveButton());
            } else {
                deptButtons[i].setStyle(styleIdleButton());
            }
        }
    }

    private void applyTheme() {
        if (topHeaderBar != null) {
            topHeaderBar.setStyle("-fx-background-color: " + accentColor + "; -fx-padding: 12 20;");
        }
        if (lblHeaderTitle != null) {
            lblHeaderTitle.setStyle("-fx-text-fill: white; -fx-font-size: " + (textSize + 6) + "; -fx-font-weight: bold;");
        }
        if (lblHeaderSubTitle != null) {
            lblHeaderSubTitle.setStyle("-fx-text-fill: #ffcccc; -fx-font-size: " + (textSize + 1) + "; -fx-padding: 0 0 0 2;");
        }
        if (btnSettings != null) {
            btnSettings.setStyle("-fx-background-color: white; -fx-text-fill: " + accentColor + ";"
                    + "-fx-padding: 6 14; -fx-background-radius: 4; -fx-border-color: " + accentColor + ";"
                    + "-fx-border-radius: 4; -fx-cursor: hand; -fx-font-size: " + textSize + "; -fx-font-weight: bold;");
        }
        if (btnBack != null) {
            btnBack.setStyle("-fx-background-color: rgba(0,0,0,0.2); -fx-text-fill: white;"
                    + "-fx-padding: 6 14; -fx-background-radius: 4; -fx-cursor: hand; -fx-font-size: " + textSize + ";");
        }
        if (lblDeptTitle != null) {
            lblDeptTitle.setStyle("-fx-font-size: " + (textSize + 6) + "; -fx-font-weight: bold; -fx-text-fill: #222222;");
        }
        if (lblDeptCount != null) {
            lblDeptCount.setStyle("-fx-font-size: " + textSize + "; -fx-text-fill: #888888;");
        }
    }

    private int findActiveDepartmentIndex() {
        String activeName = lblDeptTitle != null ? lblDeptTitle.getText() : null;
        if (activeName == null) return -1;
        for (int i = 0; i < DEPARTMENTS.size(); i++) {
            if (DEPARTMENTS.get(i).name().equals(activeName)) {
                return i;
            }
        }
        return -1;
    }

    private String styleIdleButton() {
        return BTN_IDLE + " -fx-font-size: " + textSize + ";";
    }

    private String styleActiveButton() {
        return BTN_ACTIVE.replace("#800000", accentColor) + " -fx-font-size: " + textSize + ";";
    }

    private String colorHexFromName(String name) {
        return switch (name) {
            case "Rosewood" -> "#65000B";
            case "Brick Red" -> "#8B1A1A";
            case "Wine" -> "#722F37";
            case "Cranberry" -> "#9E1B32";
            case "Royal Blue" -> "#1f4ea8";
            case "Sky Blue" -> "#0284C7";
            case "Teal" -> "#006d77";
            case "Forest Green" -> "#2e7d32";
            case "Orange" -> "#d97a00";
            case "Golden Yellow" -> "#CA8A04";
            case "Purple" -> "#6D28D9";
            case "Crimson" -> "#b71c1c";
            case "Black" -> "#222222";
            default -> "#800000";
        };
    }

    private String colorNameFromHex(String hex) {
        String c = hex != null ? hex.toUpperCase() : "";
        return switch (c) {
            case "#65000B" -> "Rosewood";
            case "#8B1A1A" -> "Brick Red";
            case "#722F37" -> "Wine";
            case "#9E1B32" -> "Cranberry";
            case "#1E40AF", "#1F4EA8" -> "Royal Blue";
            case "#0284C7" -> "Sky Blue";
            case "#0F766E", "#006D77" -> "Teal";
            case "#166534", "#2E7D32" -> "Forest Green";
            case "#C2410C", "#D97A00" -> "Orange";
            case "#CA8A04" -> "Golden Yellow";
            case "#6D28D9" -> "Purple";
            case "#B71C1C" -> "Crimson";
            case "#222222" -> "Black";
            default -> "Classic Maroon";
        };
    }
}
