package edu.uchicago.ucls.lablife.schoology;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Persisted Schoology credentials and sync preferences. */
public class SchoologyConfig {

    public static final Path FILE = Paths.get(System.getProperty("user.home"), ".lablife", "schoology-config.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public String  consumerKey;
    public String  consumerSecret;
    public String  userId;
    public boolean autoStudyPlanForTests;
    public String  lastSyncedAt;          // ISO-8601 timestamp, null if never

    public static SchoologyConfig load() {
        if (!Files.exists(FILE)) return new SchoologyConfig();
        try {
            SchoologyConfig cfg = GSON.fromJson(Files.readString(FILE), SchoologyConfig.class);
            return cfg != null ? cfg : new SchoologyConfig();
        } catch (IOException e) {
            return new SchoologyConfig();
        }
    }

    public void save() throws IOException {
        Files.createDirectories(FILE.getParent());
        Files.writeString(FILE, GSON.toJson(this));
    }

    public boolean isSignedIn() {
        return consumerKey    != null && !consumerKey.isBlank()
            && consumerSecret != null && !consumerSecret.isBlank()
            && userId         != null && !userId.isBlank();
    }
}
