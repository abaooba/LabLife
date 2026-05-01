package edu.uchicago.ucls.lablife.schoology;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.controllers.planner.HomeworkRecord;
import edu.uchicago.ucls.lablife.schoology.dto.SchoologyAssignment;
import edu.uchicago.ucls.lablife.schoology.dto.SchoologyCourse;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Fetches assignments from Schoology and merges them into the local homework.json.
 * Tracks imported IDs in schoology-imported.json to avoid duplicates across syncs.
 */
public class SchoogySyncService {

    private static final Path HOMEWORK_FILE = Paths.get(System.getProperty("user.home"), ".lablife", "homework.json");
    private static final Path IMPORTED_FILE = Paths.get(System.getProperty("user.home"), ".lablife", "schoology-imported.json");

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");

    private final SchoologyApiClient api;

    public SchoogySyncService(String consumerKey, String consumerSecret) {
        this.api = new SchoologyApiClient(consumerKey, consumerSecret);
    }

    /** Result of a sync run, broken out by type so the UI can summarize. */
    public static class SyncResult {
        public int homeworkAdded;
        public int testsAdded;
        public int projectsAdded;
        public int studySessionsAdded;

        public int totalAssignments() {
            return homeworkAdded + testsAdded + projectsAdded;
        }
    }

    /** Convenience: sync without auto-generating study plans. */
    public SyncResult sync(String userId) throws Exception {
        return sync(userId, false);
    }

    /**
     * Syncs all assignments for the given Schoology user ID.
     * @param autoStudyPlan when true, creates study session entries for each new Test
     */
    public SyncResult sync(String userId, boolean autoStudyPlan) throws Exception {
        Set<String> imported = loadImported();
        List<HomeworkRecord> existing = loadHomework();

        List<SchoologyCourse> courses = api.getUserSections(userId);
        List<HomeworkRecord> toAdd = new ArrayList<>();
        List<HomeworkRecord> studyToAdd = new ArrayList<>();
        SyncResult result = new SyncResult();

        for (int i = 0; i < courses.size(); i++) {
            SchoologyCourse course = courses.get(i);
            List<SchoologyAssignment> assignments = api.getSectionAssignments(course.id);
            for (SchoologyAssignment a : assignments) {
                String importKey = "schoology-" + a.id;
                if (imported.contains(importKey)) continue;

                HomeworkRecord rec = SchoologyMapper.toHomeworkRecord(a, course, i);
                toAdd.add(rec);
                imported.add(importKey);

                switch (rec.type) {
                    case "Test"     -> result.testsAdded++;
                    case "Project"  -> result.projectsAdded++;
                    default         -> result.homeworkAdded++;
                }

                if (autoStudyPlan && "Test".equals(rec.type) && rec.dueDate != null) {
                    studyToAdd.addAll(generateStudySessions(rec));
                }
            }
        }

        if (!toAdd.isEmpty() || !studyToAdd.isEmpty()) {
            existing.addAll(toAdd);
            existing.addAll(studyToAdd);
            saveHomework(existing);
            saveImported(imported);
            result.studySessionsAdded = studyToAdd.size();
        }

        return result;
    }

    /** Generates a simple weekday-only study schedule for the 7 days leading up to a test. */
    private List<HomeworkRecord> generateStudySessions(HomeworkRecord test) {
        List<HomeworkRecord> sessions = new ArrayList<>();
        LocalDate due = LocalDate.parse(test.dueDate);
        LocalDate today = LocalDate.now();

        for (int daysBefore = 7; daysBefore >= 1; daysBefore--) {
            LocalDate sessionDate = due.minusDays(daysBefore);
            if (sessionDate.isBefore(today)) continue;

            DayOfWeek dow = sessionDate.getDayOfWeek();
            if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) continue;

            HomeworkRecord s = new HomeworkRecord();
            s.id             = "schoology-study-" + test.id + "-" + sessionDate;
            s.task           = "Study: " + test.task;
            s.subject        = test.subject;
            s.type           = "Study";
            s.color          = "#1565C0";
            s.dueDate        = sessionDate.toString();
            s.dueDateDisplay = sessionDate.format(DISPLAY_FMT);
            s.description    = "Auto-generated study session for upcoming test.";
            s.done           = false;
            sessions.add(s);
        }
        return sessions;
    }

    private List<HomeworkRecord> loadHomework() throws IOException {
        if (!Files.exists(HOMEWORK_FILE)) return new ArrayList<>();
        String json = Files.readString(HOMEWORK_FILE);
        Type type = new TypeToken<List<HomeworkRecord>>(){}.getType();
        List<HomeworkRecord> records = GSON.fromJson(json, type);
        if (records == null) return new ArrayList<>();
        for (HomeworkRecord r : records) {
            if (r.id == null || r.id.isBlank()) r.id = UUID.randomUUID().toString();
        }
        return new ArrayList<>(records);
    }

    private void saveHomework(List<HomeworkRecord> records) throws IOException {
        Files.createDirectories(HOMEWORK_FILE.getParent());
        Files.writeString(HOMEWORK_FILE, GSON.toJson(records));
    }

    private Set<String> loadImported() throws IOException {
        if (!Files.exists(IMPORTED_FILE)) return new HashSet<>();
        String json = Files.readString(IMPORTED_FILE);
        Type type = new TypeToken<Set<String>>(){}.getType();
        Set<String> set = GSON.fromJson(json, type);
        return set != null ? new HashSet<>(set) : new HashSet<>();
    }

    private void saveImported(Set<String> ids) throws IOException {
        Files.createDirectories(IMPORTED_FILE.getParent());
        Files.writeString(IMPORTED_FILE, GSON.toJson(ids));
    }
}
