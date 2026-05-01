package edu.uchicago.ucls.lablife.controllers;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class DirectoryController implements Initializable {

    @FXML private VBox  deptBox;
    @FXML private VBox  teacherBox;
    @FXML private Label lblDeptTitle;
    @FXML private Label lblDeptCount;

    private Runnable onBack;
    public void setOnBack(Runnable cb) { this.onBack = cb; }

    private static final String BASE_URL  = "https://www.ucls.uchicago.edu";
    private static final String BTN_IDLE  =
        "-fx-background-color: #2e2e2e; -fx-text-fill: #dddddd; " +
        "-fx-alignment: CENTER_LEFT; -fx-padding: 9 14; " +
        "-fx-cursor: hand; -fx-background-radius: 4; -fx-font-size: 12;";
    private static final String BTN_ACTIVE =
        "-fx-background-color: #800000; -fx-text-fill: white; " +
        "-fx-alignment: CENTER_LEFT; -fx-padding: 9 14; " +
        "-fx-cursor: hand; -fx-background-radius: 4; -fx-font-size: 12;";
    private static final String SECTION_LABEL =
        "-fx-text-fill: #555555; -fx-font-size: 10; -fx-font-weight: bold;" +
        "-fx-padding: 12 0 4 4;";

    record Teacher(String name, String title, String email, String photoPath) {
        Teacher(String name, String title, String email) { this(name, title, email, ""); }
        Teacher(String name, String title)               { this(name, title, "", ""); }
    }
    record Department(String name, String color, List<Teacher> teachers) {}

    // ── Data ────────────────────────────────────────────────────────────────

    private static final String PHOTO_2024 = "/uploaded/facultystaffphotos/2024/School_Leadershiop/400x600/";
    private static final String PHOTO_2025 = "/uploaded/facultystaffphotos/2025-2026/";

    private static final List<Department> DEPARTMENTS = List.of(

        // ── Relevant to every U-High student ────────────────────────────────

        new Department("High School Office", "#800000", List.of(
            new Teacher("Martin Woods",          "Principal, High School",              "", PHOTO_2024 + "Woods-Martin-L.jpg"),
            new Teacher("Zilkia Rivera-Vazquez", "Assistant Principal, High School",    "", PHOTO_2024 + "Rivera-Zilkia.jpg"),
            new Teacher("Ana Campos",            "Dean of Students, High School",       "", PHOTO_2024 + "Campos-Ana.jpg")
        )),

        new Department("College Counseling", "#1565C0", List.of(
            new Teacher("Christian Brown",  "College Counselor",      "cbrown@ucls.uchicago.edu"),
            new Teacher("Stephan Golas",    "College Counselor",      "sgolas@ucls.uchicago.edu"),
            new Teacher("Matt Mettille",    "College Counselor",      "mmettille@ucls.uchicago.edu"),
            new Teacher("Sharon Williams",  "College Counselor",      "swilliams@ucls.uchicago.edu"),
            new Teacher("Jeannie Grbavac",  "Administrative Assistant","jgrbava@ucls.uchicago.edu")
        )),

        new Department("High School Counseling", "#6a1b9a", List.of(
            new Teacher("Laura Doto",              "Learning Coordinator"),
            new Teacher("Heavenly Hicks",          "Learning Coordinator"),
            new Teacher("Lesley Scott",            "Learning Coordinator"),
            new Teacher("Camille Baughn-Cunningham","Counselor"),
            new Teacher("Aria Choi",               "Counselor"),
            new Teacher("Lavon Robinson",          "Counselor"),
            new Teacher("Tracy Santoro",           "Counselor"),
            new Teacher("Teddy Stripling",         "Counselor"),
            new Teacher("Brittney Barrow",         "Assessment Coordinator"),
            new Teacher("Megan Hubbard",           "Accommodations Coordinator"),
            new Teacher("Kelly Shephard",          "Testing Center Coordinator")
        )),

        // ── Academic Departments ─────────────────────────────────────────────

        new Department("Mathematics", "#1976D2", List.of(
            new Teacher("To be added", "Math Teacher"),
            new Teacher("To be added", "Math Teacher")
        )),

        new Department("English", "#2e7d32", List.of(
            new Teacher("To be added", "English Teacher"),
            new Teacher("To be added", "English Teacher")
        )),

        new Department("Science", "#00838f", List.of(
            new Teacher("To be added", "Science Teacher"),
            new Teacher("To be added", "Science Teacher"),
            new Teacher("To be added", "Science Teacher")
        )),

        new Department("History & Social Studies", "#e65100", List.of(
            new Teacher("To be added", "History Teacher"),
            new Teacher("To be added", "History Teacher")
        )),

        new Department("World Languages", "#558b2f", List.of(
            new Teacher("To be added", "Spanish Teacher"),
            new Teacher("To be added", "French Teacher"),
            new Teacher("To be added", "Mandarin Teacher"),
            new Teacher("To be added", "Latin Teacher")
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
            new Teacher("To be added", "PE Teacher / Coach"),
            new Teacher("To be added", "PE Teacher / Coach")
        )),

        new Department("Computer Science", "#4e342e", List.of(
            new Teacher("To be added", "CS Teacher"),
            new Teacher("To be added", "CS Teacher")
        )),

        // ── School-Wide Leadership ────────────────────────────────────────────

        new Department("School Leadership", "#4a148c", List.of(
            new Teacher("Ethan Bueno de Mesquita", "Interim Director of Schools",                       "", PHOTO_2025 + "Bueno-de-Mesquita_Ethan.jpg"),
            new Teacher("Carla Ellis",             "Associate Director of Schools",                     "", PHOTO_2024 + "Ellis-Carla.jpg"),
            new Teacher("Marsha East",             "Associate Director of Schools, Finance & Operations","", PHOTO_2024 + "East-Marsha.jpg"),
            new Teacher("Nicole Neal",             "Director, Student Services, Learning & Counseling", "", PHOTO_2024 + "Neal-Nicole.jpg"),
            new Teacher("Brian Hewlett",           "Director of Information, Registrar & Compliance",   "", PHOTO_2024 + "Hewlett-Brian.jpg"),
            new Teacher("Irene Reed",              "Director, Enrollment Management",                   "", PHOTO_2024 + "Reed-Irene.jpg"),
            new Teacher("Valerie Reynolds",        "Director, Marketing & Communications",              "", PHOTO_2024 + "Reynolds-Valerie.jpg"),
            new Teacher("Curtrice White Scott",    "Director, Alumni Relations and Development",        "", PHOTO_2024 + "Scott-Curtrice-W.jpg"),
            new Teacher("Chantal Thornberry",      "Director, Equal Opportunity & Title IX Coordinator","", PHOTO_2024 + "Thornberry-Chantel.jpg"),
            new Teacher("Nicole Williams",         "Director, Diversity, Equity, and Inclusion",        "", PHOTO_2024 + "Williams-Nicole.jpg"),
            new Teacher("Kimberly Williamson",     "Director, Human Resources",                         "", PHOTO_2024 + "Williamson-Kimberly.jpg"),
            new Teacher("Juliana Zavala",          "Director, Athletics",                               "", PHOTO_2024 + "Zavala-Juliana.jpg"),
            new Teacher("Tom Burke",               "Director of Family Life Programs",                  "", PHOTO_2024 + "Burke-Tom.jpg"),
            new Teacher("Brianna King",            "Assistant Director, Human Resources",               "", PHOTO_2024 + "King-Brianna.jpg"),
            new Teacher("Brian Lipinski",          "Director, Finance & Business Office",               "", PHOTO_2024 + "Lipinski-Brian.jpg"),
            new Teacher("Mike McGehee",            "Director, Safety & Security",                       "mmcgehee@ucls.uchicago.edu", PHOTO_2024 + "McGeHee-Mike.jpg"),
            new Teacher("Andrew Miller",           "Assistant Director, Student Services",              "", PHOTO_2024 + "Miller-Andrew.jpg"),
            new Teacher("Rebecca Reaves",          "Assistant Director, Diversity, Equity & Inclusion", "", PHOTO_2024 + "Reaves-Rebecca.jpg"),
            new Teacher("Kristen Szewczyk",        "Lead School Nurse, Health Services",                "", PHOTO_2024 + "Szewczyk-Kristen.jpg"),
            new Teacher("Joseph Wachowski",        "Director, Operations",                              "", PHOTO_2024 + "Wachowski-Joe.jpg")
        )),

        // ── Other Divisions ───────────────────────────────────────────────────

        new Department("Middle School", "#00695c", List.of(
            new Teacher("Zackary Livingston", "Principal, Middle School",           "", PHOTO_2024 + "Livingston-Zackary.jpg"),
            new Teacher("Abbey Cullen",       "Assistant Principal, Middle School", "", PHOTO_2024 + "Cullen-Abby.jpg"),
            new Teacher("Matthew Stephens",   "Dean of Students, Middle School",    "", PHOTO_2024 + "Stephens-Matthew2.jpg"),
            new Teacher("Meghan Gilbert",     "Learning Coordinator"),
            new Teacher("Maureen Schmidt",    "Learning Coordinator"),
            new Teacher("Sylvia Aschliman",   "Counselor"),
            new Teacher("Matt Landa",         "Counselor"),
            new Teacher("Lyneth Torres",      "Counselor")
        )),

        new Department("Lower School", "#5d4037", List.of(
            new Teacher("Sylvie A. Anglin", "Principal, Lower School",           "", PHOTO_2024 + "Anglin-Sylvie.jpg"),
            new Teacher("Riva Cohen",       "Assistant Principal, Lower School", "", PHOTO_2024 + "Cohen-Riva.jpg"),
            new Teacher("Kevin Kooienga",   "Dean of Students, Lower School",    "", PHOTO_2024 + "Kooinga-Kevin2.jpg"),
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
            new Teacher("Heather Duncan",     "Principal, Early Childhood",                      "", PHOTO_2024 + "Duncan-Heather.jpg"),
            new Teacher("Arlene Lewis",       "Assistant Principal, Early Childhood",            "", PHOTO_2024 + "Reed-Arlene.jpg"),
            new Teacher("Heidi Byrnes-Cloët", "Dean of Students, Early Childhood",              "", PHOTO_2024 + "Cloet-Heidi2.jpg"),
            new Teacher("Elizabeth Johnson",  "Interim Dean of Teaching & Learning, EC",        "", PHOTO_2024 + "Johnson-Eli.jpg"),
            new Teacher("Foley Burckardt",    "Learning Coordinator"),
            new Teacher("Karen Andersen",     "Academic Specialist"),
            new Teacher("Susan Olander",      "Academic Specialist"),
            new Teacher("Siesan Reich",       "Academic Specialist"),
            new Teacher("Lydia Friedman-Siddique","Academic Specialist"),
            new Teacher("Cristina Alvarado",  "Counselor"),
            new Teacher("Anna Dietz",         "Counselor"),
            new Teacher("Lauren Snelling",    "Counselor"),
            new Teacher("Kate Surmeier",      "Counselor"),
            new Teacher("Maria Torres",       "Counselor")
        ))
    );

    // ── Init ────────────────────────────────────────────────────────────────

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Section headers in sidebar
        addSidebarSection("U-HIGH");
        addDeptButton(0);  // High School Office
        addDeptButton(1);  // College Counseling
        addDeptButton(2);  // High School Counseling

        addSidebarSection("ACADEMICS");
        for (int i = 3; i <= 11; i++) addDeptButton(i);

        addSidebarSection("SCHOOL-WIDE");
        addDeptButton(12); // School Leadership
        addDeptButton(13); // Middle School
        addDeptButton(14); // Lower School
        addDeptButton(15); // Early Childhood

        // Show first dept by default
        activateDept(0);
    }

    private final Button[] deptButtons = new Button[DEPARTMENTS.size()];

    private void addSidebarSection(String label) {
        Label lbl = new Label(label);
        lbl.setStyle(SECTION_LABEL);
        deptBox.getChildren().add(lbl);
    }

    private void addDeptButton(int index) {
        Department dept = DEPARTMENTS.get(index);
        Button btn = new Button(dept.name());
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setStyle(BTN_IDLE);
        btn.setOnAction(e -> activateDept(index));
        deptButtons[index] = btn;
        deptBox.getChildren().add(btn);
    }

    private void activateDept(int index) {
        for (Button b : deptButtons) {
            if (b != null) b.setStyle(BTN_IDLE);
        }
        deptButtons[index].setStyle(BTN_ACTIVE);
        showDepartment(DEPARTMENTS.get(index));
    }

    // ── Rendering ────────────────────────────────────────────────────────────

    private void showDepartment(Department dept) {
        teacherBox.getChildren().clear();
        lblDeptTitle.setText(dept.name());
        long real = dept.teachers().stream()
                .filter(t -> !t.name().startsWith("To be")).count();
        long total = dept.teachers().size();
        lblDeptCount.setText(real + " of " + total + " filled in");
        for (Teacher t : dept.teachers()) {
            teacherBox.getChildren().add(buildCard(t, dept.color()));
        }
    }

    private HBox buildCard(Teacher t, String color) {
        HBox card = new HBox(14);
        card.setPadding(new Insets(14, 18, 14, 18));
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle("-fx-background-color: white;" +
            "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + color + ";" +
            "-fx-border-width: 1 1 1 4; -fx-background-radius: 3;");

        // Photo
        if (t.photoPath() != null && !t.photoPath().isBlank()) {
            try {
                String fullUrl = BASE_URL + t.photoPath();
                Image img = new Image(fullUrl, 54, 72, true, true, true);
                ImageView iv = new ImageView(img);
                iv.setFitWidth(54);
                iv.setFitHeight(72);
                iv.setPreserveRatio(true);
                iv.setStyle("-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 4, 0, 0, 1);");
                card.getChildren().add(iv);
            } catch (Exception ignored) {}
        }

        VBox textBox = new VBox(4);
        HBox.setHgrow(textBox, Priority.ALWAYS);

        boolean isPlaceholder = t.name().startsWith("To be");
        Label name = new Label(t.name());
        name.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: "
                + (isPlaceholder ? "#aaaaaa" : "#222222") + ";");
        textBox.getChildren().add(name);

        if (t.title() != null && !t.title().isBlank()) {
            Label title = new Label(t.title());
            title.setStyle("-fx-font-size: 12; -fx-text-fill: #666666;");
            textBox.getChildren().add(title);
        }

        if (t.email() != null && !t.email().isBlank()) {
            Label email = new Label(t.email());
            email.setStyle("-fx-font-size: 11; -fx-text-fill: #800000;");
            textBox.getChildren().add(email);
        }

        card.getChildren().add(textBox);
        return card;
    }

    @FXML private void onBack() { if (onBack != null) onBack.run(); }
}
