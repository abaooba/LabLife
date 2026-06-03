package edu.uchicago.ucls.lablife.controllers;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import edu.uchicago.ucls.lablife.controllers.planner.AssignmentCompletionController;
import edu.uchicago.ucls.lablife.controllers.planner.EventRecord;
import edu.uchicago.ucls.lablife.controllers.planner.HomeworkRecord;
import edu.uchicago.ucls.lablife.controllers.planner.RecurringScheduleBlock;
import edu.uchicago.ucls.lablife.controllers.planner.RecurringScheduleController;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Backs the "LabLife chatbot". It first <em>scrapes the program</em> for
 * context — a catalog of every LabLife feature plus the student's own live
 * data (assignments, class schedule, events) — then answers questions.
 *
 * <p>When a local open-source model is reachable (Ollama serving {@code gemma2}
 * at {@code localhost:11434}) the scraped context is handed to it as a system
 * prompt for natural conversation. When no model is available the same scraped
 * data still powers a built-in responder, so the bot is useful out of the box.
 *
 * <p>Swap the model with {@code -Dlablife.chat.model=llama3.2} (any model you
 * have pulled in Ollama), or point at a different endpoint with
 * {@code -Dlablife.chat.url=...}.
 */
public class ChatService {

    private static final String OLLAMA_URL =
            System.getProperty("lablife.chat.url", "http://localhost:11434/api/chat");
    private static final String MODEL =
            System.getProperty("lablife.chat.model", "gemma2");

    private static final Path EVENTS_FILE =
            Path.of(System.getProperty("user.home"), ".lablife", "events.json");

    private static final DateTimeFormatter TIME_IN  = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter TIME_OUT = DateTimeFormatter.ofPattern("h:mm a");
    private static final DateTimeFormatter DAY_OUT  = DateTimeFormatter.ofPattern("EEE, MMM d");

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();
    private final Gson gson = new Gson();

    /** One turn of the conversation. {@code role} is "user" or "assistant". */
    public record Msg(String role, String content) {}

    /** True once a local model has answered at least once this session. */
    private boolean modelOnline;

    public boolean isModelOnline() { return modelOnline; }

    public String modelLabel() { return MODEL; }

    /**
     * Answers {@code userMessage} given the prior {@code history}. Tries the
     * local model first; on any failure (not installed, not running, timeout)
     * falls back to the built-in responder over the scraped data.
     */
    public String ask(List<Msg> history, String userMessage) {
        String knowledge = buildKnowledgeBase();
        try {
            String answer = askModel(knowledge, history, userMessage);
            modelOnline = true;
            return answer;
        } catch (Exception e) {
            return localAnswer(userMessage);
        }
    }

    // ── Local open-source model (Ollama) ───────────────────────────────────────

    private String askModel(String system, List<Msg> history, String userMessage)
            throws IOException, InterruptedException {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", system));
        for (Msg m : history) {
            messages.add(Map.of("role", m.role(), "content", m.content()));
        }
        messages.add(Map.of("role", "user", "content", userMessage));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", MODEL);
        body.put("messages", messages);
        body.put("stream", false);

        HttpRequest req = HttpRequest.newBuilder(URI.create(OLLAMA_URL))
                .timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                .build();

        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            throw new IOException("model returned HTTP " + resp.statusCode());
        }
        JsonObject obj = JsonParser.parseString(resp.body()).getAsJsonObject();
        return obj.getAsJsonObject("message").get("content").getAsString().trim();
    }

    // ── Knowledge base: scrape the program ─────────────────────────────────────

    /** Builds the system prompt: who the bot is + app features + the student's data. */
    public String buildKnowledgeBase() {
        LocalDate today = LocalDate.now();
        StringBuilder sb = new StringBuilder();

        sb.append("You are the LabLife assistant, a friendly helper inside the LabLife app for ")
          .append("students at the University of Chicago Laboratory Schools. Answer briefly and ")
          .append("concretely. Use ONLY the information below; if something isn't here, say you ")
          .append("don't have it rather than guessing. Today is ")
          .append(today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy"))).append(".\n\n");

        sb.append("WHAT LABLIFE DOES (features you can point students to):\n")
          .append("- Today's Overview dashboard: schedule, weather, overdue work, upcoming tests, global search.\n")
          .append("- Academic Planner: a month/week/day calendar of homework, tests, quizzes, projects; add/edit assignments.\n")
          .append("- My Schedule: recurring class blocks with times, rooms, and colors.\n")
          .append("- Grade Tracker & GPA / What-If GPA calculator.\n")
          .append("- Flashcards and a focus timer for studying.\n")
          .append("- School Map & Pathfinder: search rooms, get directions around the building.\n")
          .append("- Faculty Directory, Clubs & Club-Match quiz, New Student Hub / orientation checklist.\n")
          .append("- Hyde Park neighborhood guide, CTA transit, complimentary bus, cafeteria menu.\n")
          .append("- Schoology sync, reminders, resource links, four-year plan & course catalog.\n\n");

        List<HomeworkRecord> hw = loadHomework();
        appendAssignments(sb, hw, today);
        appendSchedule(sb, loadBlocks(), today);
        appendEvents(sb, loadEvents(), today);

        return sb.toString();
    }

    private void appendAssignments(StringBuilder sb, List<HomeworkRecord> hw, LocalDate today) {
        if (hw.isEmpty()) {
            sb.append("THE STUDENT'S ASSIGNMENTS: none saved yet.\n\n");
            return;
        }
        sb.append("THE STUDENT'S ASSIGNMENTS (task | type | subject | due | status):\n");
        hw.stream()
          .sorted(Comparator.comparing(r -> r.dueDate == null ? "9999" : r.dueDate))
          .limit(60)
          .forEach(r -> {
              String due = (r.dueDateDisplay != null && !r.dueDateDisplay.isBlank())
                      ? r.dueDateDisplay : "no date";
              boolean overdue = !r.done && r.dueDate != null
                      && r.dueDate.compareTo(today.toString()) < 0;
              String status = r.done ? "done" : overdue ? "OVERDUE" : "pending";
              sb.append("- ").append(nz(r.task, "Untitled"))
                .append(" | ").append(nz(r.type, "—"))
                .append(" | ").append(nz(r.subject, "—"))
                .append(" | ").append(due)
                .append(" | ").append(status).append('\n');
          });
        sb.append('\n');
    }

    private void appendSchedule(StringBuilder sb, List<RecurringScheduleBlock> blocks, LocalDate today) {
        if (blocks.isEmpty()) {
            sb.append("THE STUDENT'S CLASS SCHEDULE: not set up yet.\n\n");
            return;
        }
        sb.append("THE STUDENT'S WEEKLY CLASS SCHEDULE (class | days | time | room):\n");
        for (RecurringScheduleBlock b : blocks) {
            String days = (b.days == null || b.days.isEmpty()) ? "—"
                    : b.days.stream().map(d -> d.substring(0, 1) + d.substring(1, 3).toLowerCase())
                            .collect(Collectors.joining(","));
            sb.append("- ").append(nz(b.title, "Class"))
              .append(" | ").append(days)
              .append(" | ").append(fmtTime(b.startTime)).append("–").append(fmtTime(b.endTime))
              .append(" | ").append(nz(b.room, "—")).append('\n');
        }
        sb.append('\n');
    }

    private void appendEvents(StringBuilder sb, List<EventRecord> events, LocalDate today) {
        List<EventRecord> upcoming = events.stream()
                .filter(e -> e.date != null && e.date.compareTo(today.toString()) >= 0)
                .sorted(Comparator.comparing(e -> e.date))
                .limit(20)
                .collect(Collectors.toList());
        if (upcoming.isEmpty()) {
            sb.append("UPCOMING EVENTS: none saved.\n\n");
            return;
        }
        sb.append("UPCOMING EVENTS (title | date | time):\n");
        for (EventRecord e : upcoming) {
            sb.append("- ").append(nz(e.title, "Event"))
              .append(" | ").append(e.date)
              .append(" | ").append(fmtTime(e.startTime)).append("–").append(fmtTime(e.endTime))
              .append('\n');
        }
        sb.append('\n');
    }

    // ── Built-in fallback responder (no model needed) ──────────────────────────

    private String localAnswer(String question) {
        String q = question.toLowerCase().trim();
        LocalDate today = LocalDate.now();
        List<HomeworkRecord> hw = loadHomework();

        if (containsAny(q, "overdue", "late", "behind")) {
            List<HomeworkRecord> overdue = hw.stream()
                    .filter(r -> !r.done && r.dueDate != null && r.dueDate.compareTo(today.toString()) < 0)
                    .sorted(Comparator.comparing(r -> r.dueDate))
                    .collect(Collectors.toList());
            return overdue.isEmpty() ? "Nothing overdue — you're all caught up. 🎉"
                    : "You have " + overdue.size() + " overdue:\n" + bullets(overdue);
        }
        if (containsAny(q, "today", "due now")) {
            return dueOn(hw, today, "due today");
        }
        if (q.contains("tomorrow")) {
            return dueOn(hw, today.plusDays(1), "due tomorrow");
        }
        if (containsAny(q, "week", "upcoming", "soon", "coming up")) {
            LocalDate end = today.plusDays(7);
            List<HomeworkRecord> soon = hw.stream()
                    .filter(r -> !r.done && r.dueDate != null
                            && r.dueDate.compareTo(today.toString()) >= 0
                            && r.dueDate.compareTo(end.toString()) <= 0)
                    .sorted(Comparator.comparing(r -> r.dueDate))
                    .collect(Collectors.toList());
            return soon.isEmpty() ? "Nothing due in the next 7 days."
                    : "Due in the next 7 days:\n" + bullets(soon);
        }
        if (containsAny(q, "schedule", "class", "classes", "period", "next class")) {
            List<RecurringScheduleBlock> blocks = loadBlocks();
            String dow = today.getDayOfWeek().name();
            List<RecurringScheduleBlock> todayBlocks = blocks.stream()
                    .filter(b -> b.days != null && b.days.contains(dow))
                    .sorted(Comparator.comparing(b -> b.startTime == null ? "99:99" : b.startTime))
                    .collect(Collectors.toList());
            if (todayBlocks.isEmpty()) {
                return blocks.isEmpty()
                        ? "Your class schedule isn't set up yet — add classes under My Schedule."
                        : "No classes scheduled for today.";
            }
            String out = todayBlocks.stream()
                    .map(b -> "• " + fmtTime(b.startTime) + "–" + fmtTime(b.endTime) + "  "
                            + nz(b.title, "Class")
                            + (b.room != null && !b.room.isBlank() ? "  (Room " + b.room + ")" : ""))
                    .collect(Collectors.joining("\n"));
            return "Today's classes:\n" + out;
        }
        if (containsAny(q, "event")) {
            List<EventRecord> events = loadEvents().stream()
                    .filter(e -> e.date != null && e.date.compareTo(today.toString()) >= 0)
                    .sorted(Comparator.comparing(e -> e.date))
                    .limit(10)
                    .collect(Collectors.toList());
            return events.isEmpty() ? "No upcoming events saved."
                    : "Upcoming events:\n" + events.stream()
                        .map(e -> "• " + nz(e.title, "Event") + " — "
                                + LocalDate.parse(e.date).format(DAY_OUT))
                        .collect(Collectors.joining("\n"));
        }
        if (containsAny(q, "map", "room", "find", "where is", "directions")) {
            return "Open the School Map & Pathfinder from the Maps menu — you can search a room "
                    + "number or name and get directions through the building.";
        }
        if (containsAny(q, "grade", "gpa")) {
            return "Use the Grade Tracker to log scores and the GPA / What-If GPA calculator "
                    + "(both in the Planner's SCHOOL section) to see where you stand.";
        }
        if (containsAny(q, "club", "activity", "activities")) {
            return "Check Clubs & Activities under School Culture, or take the Club-Match quiz "
                    + "to find groups that fit your interests.";
        }
        if (containsAny(q, "help", "what can you", "who are you", "hi", "hello", "hey")) {
            return "Hi! I'm the LabLife assistant. Ask me things like \"what's due today?\", "
                    + "\"what's my schedule?\", \"anything overdue?\", \"upcoming events\", or how to "
                    + "use a feature like the map, grades, or clubs.\n\n"
                    + "Tip: for free-form conversation, run a local model with Ollama "
                    + "(`ollama run " + MODEL + "`) and I'll use it automatically.";
        }
        return "I can answer from your planner without an internet model running. Try asking "
                + "\"what's due today / tomorrow / this week\", \"am I overdue\", \"my schedule\", "
                + "or \"upcoming events\". For open-ended chat, start a local model with "
                + "`ollama run " + MODEL + "`.";
    }

    private String dueOn(List<HomeworkRecord> hw, LocalDate date, String label) {
        List<HomeworkRecord> items = hw.stream()
                .filter(r -> !r.done && date.toString().equals(r.dueDate))
                .collect(Collectors.toList());
        return items.isEmpty() ? "Nothing " + label + "."
                : "Here's what's " + label + ":\n" + bullets(items);
    }

    private String bullets(List<HomeworkRecord> items) {
        return items.stream()
                .map(r -> "• " + nz(r.task, "Untitled")
                        + (r.subject != null && !r.subject.isBlank() ? " (" + r.subject + ")" : "")
                        + (r.dueDateDisplay != null && !r.dueDateDisplay.isBlank()
                           && !r.dueDateDisplay.equals("—") ? " — due " + r.dueDateDisplay : ""))
                .collect(Collectors.joining("\n"));
    }

    // ── Data loading (the "scrape") ────────────────────────────────────────────

    private List<HomeworkRecord> loadHomework() {
        return loadList(AssignmentCompletionController.SAVE_FILE,
                new TypeToken<List<HomeworkRecord>>(){}.getType());
    }

    private List<RecurringScheduleBlock> loadBlocks() {
        return loadList(RecurringScheduleController.SAVE_FILE,
                new TypeToken<List<RecurringScheduleBlock>>(){}.getType());
    }

    private List<EventRecord> loadEvents() {
        return loadList(EVENTS_FILE, new TypeToken<List<EventRecord>>(){}.getType());
    }

    private <T> List<T> loadList(Path file, Type type) {
        if (file == null || !Files.exists(file)) return List.of();
        try {
            List<T> list = gson.fromJson(Files.readString(file), type);
            return list != null ? list : List.of();
        } catch (Exception e) {
            return List.of();
        }
    }

    // ── Small helpers ──────────────────────────────────────────────────────────

    private static boolean containsAny(String haystack, String... needles) {
        for (String n : needles) if (haystack.contains(n)) return true;
        return false;
    }

    private static String nz(String s, String fallback) {
        return (s != null && !s.isBlank()) ? s : fallback;
    }

    private static String fmtTime(String hhmm) {
        try {
            return LocalTime.parse(hhmm, TIME_IN).format(TIME_OUT);
        } catch (Exception e) {
            return hhmm != null ? hhmm : "—";
        }
    }
}
