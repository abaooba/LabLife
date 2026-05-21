package edu.uchicago.ucls.lablife.model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

public class PlanPersistence {
    private static final String PLANS_DIR = System.getProperty("user.home") + "/.lablife/plans";
    private static final String PLAN_FILE = "student_plan.json";
    private static final String LANGUAGE_FIELD = "middleSchoolLanguage";
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    private PlanPersistence() {
    }

    static {
        try {
            Files.createDirectories(Paths.get(PLANS_DIR));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void savePlan(StudentPlan plan) throws IOException {
        Path planPath = Paths.get(PLANS_DIR, PLAN_FILE);

        JsonObject root = new JsonObject();
        JsonObject grades = new JsonObject();

        for (StudentPlan.Grade grade : StudentPlan.Grade.values()) {
            Set<String> courses = plan.getYearPlan(grade).getCourses();
            grades.add(grade.name(), gson.toJsonTree(courses));
        }

        root.add("grades", grades);
        root.addProperty(LANGUAGE_FIELD, plan.getMiddleSchoolLanguage().name());
        root.addProperty("savedAt", System.currentTimeMillis());

        Files.writeString(planPath, gson.toJson(root));
    }

    public static StudentPlan loadPlan(Map<String, Course> courseDatabase) throws IOException {
        Path planPath = Paths.get(PLANS_DIR, PLAN_FILE);

        if (!Files.exists(planPath)) {
            return new StudentPlan(courseDatabase);
        }

        String content = Files.readString(planPath);
        JsonObject root = gson.fromJson(content, JsonObject.class);

        StudentPlan plan = new StudentPlan(courseDatabase);
        JsonObject grades = root.getAsJsonObject("grades");

        for (StudentPlan.Grade grade : StudentPlan.Grade.values()) {
            if (grades.has(grade.name())) {
                Set<String> courseCodes = gson.fromJson(
                    grades.get(grade.name()),
                    new com.google.gson.reflect.TypeToken<Set<String>>(){}.getType()
                );
                for (String courseCode : courseCodes) {
                    plan.addCourseToGrade(grade, courseCode);
                }
            }
        }

        if (root.has(LANGUAGE_FIELD)) {
            String languageName = root.get(LANGUAGE_FIELD).getAsString();
            try {
                plan.setMiddleSchoolLanguage(StudentPlan.LanguageBackground.valueOf(languageName));
            } catch (IllegalArgumentException e) {
                plan.setMiddleSchoolLanguage(StudentPlan.LanguageBackground.NONE);
            }
        }

        return plan;
    }

    public static String exportPlanAsText(StudentPlan plan, Map<String, Course> courseDatabase) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== FOUR YEAR COURSE PLAN ===%n");
        sb.append("Generated: ").append(LocalDate.now()).append("%n%n");

        for (StudentPlan.Grade grade : StudentPlan.Grade.values()) {
            StudentPlan.YearPlan yearPlan = plan.getYearPlan(grade);
            Set<String> courses = yearPlan.getCourses();
            int credits = yearPlan.getTotalCredits(courseDatabase);

            sb.append(String.format("%s Grade (%d credits)%n", gradeToString(grade), credits));
            sb.append("---%n");

            if (courses.isEmpty()) {
                sb.append("  (No courses selected)%n");
            } else {
                courses.stream()
                    .map(courseDatabase::get)
                    .sorted((a, b) -> a.code.compareTo(b.code))
                    .forEach(course ->
                        sb.append(String.format("  • %s - %s (%.1f cr)%n",
                            course.code, course.name, course.credits))
                    );
            }
            sb.append("%n");
        }

        double totalCredits = 0;
        for (StudentPlan.Grade grade : StudentPlan.Grade.values()) {
            totalCredits += plan.getYearPlan(grade).getTotalCredits(courseDatabase);
        }
        sb.append(String.format("TOTAL CREDITS: %.1f%n", totalCredits));

        return sb.toString();
    }

    private static String gradeToString(StudentPlan.Grade grade) {
        return switch(grade) {
            case NINTH -> "9th";
            case TENTH -> "10th";
            case ELEVENTH -> "11th";
            case TWELFTH -> "12th";
        };
    }
}
