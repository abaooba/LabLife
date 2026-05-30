package edu.uchicago.ucls.lablife.controllers;

import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.App;
import edu.uchicago.ucls.lablife.controllers.planner.AssessmentCalendarController;
import edu.uchicago.ucls.lablife.controllers.planner.AssignmentCompletionController;
import edu.uchicago.ucls.lablife.controllers.planner.AssignmentEditController;
import edu.uchicago.ucls.lablife.controllers.planner.AssignmentNotesController;
import edu.uchicago.ucls.lablife.controllers.planner.CalendarSyncController;
import edu.uchicago.ucls.lablife.controllers.planner.ColorCodedPlannerController;
import edu.uchicago.ucls.lablife.controllers.planner.CourseCatalogController;
import edu.uchicago.ucls.lablife.controllers.planner.FlashcardsController;
import edu.uchicago.ucls.lablife.controllers.planner.FocusTimerController;
import edu.uchicago.ucls.lablife.controllers.planner.FourYearPlanController;
import edu.uchicago.ucls.lablife.controllers.planner.GradeCalculatorController;
import edu.uchicago.ucls.lablife.controllers.planner.LABRetreatsController;
import edu.uchicago.ucls.lablife.controllers.planner.EventRecord;
import edu.uchicago.ucls.lablife.controllers.planner.HomeworkEntryController;
import edu.uchicago.ucls.lablife.controllers.planner.HighSchoolAttendanceController;
import edu.uchicago.ucls.lablife.controllers.planner.HighSchoolScheduleController;
import edu.uchicago.ucls.lablife.controllers.planner.HomeworkRecord;
import edu.uchicago.ucls.lablife.controllers.planner.OverdueWorkController;
import edu.uchicago.ucls.lablife.controllers.planner.RecurringScheduleBlock;
import edu.uchicago.ucls.lablife.controllers.planner.RecurringScheduleController;
import edu.uchicago.ucls.lablife.controllers.planner.RemindersController;
import edu.uchicago.ucls.lablife.controllers.planner.ResourceLinksController;
import edu.uchicago.ucls.lablife.controllers.planner.SchoologySignInController;
import edu.uchicago.ucls.lablife.controllers.planner.LaptopRequestController;
import edu.uchicago.ucls.lablife.controllers.planner.NotesController;
import edu.uchicago.ucls.lablife.controllers.planner.WriterCenterController;
import edu.uchicago.ucls.lablife.model.Assignment;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Alert;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.input.MouseEvent;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Month;
import java.time.MonthDay;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;
import java.util.UUID;
import java.util.stream.Collectors;

public class PlannerController implements Initializable {

    private enum ViewMode { WEEK, MONTH, DAY }

    @FXML private BorderPane rootPane;
    @FXML private Label      lblMonthYear;
    @FXML private GridPane   calendarGrid;
    @FXML private GridPane   dayOfWeekHeader;
    @FXML private HBox       topHeaderBar;
    @FXML private Button     btnToday;
    @FXML private Button     btnSettings;
    @FXML private Button     btnViewToggle;

    private YearMonth currentMonth;
    private LocalDate currentWeekStart;
    private LocalDate currentDay;
    private LocalDate today;
    private Node      calendarCenter;
    private ViewMode  viewMode = ViewMode.WEEK;
    private int       dayNumberFontSize = 12;
    private String    accentColor = "#800000";

    private static final DateTimeFormatter MONTH_FMT =
            DateTimeFormatter.ofPattern("MMMM yyyy");
    private static final DateTimeFormatter RANGE_DAY_FMT =
            DateTimeFormatter.ofPattern("MMM d");
    private static final DateTimeFormatter RANGE_YEAR_FMT =
            DateTimeFormatter.ofPattern("yyyy");
    private static final DateTimeFormatter HOLIDAY_FMT =
            DateTimeFormatter.ofPattern("MMMM d");
    private static final Path EVENT_FILE =
            Paths.get(System.getProperty("user.home"), ".lablife", "events.json");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        today            = LocalDate.now();
        currentMonth     = YearMonth.now();
        currentWeekStart = weekStartFor(today);
        currentDay       = today;
        dayNumberFontSize = SharedUiSettings.getFontSize(dayNumberFontSize);
        accentColor = SharedUiSettings.getAccentColor(accentColor);
        applyAccentTheme();
        renderCalendar();
    }

    private void applyAccentTheme() {
        if (topHeaderBar != null) {
            topHeaderBar.setStyle("-fx-background-color: " + accentColor + "; -fx-padding: 12 20;");
        }
        if (btnToday != null) {
            btnToday.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: white;"
                    + "-fx-padding: 5 14; -fx-background-radius: 4; -fx-cursor: hand;");
        }
        if (btnSettings != null) {
            btnSettings.setStyle("-fx-background-color: white; -fx-text-fill: " + accentColor + ";"
                    + "-fx-padding: 5 10; -fx-background-radius: 4;"
                    + "-fx-border-color: " + accentColor + "; -fx-border-radius: 4;"
                    + "-fx-cursor: hand; -fx-font-weight: bold;");
        }
    }

    private LocalDate weekStartFor(LocalDate date) {
        // Weeks start on Sunday (matches the day-of-week header row).
        int dow = date.getDayOfWeek().getValue() % 7; // SUN=0, MON=1 … SAT=6
        return date.minusDays(dow);
    }

    // ── Rendering ─────────────────────────────────────────────────────────────

    private void renderCalendar() {
        calendarGrid.getChildren().clear();
        calendarGrid.getRowConstraints().clear();

        boolean showDow = (viewMode != ViewMode.DAY);
        dayOfWeekHeader.setVisible(showDow);
        dayOfWeekHeader.setManaged(showDow);

        List<HomeworkRecord> homework = loadHomework();
        List<RecurringScheduleBlock> recurring = loadRecurringBlocks();
        List<EventRecord> events = loadEvents();

        switch (viewMode) {
            case WEEK  -> renderWeek(homework, recurring, events);
            case MONTH -> renderMonth(homework, recurring, events);
            case DAY   -> renderDay(homework, events);
        }
    }

    private void renderWeek(List<HomeworkRecord> homework, List<RecurringScheduleBlock> recurring, List<EventRecord> events) {
        LocalDate start = currentWeekStart;
        LocalDate end   = start.plusDays(6);
        lblMonthYear.setText(formatRange(start, end));

        RowConstraints rc = new RowConstraints();
        rc.setVgrow(Priority.ALWAYS);
        rc.setMinHeight(300);
        calendarGrid.getRowConstraints().add(rc);

        for (int col = 0; col < 7; col++) {
            VBox cell = buildCell(start.plusDays(col), homework, recurring, events, /*maxChips=*/ 8, /*chipFontSize=*/ 11);
            calendarGrid.add(cell, col, 0);
        }
    }

    private void renderMonth(List<HomeworkRecord> homework, List<RecurringScheduleBlock> recurring, List<EventRecord> events) {
        lblMonthYear.setText(currentMonth.format(MONTH_FMT));

        for (int i = 0; i < 6; i++) {
            RowConstraints rc = new RowConstraints();
            rc.setVgrow(Priority.ALWAYS);
            rc.setMinHeight(90);
            calendarGrid.getRowConstraints().add(rc);
        }

        int startCol    = currentMonth.atDay(1).getDayOfWeek().getValue() % 7;
        int daysInMonth = currentMonth.lengthOfMonth();

        int day = 1;
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 7; col++) {
                int cellIndex = row * 7 + col;
                boolean isActive = cellIndex >= startCol && day <= daysInMonth;

                VBox cell = buildCell(isActive ? currentMonth.atDay(day) : null, homework, recurring, events, 2, 9);
                calendarGrid.add(cell, col, row);
                if (isActive) day++;
            }
        }
    }

    private void renderDay(List<HomeworkRecord> homework, List<EventRecord> events) {
        lblMonthYear.setText(currentDay.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")));

        RowConstraints rc = new RowConstraints();
        rc.setVgrow(Priority.ALWAYS);
        calendarGrid.getRowConstraints().add(rc);

        VBox content = new VBox(14);
        content.setPadding(new Insets(24));
        content.setStyle("-fx-background-color: white;");

        Label dayName = new Label(currentDay.format(DateTimeFormatter.ofPattern("EEEE")));
        dayName.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: #222222;");
        Label dateLine = new Label(currentDay.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")));
        dateLine.setStyle("-fx-font-size: 15; -fx-text-fill: #666666;");
        content.getChildren().addAll(dayName, dateLine);

        String holidayName = usHolidayName(currentDay);
        if (holidayName != null) {
            Label holidayLabel = new Label(holidayName + " (" + currentDay.format(HOLIDAY_FMT) + ")");
            holidayLabel.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + accentColor
                    + "; -fx-padding: 2 0 0 0;");
            content.getChildren().add(holidayLabel);
        }

        // Recurring schedule blocks for this day
        List<RecurringScheduleBlock> recurring = loadRecurringBlocks();
        String dowName = currentDay.getDayOfWeek().name();
        List<RecurringScheduleBlock> todayBlocks = recurring.stream()
                .filter(b -> b.days != null && b.days.contains(dowName))
                .sorted(Comparator.comparing(b -> {
                    try { return LocalTime.parse(b.startTime, DateTimeFormatter.ofPattern("HH:mm")); }
                    catch (Exception ex) { return LocalTime.MIDNIGHT; }
                }))
                .collect(Collectors.toList());
        if (!todayBlocks.isEmpty()) {
            Label schedLabel = new Label("Today's Schedule");
            schedLabel.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #444444; -fx-padding: 12 0 4 0;");
            content.getChildren().add(schedLabel);
            for (RecurringScheduleBlock b : todayBlocks) {
                content.getChildren().add(buildRecurringDayCard(b));
            }
            Label assignLabel = new Label("Assignments Due");
            assignLabel.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #444444; -fx-padding: 12 0 4 0;");
            content.getChildren().add(assignLabel);
        }

        String isoDate = currentDay.toString();
        List<EventRecord> dayEvents = events.stream()
                .filter(e -> isoDate.equals(e.date))
                .sorted(Comparator.comparing(e -> e.startTime != null ? e.startTime : "99:99"))
                .collect(Collectors.toList());
        if (!dayEvents.isEmpty()) {
            Label eventsLabel = new Label("Events");
            eventsLabel.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #444444; -fx-padding: 12 0 4 0;");
            content.getChildren().add(eventsLabel);
            for (EventRecord e : dayEvents) {
                content.getChildren().add(buildEventDayCard(e));
            }
        }

        List<HomeworkRecord> dayItems = homework.stream()
                .filter(r -> isoDate.equals(r.dueDate))
                .collect(Collectors.toList());

        if (dayItems.isEmpty()) {
            Label empty = new Label("No assignments due this day.");
            empty.setStyle("-fx-font-size: 14; -fx-text-fill: #999999; -fx-padding: 20 0 0 0;");
            content.getChildren().add(empty);
        } else {
            for (HomeworkRecord r : dayItems) {
                content.getChildren().add(buildDayCard(r));
            }
        }

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: white; -fx-background: white; -fx-border-color: transparent;");

        calendarGrid.add(scroll, 0, 0);
        GridPane.setColumnSpan(scroll, 7);
    }

    private VBox buildDayCard(HomeworkRecord r) {
        String color = (r.color != null && !r.color.isBlank()) ? r.color : accentColor;

        VBox card = new VBox(5);
        card.setPadding(new Insets(12, 16, 12, 16));
        card.getStyleClass().add("motion-card");
        card.setStyle("-fx-background-color: white;"
                + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + color + ";"
                + "-fx-border-width: 1 1 1 4;"
                + "-fx-background-radius: 6; -fx-border-radius: 6;"
                + "-fx-cursor: hand;");

        Label title = new Label(r.task != null ? r.task : "Untitled");
        String titleStyle = "-fx-font-size: 15; -fx-font-weight: bold; -fx-wrap-text: true;";
        title.setStyle(titleStyle + (r.done ? "-fx-text-fill: #999999; -fx-strikethrough: true;"
                                            : "-fx-text-fill: #222222;"));
        card.getChildren().add(title);

        StringBuilder meta = new StringBuilder();
        if (r.type    != null && !r.type.isBlank())    meta.append(r.type);
        if (r.subject != null && !r.subject.isBlank()) {
            if (!meta.isEmpty()) meta.append(" · ");
            meta.append(r.subject);
        }
        if (!meta.isEmpty()) {
            Label metaLbl = new Label(meta.toString());
            metaLbl.setStyle("-fx-font-size: 12; -fx-text-fill: #666666;");
            card.getChildren().add(metaLbl);
        }

        if (r.description != null && !r.description.isBlank()) {
            Label desc = new Label(r.description);
            desc.setStyle("-fx-font-size: 12; -fx-text-fill: #555555; -fx-wrap-text: true;"
                    + "-fx-padding: 4 0 0 0;");
            card.getChildren().add(desc);
        }

        card.setOnMouseClicked(e -> showAssignmentDetail(r));
        return card;
    }

    private void enterDayView(LocalDate date) {
        viewMode  = ViewMode.DAY;
        currentDay = date;
        btnViewToggle.setText("Week");
        renderCalendar();
    }

    private String formatRange(LocalDate start, LocalDate end) {
        String s = start.format(RANGE_DAY_FMT);
        String e = end.format(RANGE_DAY_FMT);
        String year = end.format(RANGE_YEAR_FMT);
        return s + " – " + e + ", " + year;
    }

    private String usHolidayName(LocalDate date) {
        MonthDay md = MonthDay.from(date);

        if (md.equals(MonthDay.of(Month.JANUARY, 1))) return "New Year's Day";
        if (md.equals(MonthDay.of(Month.FEBRUARY, 14))) return "Valentine's Day";
        if (md.equals(MonthDay.of(Month.JUNE, 19))) return "Juneteenth";
        if (md.equals(MonthDay.of(Month.JULY, 4))) return "Independence Day";
        if (md.equals(MonthDay.of(Month.OCTOBER, 31))) return "Halloween";
        if (md.equals(MonthDay.of(Month.NOVEMBER, 11))) return "Veterans Day";
        if (md.equals(MonthDay.of(Month.DECEMBER, 25))) return "Christmas Day";

        int year = date.getYear();
        if (date.equals(nthWeekdayOfMonth(year, Month.JANUARY, DayOfWeek.MONDAY, 3))) return "Martin Luther King Jr. Day";
        if (date.equals(nthWeekdayOfMonth(year, Month.FEBRUARY, DayOfWeek.MONDAY, 3))) return "Presidents Day";
        if (date.equals(lastWeekdayOfMonth(year, Month.MAY, DayOfWeek.MONDAY))) return "Memorial Day";
        if (date.equals(nthWeekdayOfMonth(year, Month.SEPTEMBER, DayOfWeek.MONDAY, 1))) return "Labor Day";
        if (date.equals(nthWeekdayOfMonth(year, Month.OCTOBER, DayOfWeek.MONDAY, 2))) return "Columbus Day";
        if (date.equals(nthWeekdayOfMonth(year, Month.NOVEMBER, DayOfWeek.THURSDAY, 4))) return "Thanksgiving";

        return null;
    }

    private LocalDate nthWeekdayOfMonth(int year, Month month, DayOfWeek weekday, int nth) {
        LocalDate first = LocalDate.of(year, month, 1);
        int delta = (weekday.getValue() - first.getDayOfWeek().getValue() + 7) % 7;
        return first.plusDays(delta + (long) (nth - 1) * 7L);
    }

    private LocalDate lastWeekdayOfMonth(int year, Month month, DayOfWeek weekday) {
        LocalDate last = YearMonth.of(year, month).atEndOfMonth();
        int delta = (last.getDayOfWeek().getValue() - weekday.getValue() + 7) % 7;
        return last.minusDays(delta);
    }

    private VBox buildCell(LocalDate date, List<HomeworkRecord> homework, List<RecurringScheduleBlock> recurring, List<EventRecord> events, int maxChips, int chipFontSize) {
        VBox cell = new VBox(4);
        cell.setPadding(new Insets(6));
        cell.setAlignment(Pos.TOP_LEFT);

        boolean isToday = date != null && date.equals(today);

        String bg = (date != null) ? "white" : "#fafafa";
        cell.setStyle("-fx-background-color: " + bg + ";"
                + "-fx-border-color: #e8e8e8; -fx-border-width: 0.5;"
                + (date != null ? "-fx-cursor: hand;" : ""));

        if (date == null) return cell;

        final LocalDate cellDate = date;
        cell.setOnMouseClicked(e -> showAddEventDialog(cellDate));

        Label dayNum = new Label(String.valueOf(date.getDayOfMonth()));
        int badgeSize = Math.max(24, dayNumberFontSize + 12);
        if (isToday) {
            dayNum.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: " + dayNumberFontSize + ";");
            StackPane badge = new StackPane(dayNum);
            badge.setStyle("-fx-background-color: " + accentColor + "; -fx-background-radius: 50%;"
                    + "-fx-min-width: " + badgeSize + "; -fx-min-height: " + badgeSize + ";"
                    + "-fx-max-width: " + badgeSize + "; -fx-max-height: " + badgeSize + ";");
            cell.getChildren().add(badge);
        } else {
            dayNum.setStyle("-fx-font-size: " + dayNumberFontSize + "; -fx-font-weight: bold; -fx-text-fill: #333333;");
            cell.getChildren().add(dayNum);
        }

        String holidayName = usHolidayName(date);
        if (holidayName != null) {
            Label holiday = new Label(holidayName);
            holiday.setStyle("-fx-font-size: 10; -fx-text-fill: " + accentColor + "; -fx-font-weight: bold;");
            cell.getChildren().add(holiday);
        }

        VBox entryArea = new VBox(2);
        String isoDate = date.toString();
        String dowName = date.getDayOfWeek().name();
        int maxLen = (chipFontSize >= 11) ? 22 : 13;

        List<RecurringScheduleBlock> dayBlocks = recurring.stream()
                .filter(b -> b.days != null && b.days.contains(dowName))
                .sorted(Comparator.comparing(b -> {
                    try { return LocalTime.parse(b.startTime, DateTimeFormatter.ofPattern("HH:mm")); }
                    catch (Exception ex) { return LocalTime.MIDNIGHT; }
                }))
                .collect(Collectors.toList());

        List<EventRecord> dayEvents = events.stream()
                .filter(ev -> isoDate.equals(ev.date))
                .sorted(Comparator.comparing(ev -> ev.startTime != null ? ev.startTime : "99:99"))
                .collect(Collectors.toList());

        List<HomeworkRecord> dayItems = homework.stream()
                .filter(r -> isoDate.equals(r.dueDate))
                .collect(Collectors.toList());

        int totalItems = dayBlocks.size() + dayEvents.size() + dayItems.size();
        int shown = 0;

        for (RecurringScheduleBlock b : dayBlocks) {
            if (shown >= maxChips) break;
            String label = (b.subject != null && !b.subject.isBlank()) ? b.subject
                          : (b.title   != null && !b.title.isBlank())   ? b.title
                          : "Class";
            String time = fmt12hShort(b.startTime);
            String text = (time.isEmpty() ? "" : time + " ") + label;
            if (text.length() > maxLen) text = text.substring(0, maxLen - 1) + "…";
            String chipColor = (b.color != null && !b.color.isBlank()) ? b.color : accentColor;
            Label chip = new Label(text);
            chip.setMaxWidth(Double.MAX_VALUE);
            chip.setStyle("-fx-background-color: white; -fx-text-fill: " + chipColor + ";"
                    + "-fx-font-size: " + chipFontSize + "; -fx-padding: 1 5; -fx-background-radius: 3;"
                    + "-fx-border-color: " + chipColor + "; -fx-border-radius: 3; -fx-border-width: 1;"
                    + "-fx-font-weight: bold;");
            entryArea.getChildren().add(chip);
            shown++;
        }

        for (EventRecord ev : dayEvents) {
            if (shown >= maxChips) {
                Label more = new Label("+" + (totalItems - shown) + " more");
                more.setStyle("-fx-font-size: " + chipFontSize + "; -fx-text-fill: #888888; -fx-padding: 1 2;");
                entryArea.getChildren().add(more);
                break;
            }
            String label = (ev.title != null && !ev.title.isBlank()) ? ev.title : "Event";
            String time = fmt12hShort(ev.startTime);
            String text = (time.isEmpty() ? "" : time + " ") + label;
            if (text.length() > maxLen) text = text.substring(0, maxLen - 1) + "…";
            Label chip = new Label(text);
            chip.setMaxWidth(Double.MAX_VALUE);
            chip.setStyle("-fx-background-color: #fdf1f1; -fx-text-fill: " + accentColor + ";"
                    + "-fx-font-size: " + chipFontSize + "; -fx-padding: 2 6; -fx-background-radius: 3;"
                    + "-fx-border-color: " + accentColor + "; -fx-border-radius: 3; -fx-border-width: 1;"
                    + "-fx-cursor: hand;");
            chip.setOnMouseClicked(e -> {
                e.consume();
                showEventDetailDialog(ev);
            });
            entryArea.getChildren().add(chip);
            shown++;
        }

        for (HomeworkRecord r : dayItems) {
            if (shown >= maxChips) {
                Label more = new Label("+" + (totalItems - shown) + " more");
                more.setStyle("-fx-font-size: " + chipFontSize + "; -fx-text-fill: #888888; -fx-padding: 1 2;");
                entryArea.getChildren().add(more);
                break;
            }
            String raw  = (r.subject != null && !r.subject.isBlank()) ? r.subject : r.task;
            String text = raw.length() > maxLen ? raw.substring(0, maxLen - 1) + "…" : raw;
            String chipColor;
            if (r.done) chipColor = "#aaaaaa";
            else if (r.color != null && !r.color.isBlank()) chipColor = r.color;
            else chipColor = accentColor;
            Label chip = new Label(text);
            chip.setMaxWidth(Double.MAX_VALUE);
            chip.setStyle("-fx-background-color: " + chipColor + "; -fx-text-fill: white;"
                    + "-fx-font-size: " + chipFontSize + "; -fx-padding: 2 6; -fx-background-radius: 3;"
                    + "-fx-cursor: hand;");
            chip.setOnMouseClicked(e -> {
                e.consume();
                showAssignmentDetail(r);
            });
            entryArea.getChildren().add(chip);
            shown++;
        }

        cell.getChildren().add(entryArea);
        return cell;
    }

    private static String fmt12hShort(String hhmm) {
        try {
            return LocalTime.parse(hhmm, DateTimeFormatter.ofPattern("HH:mm"))
                            .format(DateTimeFormatter.ofPattern("h:mma")).toLowerCase();
        } catch (Exception e) {
            return hhmm != null ? hhmm : "";
        }
    }

    // ── Homework data ─────────────────────────────────────────────────────────

    private List<HomeworkRecord> loadHomework() {
        if (!Files.exists(AssignmentCompletionController.SAVE_FILE)) return List.of();
        try {
            String json = Files.readString(AssignmentCompletionController.SAVE_FILE);
            Type type = new TypeToken<List<HomeworkRecord>>(){}.getType();
            List<HomeworkRecord> records = AssignmentCompletionController.GSON.fromJson(json, type);
            if (records == null) return List.of();
            List<HomeworkRecord> active = new ArrayList<>();
            boolean migrated = false;
            for (HomeworkRecord r : records) {
                if (r.done) {
                    migrated = true;
                    continue;
                }
                if (r.id == null || r.id.isBlank()) {
                    r.id = UUID.randomUUID().toString();
                    migrated = true;
                }
                active.add(r);
            }
            if (migrated) saveHomework(active);
            return active;
        } catch (IOException e) {
            return List.of();
        }
    }

    private void saveHomework(List<HomeworkRecord> records) {
        try {
            Files.createDirectories(AssignmentCompletionController.SAVE_FILE.getParent());
            Files.writeString(AssignmentCompletionController.SAVE_FILE,
                    AssignmentCompletionController.GSON.toJson(records));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private List<EventRecord> loadEvents() {
        if (!Files.exists(EVENT_FILE)) return List.of();
        try {
            String json = Files.readString(EVENT_FILE);
            Type type = new TypeToken<List<EventRecord>>(){}.getType();
            List<EventRecord> records = AssignmentCompletionController.GSON.fromJson(json, type);
            return records != null ? records : List.of();
        } catch (IOException e) {
            return List.of();
        }
    }

    private void saveEvents(List<EventRecord> records) {
        try {
            Files.createDirectories(EVENT_FILE.getParent());
            Files.writeString(EVENT_FILE, AssignmentCompletionController.GSON.toJson(records));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private VBox buildEventDayCard(EventRecord e) {
        String color = accentColor;

        VBox card = new VBox(5);
        card.setPadding(new Insets(12, 16, 12, 16));
        card.getStyleClass().add("motion-card");
        card.setStyle("-fx-background-color: white;"
                + "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + color + ";"
                + "-fx-border-width: 1 1 1 4;"
                + "-fx-background-radius: 6; -fx-border-radius: 6;"
                + "-fx-cursor: hand;");

        String title = (e.title != null && !e.title.isBlank()) ? e.title : "Event";
        Label titleLbl = new Label(title);
        titleLbl.setStyle("-fx-font-size: 15; -fx-font-weight: bold; -fx-text-fill: #222222;");
        card.getChildren().add(titleLbl);

        String timeText = fmt12h(e.startTime) + " - " + fmt12h(e.endTime);
        Label timeLbl = new Label(timeText);
        timeLbl.setStyle("-fx-font-size: 12; -fx-text-fill: #666666;");
        card.getChildren().add(timeLbl);
        card.setOnMouseClicked(ev -> showEventDetailDialog(e));
        return card;
    }

    private void showEventDetailDialog(EventRecord event) {
        String headerColor = accentColor;

        HBox header = new HBox(10);
        header.setStyle("-fx-background-color: " + headerColor + "; -fx-padding: 14 20;");
        header.setAlignment(Pos.CENTER_LEFT);
        Label lblApp = new Label("LabLife");
        lblApp.setStyle("-fx-text-fill: white; -fx-font-size: 18; -fx-font-weight: bold;");
        Label lblSub = new Label("/ Event Details");
        lblSub.setStyle("-fx-text-fill: rgba(255,255,255,0.75); -fx-font-size: 13;");
        header.getChildren().addAll(lblApp, lblSub);

        VBox content = new VBox(10);
        content.setPadding(new Insets(24));
        content.setStyle("-fx-background-color: #f4f4f4;");

        Label title = new Label((event.title != null && !event.title.isBlank()) ? event.title : "Event");
        title.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #222222;");
        content.getChildren().add(title);

        String dateText = "Date: " + LocalDate.parse(event.date).format(DateTimeFormatter.ofPattern("MMMM d, yyyy"));
        Label dateLbl = new Label(dateText);
        dateLbl.setStyle("-fx-font-size: 12; -fx-text-fill: #555555;");
        content.getChildren().add(dateLbl);

        String timeText = "Time: " + fmt12h(event.startTime) + " - " + fmt12h(event.endTime);
        Label timeLbl = new Label(timeText);
        timeLbl.setStyle("-fx-font-size: 12; -fx-text-fill: #555555;");
        content.getChildren().add(timeLbl);

        Button deleteBtn = new Button("Delete Event");
        deleteBtn.setStyle("-fx-background-color: #b71c1c; -fx-text-fill: white;"
                + "-fx-padding: 8 18; -fx-background-radius: 4; -fx-cursor: hand; -fx-font-weight: bold;");
        Button closeBtn = new Button("Close");
        closeBtn.setStyle("-fx-background-color: " + headerColor + "; -fx-text-fill: white;"
                + "-fx-padding: 8 18; -fx-background-radius: 4; -fx-cursor: hand; -fx-font-weight: bold;");
        HBox buttonRow = new HBox(10, deleteBtn, closeBtn);
        buttonRow.setAlignment(Pos.CENTER_RIGHT);
        content.getChildren().add(buttonRow);

        BorderPane root = new BorderPane();
        root.setTop(header);
        root.setCenter(content);

        Stage detail = new Stage();
        detail.initModality(Modality.APPLICATION_MODAL);
        detail.setTitle("Event Details - LabLife");
        detail.setResizable(false);
        detail.setScene(new Scene(root, 430, 260));

        closeBtn.setOnAction(e -> detail.close());
        deleteBtn.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Delete this event?", ButtonType.YES, ButtonType.NO);
            confirm.setTitle("LabLife");
            confirm.setHeaderText(null);
            confirm.showAndWait().ifPresent(choice -> {
                if (choice == ButtonType.YES) {
                    deleteEventById(event.id);
                    detail.close();
                    renderCalendar();
                }
            });
        });

        detail.showAndWait();
    }

    private void deleteEventById(String eventId) {
        List<EventRecord> events = new ArrayList<>(loadEvents());
        events.removeIf(e -> eventId != null && eventId.equals(e.id));
        saveEvents(events);
    }

    private void showAddEventDialog(LocalDate selectedDate) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Add Event - LabLife");
        dialog.setHeaderText(null);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().setStyle("-fx-background-color: #fffdfb;");

        TextField titleField = new TextField();
        titleField.setPromptText("Enter event title");
        titleField.setPrefWidth(320);
        titleField.setStyle("-fx-background-color: white; -fx-border-color: #c9b7b7; -fx-border-radius: 6;"
                + "-fx-background-radius: 6; -fx-padding: 8 10; -fx-font-size: 13;");

        ComboBox<Integer> monthBox = new ComboBox<>();
        for (int m = 1; m <= 12; m++) monthBox.getItems().add(m);
        monthBox.setValue(selectedDate.getMonthValue());
        monthBox.setPrefWidth(100);

        ComboBox<Integer> dayBox = new ComboBox<>();
        dayBox.setPrefWidth(90);
        ComboBox<Integer> yearBox = new ComboBox<>();
        for (int y = selectedDate.getYear() - 1; y <= selectedDate.getYear() + 2; y++) yearBox.getItems().add(y);
        yearBox.setValue(selectedDate.getYear());
        yearBox.setPrefWidth(110);

        Runnable refillDays = () -> {
            int year = yearBox.getValue();
            int month = monthBox.getValue();
            int maxDay = YearMonth.of(year, month).lengthOfMonth();
            int current = dayBox.getValue() != null ? dayBox.getValue() : selectedDate.getDayOfMonth();
            dayBox.getItems().clear();
            for (int d = 1; d <= maxDay; d++) dayBox.getItems().add(d);
            dayBox.setValue(Math.min(current, maxDay));
        };
        refillDays.run();
        monthBox.setOnAction(e -> refillDays.run());
        yearBox.setOnAction(e -> refillDays.run());

        List<String> timeOptions = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            for (int m = 0; m < 60; m += 15) {
                timeOptions.add(String.format("%02d:%02d", h, m));
            }
        }

        ComboBox<String> startBox = new ComboBox<>();
        startBox.getItems().addAll(timeOptions);
        startBox.setValue("08:00");
        startBox.setPrefWidth(130);
        ComboBox<String> endBox = new ComboBox<>();
        endBox.getItems().addAll(timeOptions);
        endBox.setValue("09:00");
        endBox.setPrefWidth(130);

        String comboStyle = "-fx-background-color: white; -fx-border-color: #c9b7b7; -fx-border-radius: 6;"
                + "-fx-background-radius: 6; -fx-font-size: 13;";
        monthBox.setStyle(comboStyle);
        dayBox.setStyle(comboStyle);
        yearBox.setStyle(comboStyle);
        startBox.setStyle(comboStyle);
        endBox.setStyle(comboStyle);

        Label headerTitle = new Label("Create Event");
        headerTitle.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: " + accentColor + ";");
        Label headerSub = new Label("Add a title, choose the date, and set a time range.");
        headerSub.setStyle("-fx-font-size: 12; -fx-text-fill: #666666;");

        Label eventLbl = new Label("Event");
        Label monthLbl = new Label("Month");
        Label dayLbl = new Label("Day");
        Label yearLbl = new Label("Year");
        Label startLbl = new Label("Start");
        Label endLbl = new Label("End");
        String labelStyle = "-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: #4a4a4a;";
        eventLbl.setStyle(labelStyle);
        monthLbl.setStyle(labelStyle);
        dayLbl.setStyle(labelStyle);
        yearLbl.setStyle(labelStyle);
        startLbl.setStyle(labelStyle);
        endLbl.setStyle(labelStyle);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.add(eventLbl, 0, 0);
        grid.add(titleField, 1, 0, 3, 1);
        grid.add(monthLbl, 0, 1);
        grid.add(monthBox, 1, 1);
        grid.add(dayLbl, 2, 1);
        grid.add(dayBox, 3, 1);
        grid.add(yearLbl, 0, 2);
        grid.add(yearBox, 1, 2);
        grid.add(startLbl, 0, 3);
        grid.add(startBox, 1, 3);
        grid.add(endLbl, 2, 3);
        grid.add(endBox, 3, 3);

        VBox content = new VBox(12, headerTitle, headerSub, grid);
        content.setPadding(new Insets(16));
        content.setStyle("-fx-background-color: #fffdfb;");
        dialog.getDialogPane().setContent(content);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.setText("Save Event");
        okButton.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: white; -fx-font-weight: bold;"
                + "-fx-background-radius: 6; -fx-padding: 8 16; -fx-cursor: hand;");
        Button cancelButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
        cancelButton.setText("Cancel");
        cancelButton.setStyle("-fx-background-color: white; -fx-text-fill: #555555; -fx-font-weight: bold;"
                + "-fx-border-color: #c9b7b7; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 8 16; -fx-cursor: hand;");

        dialog.showAndWait().ifPresent(result -> {
            if (result != ButtonType.OK) return;

            String title = titleField.getText() != null ? titleField.getText().trim() : "";
            if (title.isBlank()) {
                Alert alert = new Alert(Alert.AlertType.WARNING, "Please enter an event title.");
                alert.setHeaderText(null);
                alert.setTitle("LabLife");
                alert.showAndWait();
                return;
            }

            LocalTime start = LocalTime.parse(startBox.getValue(), DateTimeFormatter.ofPattern("HH:mm"));
            LocalTime end = LocalTime.parse(endBox.getValue(), DateTimeFormatter.ofPattern("HH:mm"));
            if (!end.isAfter(start)) {
                Alert alert = new Alert(Alert.AlertType.WARNING, "End time must be after start time.");
                alert.setHeaderText(null);
                alert.setTitle("LabLife");
                alert.showAndWait();
                return;
            }

            LocalDate eventDate = LocalDate.of(yearBox.getValue(), monthBox.getValue(), dayBox.getValue());
            List<EventRecord> events = new ArrayList<>(loadEvents());
            EventRecord rec = new EventRecord();
            rec.id = UUID.randomUUID().toString();
            rec.title = title;
            rec.date = eventDate.toString();
            rec.startTime = startBox.getValue();
            rec.endTime = endBox.getValue();
            events.add(rec);
            saveEvents(events);
            renderCalendar();
        });
    }

    // ── Navigation handlers ───────────────────────────────────────────────────

    @FXML private void onPrevMonth() {
        if      (viewMode == ViewMode.DAY)   currentDay       = currentDay.minusDays(1);
        else if (viewMode == ViewMode.WEEK)  currentWeekStart = currentWeekStart.minusWeeks(1);
        else                                 currentMonth     = currentMonth.minusMonths(1);
        renderCalendar();
    }

    @FXML private void onNextMonth() {
        if      (viewMode == ViewMode.DAY)   currentDay       = currentDay.plusDays(1);
        else if (viewMode == ViewMode.WEEK)  currentWeekStart = currentWeekStart.plusWeeks(1);
        else                                 currentMonth     = currentMonth.plusMonths(1);
        renderCalendar();
    }

    @FXML private void onToday() {
        today            = LocalDate.now();
        currentMonth     = YearMonth.now();
        currentWeekStart = weekStartFor(today);
        currentDay       = today;
        renderCalendar();
    }

    @FXML private void onToggleView() {
        if (viewMode == ViewMode.WEEK) {
            viewMode     = ViewMode.MONTH;
            currentMonth = YearMonth.from(currentWeekStart.plusDays(3));
            btnViewToggle.setText("Week");
        } else if (viewMode == ViewMode.MONTH) {
            viewMode         = ViewMode.WEEK;
            LocalDate anchor = currentMonth.equals(YearMonth.from(today))
                    ? today : currentMonth.atDay(1);
            currentWeekStart = weekStartFor(anchor);
            btnViewToggle.setText("Month");
        } else {
            // DAY → Week containing that day
            viewMode         = ViewMode.WEEK;
            currentWeekStart = weekStartFor(currentDay);
            btnViewToggle.setText("Month");
        }
        renderCalendar();
    }

    @FXML
    private void onSettings() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Planner Settings - LabLife");
        dialog.setHeaderText("Customize Planner");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<Integer> fontBox = new ComboBox<>();
        fontBox.getItems().addAll(10, 12, 14, 16, 18, 20);
        fontBox.setValue(dayNumberFontSize);
        fontBox.setPrefWidth(180);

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
                "Purple"
        );
        colorBox.setValue(labelForAccent(accentColor));
        colorBox.setPrefWidth(180);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(10, 10, 0, 10));
        grid.add(new Label("Day Number Size"), 0, 0);
        grid.add(fontBox, 1, 0);
        grid.add(new Label("Accent Color"), 0, 1);
        grid.add(colorBox, 1, 1);

        dialog.getDialogPane().setContent(grid);
        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.setStyle("-fx-background-color: " + accentColor + "; -fx-text-fill: white; -fx-font-weight: bold;");

        dialog.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                dayNumberFontSize = fontBox.getValue();
                accentColor = accentForLabel(colorBox.getValue());
                SharedUiSettings.setFontSize(dayNumberFontSize);
                SharedUiSettings.setAccentColor(accentColor);
                applyAccentTheme();
                renderCalendar();
            }
        });
    }

    private String accentForLabel(String label) {
        return switch (label) {
            case "Rosewood" -> "#65000B";
            case "Brick Red" -> "#8B1A1A";
            case "Wine" -> "#722F37";
            case "Cranberry" -> "#9E1B32";
            case "Royal Blue" -> "#1E40AF";
            case "Sky Blue" -> "#0284C7";
            case "Teal" -> "#0F766E";
            case "Forest Green" -> "#166534";
            case "Orange" -> "#C2410C";
            case "Golden Yellow" -> "#CA8A04";
            case "Purple" -> "#6D28D9";
            default -> "#800000";
        };
    }

    private String labelForAccent(String color) {
        return switch (color) {
            case "#65000B" -> "Rosewood";
            case "#8B1A1A" -> "Brick Red";
            case "#722F37" -> "Wine";
            case "#9E1B32" -> "Cranberry";
            case "#1E40AF" -> "Royal Blue";
            case "#0284C7" -> "Sky Blue";
            case "#0F766E" -> "Teal";
            case "#166534" -> "Forest Green";
            case "#C2410C" -> "Orange";
            case "#CA8A04" -> "Golden Yellow";
            case "#6D28D9" -> "Purple";
            default -> "Classic Maroon";
        };
    }

    // ── Feature sidebar handlers ──────────────────────────────────────────────

    @FXML private void onHomeworkEntry() {
        openEntryDialog(null, "New Assignment — LabLife");
    }

    private void openEntryDialog(Assignment prefill, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(
                App.class.getResource("fxml/planner/homework-entry.fxml"));
            Parent root = loader.load();

            HomeworkEntryController ctrl = loader.getController();
            if (prefill != null) ctrl.loadAssignment(prefill);
            ctrl.setOnSaveCallback((Assignment a) -> {
                saveAssignment(a);
                renderCalendar();
            });

            Stage dialog = new Stage();
            dialog.setTitle(title);
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setScene(new Scene(root));
            dialog.setResizable(false);
            dialog.showAndWait();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void openEditDialog(HomeworkRecord hwRecord) {
        try {
            FXMLLoader loader = new FXMLLoader(
                App.class.getResource("fxml/planner/assignment-edit.fxml"));
            Parent root = loader.load();

            AssignmentEditController ctrl = loader.getController();
            ctrl.loadAssignment(recordToAssignment(hwRecord));
            ctrl.setOnSaveCallback((Assignment a) -> {
                saveAssignment(a);
                renderCalendar();
            });

            Stage dialog = new Stage();
            dialog.setTitle("Edit Assignment — LabLife");
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setScene(new Scene(root));
            dialog.setResizable(false);
            dialog.showAndWait();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void saveAssignment(Assignment a) {
        List<HomeworkRecord> records = new ArrayList<>(loadHomework());

        // Find existing by id (edit) or append (new).
        HomeworkRecord r = null;
        if (a.id != null) {
            for (HomeworkRecord existing : records) {
                if (a.id.equals(existing.id)) { r = existing; break; }
            }
        }
        boolean isNew = (r == null);
        if (isNew) {
            r = new HomeworkRecord();
            r.id   = (a.id != null) ? a.id : UUID.randomUUID().toString();
            r.done = false;
            records.add(r);
        }

        r.subject     = a.subject;
        r.task        = a.title;
        r.type        = a.type;
        r.description = a.description;
        r.color       = a.color;
        if (a.dueDate != null) {
            r.dueDate        = a.dueDate.toString();
            r.dueDateDisplay = a.dueDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy"));
        } else {
            r.dueDate        = null;
            r.dueDateDisplay = "—";
        }

        saveHomework(records);
    }

    private void showAssignmentDetail(HomeworkRecord r) {
        String headerColor = (r.color != null && !r.color.isBlank()) ? r.color : accentColor;

        HBox header = new HBox(10);
        header.setStyle("-fx-background-color: " + headerColor + "; -fx-padding: 14 20;");
        header.setAlignment(Pos.CENTER_LEFT);
        Label lblApp = new Label("LabLife");
        lblApp.setStyle("-fx-text-fill: white; -fx-font-size: 18; -fx-font-weight: bold;");
        Label lblSub = new Label("/ Assignment Details");
        lblSub.setStyle("-fx-text-fill: rgba(255,255,255,0.7); -fx-font-size: 13;");
        header.getChildren().addAll(lblApp, lblSub);

        VBox content = new VBox(10);
        content.setPadding(new Insets(24));
        content.setStyle("-fx-background-color: #f4f4f4;");

        Label lblTitle = new Label(r.task != null ? r.task : "Untitled");
        lblTitle.setStyle("-fx-font-size: 17; -fx-font-weight: bold; -fx-text-fill: #222222; -fx-wrap-text: true;");
        lblTitle.setMaxWidth(340);
        content.getChildren().add(lblTitle);

        if (r.type        != null && !r.type.isBlank())        content.getChildren().add(detailRow("Type",    r.type));
        if (r.subject     != null && !r.subject.isBlank())     content.getChildren().add(detailRow("Subject", r.subject));
        if (r.dueDateDisplay != null && !r.dueDateDisplay.equals("—")) content.getChildren().add(detailRow("Due",     r.dueDateDisplay));
        content.getChildren().add(detailRow("Status", r.done ? "Completed" : "Pending"));
        if (r.description != null && !r.description.isBlank()) content.getChildren().add(detailRow("Notes",   r.description));

        Button editBtn = new Button("Edit");
        editBtn.setStyle("-fx-background-color: #e0e0e0; -fx-text-fill: #444444;"
                + "-fx-padding: 8 22; -fx-background-radius: 4; -fx-cursor: hand;"
                + "-fx-font-size: 13;");
        Button closeBtn = new Button("Close");
        closeBtn.setStyle("-fx-background-color: " + headerColor + "; -fx-text-fill: white;"
                + "-fx-padding: 8 22; -fx-background-radius: 4; -fx-cursor: hand;"
                + "-fx-font-size: 13; -fx-font-weight: bold;");
        HBox btnRow = new HBox(10, editBtn, closeBtn);
        btnRow.setAlignment(Pos.CENTER_RIGHT);
        btnRow.setPadding(new Insets(8, 0, 0, 0));
        content.getChildren().add(btnRow);

        BorderPane root = new BorderPane();
        root.setTop(header);
        root.setCenter(content);

        Stage detail = new Stage();
        detail.initModality(Modality.APPLICATION_MODAL);
        detail.setTitle("Assignment Details — LabLife");
        detail.setResizable(false);
        detail.setScene(new Scene(root, 400, 320));
        closeBtn.setOnAction(e -> detail.close());
        editBtn.setOnAction(e -> {
            detail.close();
            openEditDialog(r);
        });
        detail.showAndWait();
    }

    private Assignment recordToAssignment(HomeworkRecord r) {
        LocalDate due = (r.dueDate != null && !r.dueDate.isBlank())
                ? LocalDate.parse(r.dueDate) : null;
        return new Assignment(
                r.id,
                r.task,
                r.type,
                r.subject,
                null,           // startDate isn't persisted on records
                due,
                r.description,
                r.color
        );
    }

    private HBox detailRow(String label, String value) {
        Label lbl = new Label(label + ":");
        lbl.setStyle("-fx-font-weight: bold; -fx-text-fill: #555555; -fx-font-size: 12; -fx-min-width: 65;");
        Label val = new Label(value);
        val.setStyle("-fx-text-fill: #333333; -fx-font-size: 12; -fx-wrap-text: true;");
        val.setMaxWidth(280);
        HBox row = new HBox(8, lbl, val);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    @FXML private void onOpenDashboard() {
        try {
            javafx.scene.Parent root = new FXMLLoader(
                App.class.getResource("fxml/planner/today-dashboard.fxml")).load();
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setScene(new javafx.scene.Scene(root, 900, 640));
            stage.setTitle("LabLife — Today's Overview");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML private void onAssignmentCompletion() { loadFeatureView("planner/assignment-completion.fxml"); }
    @FXML private void onOverdueWork()          { loadFeatureView("planner/overdue-work.fxml"); }
    @FXML private void onAssessmentCalendar()   { loadFeatureView("planner/assessment-calendar.fxml"); }
    @FXML private void onDueDateReminders()     { System.out.println("[LabLife] Opening feature: Due Date Reminders"); }
    @FXML private void onColorPlanner()         { loadFeatureView("planner/color-coded-planner.fxml"); }
    @FXML private void onFocusTimer()           { loadFeatureView("planner/focus-timer.fxml"); }
    @FXML private void onLABRetreats()          { loadFeatureView("planner/lab-retreats.fxml"); }
    @FXML private void onRecurringSchedule()    { loadFeatureView("planner/recurring-schedule.fxml"); }
    @FXML private void onReminders()            { loadFeatureView("planner/reminders.fxml"); }
    @FXML private void onNotes()                { loadFeatureView("planner/notes.fxml"); }
    @FXML private void onResourceLinks()        { loadFeatureView("planner/resource-links.fxml"); }
    @FXML private void onFlashcards()           { loadFeatureView("planner/flashcards.fxml"); }
    @FXML private void onAssignmentNotes()      { loadFeatureView("planner/assignment-notes.fxml"); }
    @FXML private void onSchoologySync()        { loadFeatureView("planner/schoology-sign-in.fxml"); }
    @FXML private void onHighSchoolSchedule()   { loadFeatureView("planner/high-school-schedule.fxml"); }
    @FXML private void onHighSchoolAttendance() { loadFeatureView("planner/high-school-attendance.fxml"); }
    @FXML private void onWriterCenter()         { loadFeatureView("planner/writer-center.fxml"); }
    @FXML private void onLaptopRequest()        { loadFeatureView("planner/laptop-request.fxml"); }
    @FXML private void onCourseCatalog()        { loadFeatureView("planner/course-catalog.fxml"); }
    @FXML private void onFourYearPlan()         { loadFeatureView("planner/four-year-plan.fxml"); }
    @FXML private void onGradeCalculator()      { loadFeatureView("planner/grade-calculator.fxml"); }

    // ── Recurring schedule helpers ────────────────────────────────────────────

    private List<RecurringScheduleBlock> loadRecurringBlocks() {
        if (!Files.exists(RecurringScheduleController.SAVE_FILE)) return List.of();
        try {
            String json = Files.readString(RecurringScheduleController.SAVE_FILE);
            java.lang.reflect.Type type =
                new com.google.gson.reflect.TypeToken<List<RecurringScheduleBlock>>(){}.getType();
            List<RecurringScheduleBlock> records =
                AssignmentCompletionController.GSON.fromJson(json, type);
            return records != null ? records : List.of();
        } catch (IOException e) {
            return List.of();
        }
    }

    private VBox buildRecurringDayCard(RecurringScheduleBlock b) {
        String color = (b.color != null && !b.color.isBlank()) ? b.color : "#800000";

        VBox card = new VBox(5);
        card.setPadding(new Insets(12, 16, 12, 16));
        card.getStyleClass().add("motion-card");
        card.setStyle(
            "-fx-background-color: white;" +
            "-fx-border-color: #e0e0e0 #e0e0e0 #e0e0e0 " + color + ";" +
            "-fx-border-width: 1 1 1 4; -fx-background-radius: 6; -fx-border-radius: 6;"
        );

        Label title = new Label(b.title != null ? b.title : "Untitled");
        title.setStyle("-fx-font-size: 15; -fx-font-weight: bold; -fx-text-fill: #222222;");
        card.getChildren().add(title);

        Label timeLbl = new Label(fmt12h(b.startTime) + " – " + fmt12h(b.endTime));
        timeLbl.setStyle("-fx-font-size: 12; -fx-text-fill: #666666;");
        card.getChildren().add(timeLbl);

        if (b.subject != null && !b.subject.isBlank()) {
            Label subjectLbl = new Label(b.subject);
            subjectLbl.setStyle("-fx-font-size: 12; -fx-text-fill: #888888;");
            card.getChildren().add(subjectLbl);
        }
        return card;
    }

    private static String fmt12h(String hhmm) {
        try {
            return LocalTime.parse(hhmm, DateTimeFormatter.ofPattern("HH:mm"))
                            .format(DateTimeFormatter.ofPattern("h:mm a"));
        } catch (Exception e) {
            return hhmm != null ? hhmm : "";
        }
    }

    @FXML
    private void onFeatureHoverIn(MouseEvent event) {
        if (event.getSource() instanceof Button btn) {
            btn.setScaleX(1.04);
            btn.setScaleY(1.04);
        }
    }

    @FXML
    private void onFeatureHoverOut(MouseEvent event) {
        if (event.getSource() instanceof Button btn) {
            btn.setScaleX(1.0);
            btn.setScaleY(1.0);
        }
    }

    private void loadFeatureView(String fxmlName) {
        if (calendarCenter == null) {
            calendarCenter = rootPane.getCenter();
        }
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/edu/uchicago/ucls/lablife/fxml/" + fxmlName));
            Node view = loader.load();

            Object ctrl = loader.getController();
            Runnable backAction = () -> {
                renderCalendar();
                rootPane.setCenter(calendarCenter);
            };
            if (ctrl instanceof AssignmentCompletionController acc) {
                acc.setOnBack(backAction);
            } else if (ctrl instanceof RecurringScheduleController rsc) {
                rsc.setOnBack(backAction);
            } else if (ctrl instanceof AssessmentCalendarController acc) {
                acc.setOnBack(backAction);
                acc.setOnAddAssessment(() -> {
                    openEntryDialog(null, "New Assessment — LabLife");
                    acc.refresh();
                });
            } else if (ctrl instanceof CalendarSyncController csc) {
                csc.setOnBack(backAction);
            } else if (ctrl instanceof OverdueWorkController owc) {
                owc.setOnBack(backAction);
            } else if (ctrl instanceof ColorCodedPlannerController ccp) {
                ccp.setOnBack(backAction);
            } else if (ctrl instanceof AssignmentNotesController anc) {
                anc.setOnBack(backAction);
            } else if (ctrl instanceof NotesController nc) {
                nc.setOnBack(backAction);
            } else if (ctrl instanceof ResourceLinksController rlc) {
                rlc.setOnBack(backAction);
            } else if (ctrl instanceof FlashcardsController fc) {
                fc.setOnBack(backAction);
            } else if (ctrl instanceof RemindersController rc) {
                rc.setOnBack(backAction);
            } else if (ctrl instanceof LABRetreatsController lrc) {
                lrc.setOnBack(backAction);
            } else if (ctrl instanceof FocusTimerController ftc) {
                ftc.setOnBack(backAction);
            } else if (ctrl instanceof SchoologySignInController ssc) {
                ssc.setOnBack(() -> {
                    renderCalendar();
                    rootPane.setCenter(calendarCenter);
                });
            } else if (ctrl instanceof HighSchoolScheduleController hsc) {
                hsc.setOnBack(backAction);
            } else if (ctrl instanceof HighSchoolAttendanceController hsac) {
                hsac.setOnBack(backAction);
            } else if (ctrl instanceof WriterCenterController wcc) {
                wcc.setOnBack(backAction);
            } else if (ctrl instanceof LaptopRequestController lrc) {
                lrc.setOnBack(backAction);
            } else if (ctrl instanceof CourseCatalogController ccc) {
                ccc.setOnBack(backAction);
            } else if (ctrl instanceof FourYearPlanController fyp) {
                fyp.setOnBack(backAction);
            } else if (ctrl instanceof GradeCalculatorController gc) {
                gc.setOnBack(backAction);
            }

            rootPane.setCenter(view);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
