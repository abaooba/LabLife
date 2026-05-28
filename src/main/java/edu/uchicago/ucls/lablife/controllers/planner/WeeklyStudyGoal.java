package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.Locale;

public final class WeeklyStudyGoal {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path SAVE_FILE =
            Paths.get(System.getProperty("user.home"), ".lablife", "weekly-goal.json");

    private static final int DEFAULT_GOAL = 5;

    private static class GoalData {
        int    goal;
        int    sessionsThisWeek;
        String weekKey;

        GoalData(int goal, int sessions, String weekKey) {
            this.goal             = goal;
            this.sessionsThisWeek = sessions;
            this.weekKey          = weekKey;
        }
    }

    private WeeklyStudyGoal() {}

    public static void setGoal(int sessions) {
        GoalData data = load();
        data.goal = Math.max(1, sessions);
        save(data);
    }

    public static int getGoal() { return load().goal; }

    public static int getSessionsThisWeek() {
        GoalData data = load();
        return thisWeekKey().equals(data.weekKey) ? data.sessionsThisWeek : 0;
    }

    /** Called when a focus session completes. Returns the updated count for this week. */
    public static int recordSession() {
        GoalData data = load();
        String   week = thisWeekKey();
        data.sessionsThisWeek = week.equals(data.weekKey) ? data.sessionsThisWeek + 1 : 1;
        data.weekKey          = week;
        if (data.goal <= 0) data.goal = DEFAULT_GOAL;
        save(data);
        return data.sessionsThisWeek;
    }

    /** Returns 0.0–1.0 progress toward this week's goal. */
    public static double getProgress() {
        int goal = Math.max(1, getGoal());
        return Math.min(1.0, getSessionsThisWeek() / (double) goal);
    }

    public static String summary() {
        int sessions = getSessionsThisWeek();
        int goal     = Math.max(1, getGoal());
        return sessions + " / " + goal + " sessions this week";
    }

    private static String thisWeekKey() {
        LocalDate today = LocalDate.now();
        int week = today.get(WeekFields.of(Locale.US).weekOfWeekBasedYear());
        return today.getYear() + "-W" + String.format("%02d", week);
    }

    private static GoalData load() {
        if (!Files.exists(SAVE_FILE)) return new GoalData(DEFAULT_GOAL, 0, "");
        try {
            GoalData data = GSON.fromJson(Files.readString(SAVE_FILE), GoalData.class);
            return data != null ? data : new GoalData(DEFAULT_GOAL, 0, "");
        } catch (IOException e) {
            return new GoalData(DEFAULT_GOAL, 0, "");
        }
    }

    private static void save(GoalData data) {
        try {
            Files.createDirectories(SAVE_FILE.getParent());
            Files.writeString(SAVE_FILE, GSON.toJson(data));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
