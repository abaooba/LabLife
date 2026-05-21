package edu.uchicago.ucls.lablife.model;

import java.util.*;

public class StudentPlan {
    public enum Grade { NINTH, TENTH, ELEVENTH, TWELFTH }
    public enum LanguageBackground { NONE, SPANISH, CHINESE, FRENCH, OTHER }

    private final Map<Grade, YearPlan> yearPlans;
    private final Map<String, Course> courseDatabase;
    private LanguageBackground middleSchoolLanguage = LanguageBackground.NONE;

    public StudentPlan(Map<String, Course> courseDatabase) {
        this.courseDatabase = courseDatabase;
        this.yearPlans = new HashMap<>();
        for (Grade grade : Grade.values()) {
            yearPlans.put(grade, new YearPlan(grade));
        }
    }

    public YearPlan getYearPlan(Grade grade) {
        return yearPlans.get(grade);
    }

    public boolean addCourseToGrade(Grade grade, String courseCode) {
        if (!courseDatabase.containsKey(courseCode)) {
            return false;
        }
        return yearPlans.get(grade).addCourse(courseCode);
    }

    public boolean removeCourseFromGrade(Grade grade, String courseCode) {
        return yearPlans.get(grade).removeCourse(courseCode);
    }

    public LanguageBackground getMiddleSchoolLanguage() {
        return middleSchoolLanguage;
    }

    public void setMiddleSchoolLanguage(LanguageBackground language) {
        this.middleSchoolLanguage = language;
    }

    public Set<String> getAllPlannedCourses() {
        Set<String> all = new HashSet<>();
        for (YearPlan plan : yearPlans.values()) {
            all.addAll(plan.getCourses());
        }
        return all;
    }

    public Set<String> getCompletedCourses(Grade upToGrade) {
        Set<String> completed = new HashSet<>();
        for (Grade grade : Grade.values()) {
            if (grade.ordinal() < upToGrade.ordinal()) {
                completed.addAll(yearPlans.get(grade).getCourses());
            }
        }
        return completed;
    }

    public PrerequisiteStatus checkPrerequisites(Grade grade, String courseCode) {
        Course course = courseDatabase.get(courseCode);
        if (course == null) {
            return PrerequisiteStatus.COURSE_NOT_FOUND;
        }

        if (course.prerequisites.isEmpty()) {
            return PrerequisiteStatus.NO_PREREQUISITES;
        }

        Set<String> completed = getCompletedCourses(grade);
        for (String prereqCode : course.prerequisites) {
            if (!completed.contains(prereqCode)) {
                return PrerequisiteStatus.MISSING_PREREQUISITE;
            }
        }

        return PrerequisiteStatus.SATISFIED;
    }

    public enum PrerequisiteStatus {
        SATISFIED, MISSING_PREREQUISITE, NO_PREREQUISITES, COURSE_NOT_FOUND
    }

    public static class YearPlan {
        private final Grade grade;
        private final Set<String> courses;

        public YearPlan(Grade grade) {
            this.grade = grade;
            this.courses = new HashSet<>();
        }

        public Grade getGrade() {
            return grade;
        }

        public boolean addCourse(String courseCode) {
            return courses.add(courseCode);
        }

        public boolean removeCourse(String courseCode) {
            return courses.remove(courseCode);
        }

        public Set<String> getCourses() {
            return new HashSet<>(courses);
        }

        public int getTotalCredits(Map<String, Course> courseDatabase) {
            int total = 0;
            for (String code : courses) {
                Course course = courseDatabase.get(code);
                if (course != null) {
                    total += course.credits;
                }
            }
            return total;
        }

        public void clear() {
            courses.clear();
        }
    }
}
