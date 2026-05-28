package edu.uchicago.ucls.lablife.controllers.planner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;

public final class StudyStreakTracker {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path SAVE_FILE =
            Paths.get(System.getProperty("user.home"), ".lablife", "study-streak.json");

    private record StreakData(String lastDate, int streak) {}

    private StudyStreakTracker() {}

    /** Records today as a study day and returns the updated streak count. */
    public static int checkIn() {
        StreakData data = load();
        LocalDate today = LocalDate.now();
        LocalDate last  = data.lastDate() != null ? LocalDate.parse(data.lastDate()) : null;

        int newStreak;
        if (last == null) {
            newStreak = 1;
        } else if (last.equals(today)) {
            return data.streak();                // already checked in today
        } else if (last.equals(today.minusDays(1))) {
            newStreak = data.streak() + 1;       // consecutive day
        } else {
            newStreak = 1;                       // streak broken
        }

        save(new StreakData(today.toString(), newStreak));
        return newStreak;
    }

    /** Returns the current streak without modifying it. */
    public static int getStreak() {
        return load().streak();
    }

    /** Returns the date of the last check-in, or null if never checked in. */
    public static LocalDate getLastDate() {
        String raw = load().lastDate();
        return raw != null ? LocalDate.parse(raw) : null;
    }

    private static StreakData load() {
        if (!Files.exists(SAVE_FILE)) return new StreakData(null, 0);
        try {
            StreakData data = GSON.fromJson(Files.readString(SAVE_FILE), StreakData.class);
            return data != null ? data : new StreakData(null, 0);
        } catch (IOException e) {
            return new StreakData(null, 0);
        }
    }

    private static void save(StreakData data) {
        try {
            Files.createDirectories(SAVE_FILE.getParent());
            Files.writeString(SAVE_FILE, GSON.toJson(data));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
