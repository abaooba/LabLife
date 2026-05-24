package edu.uchicago.ucls.lablife.model;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

public class CourseDataLoader {
    private static final Gson gson = new Gson();
    private static final String COURSES_JSON_PATH = "/edu/uchicago/ucls/lablife/data/university_high_school_courses.json";

    public static Map<String, Course> loadCourses() throws IOException {
        Map<String, Course> courses = new HashMap<>();

        String jsonContent = readJsonFile();
        JsonObject root = gson.fromJson(jsonContent, JsonObject.class);
        JsonArray coursesArray = root.getAsJsonArray("courses");

        for (JsonElement element : coursesArray) {
            JsonObject courseObj = element.getAsJsonObject();
            Course course = parseCourse(courseObj);
            courses.put(course.code, course);
        }

        return courses;
    }

    private static String readJsonFile() throws IOException {
        String resourcePath = CourseDataLoader.class.getResource(COURSES_JSON_PATH).getPath();
        return new String(Files.readAllBytes(Paths.get(resourcePath)));
    }

    private static Course parseCourse(JsonObject obj) {
        String code = obj.get("code").getAsString();
        String name = obj.get("name").getAsString();
        String dept = obj.get("dept").getAsString();
        double credits = obj.get("credits").getAsDouble();
        String prereqRaw = obj.has("prereq") ? obj.get("prereq").getAsString() : "None";
        String sem = obj.get("sem").getAsString();

        List<String> prerequisites = parsePrerequisites(prereqRaw);
        List<String> offeringSemesters = List.of(sem);

        return new Course(code, name, dept, credits, "", prerequisites, new ArrayList<>(),
                         offeringSemesters, "", prereqRaw);
    }

    private static List<String> parsePrerequisites(String prereqStr) {
        if (prereqStr == null || prereqStr.equals("None") || prereqStr.isEmpty()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(prereqStr.split("\\s+and\\s+|\\s+or\\s+")));
    }
}
