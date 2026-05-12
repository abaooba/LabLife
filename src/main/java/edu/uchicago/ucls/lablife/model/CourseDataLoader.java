package edu.uchicago.ucls.lablife.model;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Pattern;

public class CourseDataLoader {
    private static final Gson gson = new Gson();
    private static final String COURSES_JSON_PATH = "/edu/uchicago/ucls/lablife/data/university_high_school_courses.json";

    public static Map<String, Course> loadCourses() throws IOException {
        Map<String, Course> coursesByCode = new HashMap<>();
        List<JsonObject> courseObjects = new ArrayList<>();

        String jsonContent = readJsonFile();
        JsonObject root = gson.fromJson(jsonContent, JsonObject.class);
        JsonArray coursesArray = root.getAsJsonArray("courses");

        for (JsonElement element : coursesArray) {
            JsonObject courseObj = element.getAsJsonObject();
            courseObjects.add(courseObj);
        }

        for (JsonObject courseObj : courseObjects) {
            String code = courseObj.get("code").getAsString();
            String name = courseObj.get("name").getAsString();
            String dept = courseObj.get("dept").getAsString();
            double credits = courseObj.get("credits").getAsDouble();
            String prereqRaw = courseObj.has("prereq") ? courseObj.get("prereq").getAsString() : "None";
            String sem = courseObj.get("sem").getAsString();

            List<String> prerequisites = new ArrayList<>();
            List<String> offeringSemesters = List.of(sem);

            Course course = new Course(code, name, dept, credits, "", prerequisites, new ArrayList<>(),
                                       offeringSemesters, prereqRaw);
            coursesByCode.put(code, course);
        }

        Map<String, String> nameToCode = buildNameToCodeMapping(coursesByCode);
        resolvePrerequisites(coursesByCode, nameToCode);

        return coursesByCode;
    }

    private static String readJsonFile() throws IOException {
        String resourcePath = CourseDataLoader.class.getResource(COURSES_JSON_PATH).getPath();
        return new String(Files.readAllBytes(Paths.get(resourcePath)));
    }

    private static Map<String, String> buildNameToCodeMapping(Map<String, Course> courses) {
        Map<String, String> mapping = new HashMap<>();
        for (Course course : courses.values()) {
            mapping.put(course.name.toLowerCase(), course.code);
            if (course.name.contains(" ")) {
                String shortName = extractShortName(course.name);
                if (!shortName.isEmpty()) {
                    mapping.put(shortName.toLowerCase(), course.code);
                }
            }
        }
        return mapping;
    }

    private static String extractShortName(String fullName) {
        if (fullName.matches(".*\\d+.*")) {
            Pattern pattern = Pattern.compile("([A-Za-z]+\\s*\\d+)");
            var matcher = pattern.matcher(fullName);
            if (matcher.find()) {
                return matcher.group(1).trim();
            }
        }
        return "";
    }

    private static void resolvePrerequisites(Map<String, Course> courses, Map<String, String> nameToCode) {
        for (Course course : courses.values()) {
            List<String> resolved = resolvePrerequisitesForCourse(course.notes, nameToCode);
            ((java.util.AbstractList<String>) course.prerequisites).addAll(resolved);
        }
    }

    private static List<String> resolvePrerequisitesForCourse(String prereqStr, Map<String, String> nameToCode) {
        if (prereqStr == null || prereqStr.equals("None") || prereqStr.isEmpty()) {
            return new ArrayList<>();
        }

        Set<String> resolved = new HashSet<>();
        String cleaned = prereqStr.replaceAll("(?i)(with|or better|in|at)", "");
        String[] tokens = cleaned.split("[,;]|\\s+and\\s+|\\s+or\\s+");

        for (String token : tokens) {
            String courseCode = resolveTokenToCourseCode(token, nameToCode);
            if (courseCode != null) {
                resolved.add(courseCode);
            }
        }

        return new ArrayList<>(resolved);
    }

    private static String resolveTokenToCourseCode(String token, Map<String, String> nameToCode) {
        token = token.trim();
        if (token.isEmpty() || token.length() < 2) {
            return null;
        }

        String lower = token.toLowerCase();
        if (nameToCode.containsKey(lower)) {
            return nameToCode.get(lower);
        }

        for (Map.Entry<String, String> entry : nameToCode.entrySet()) {
            if (entry.getKey().contains(lower) || lower.contains(entry.getKey())) {
                return entry.getValue();
            }
        }

        return null;
    }
}
