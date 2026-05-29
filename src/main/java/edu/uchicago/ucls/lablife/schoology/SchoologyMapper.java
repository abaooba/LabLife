package edu.uchicago.ucls.lablife.schoology;

import edu.uchicago.ucls.lablife.controllers.planner.HomeworkRecord;
import edu.uchicago.ucls.lablife.schoology.dto.SchoologyAssignment;
import edu.uchicago.ucls.lablife.schoology.dto.SchoologyCourse;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class SchoologyMapper {

    private SchoologyMapper() {}

    private static final DateTimeFormatter SCHOOGY_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DISPLAY_FMT   = DateTimeFormatter.ofPattern("MMM d, yyyy");

    /** Deterministic colors so re-sync doesn't scramble color-coded view. */
    private static final String[] PALETTE = {
        "#800000", "#1565C0", "#2E7D32", "#6A1B9A",
        "#E65100", "#00695C", "#AD1457", "#4527A0"
    };

    public static HomeworkRecord toHomeworkRecord(SchoologyAssignment a, SchoologyCourse course, int courseIndex) {
        HomeworkRecord r = new HomeworkRecord();
        r.id             = "schoology-" + a.id;
        r.done           = false;
        r.subject        = course.displayTitle();
        r.task           = a.title;
        r.description    = stripHtml(a.description);
        r.type           = mapType(a.type, a.title);
        r.color          = PALETTE[courseIndex % PALETTE.length];

        if (a.due != null && !a.due.isBlank()) {
            try {
                LocalDate date = LocalDate.parse(a.due, SCHOOGY_DATE);
                r.dueDate        = date.toString();
                r.dueDateDisplay = date.format(DISPLAY_FMT);
            } catch (DateTimeParseException e) {
                r.dueDate        = null;
                r.dueDateDisplay = "—";
            }
        } else {
            r.dueDate        = null;
            r.dueDateDisplay = "—";
        }

        return r;
    }

    /** Schoology only emits "assignment" / "test/quiz" / "discussion", so projects are inferred from the title. */
    static String mapType(String schoologyType, String title) {
        if (schoologyType != null && schoologyType.equalsIgnoreCase("test/quiz")) return "Test";

        String t = title == null ? "" : title.toLowerCase();
        if (t.contains("project") || t.contains("capstone") || t.contains("final paper")
                || t.contains("research paper") || t.contains("portfolio")) {
            return "Project";
        }
        if (t.contains("test") || t.contains("exam") || t.contains("midterm") || t.contains("final exam")) {
            return "Test";
        }
        if (t.contains("quiz")) return "Test";

        if (schoologyType != null && schoologyType.equalsIgnoreCase("discussion")) return "Other";
        return "Homework";
    }

    /**
     * Converts a 0–100 Schoology percent into the letter grades the GPA
     * calculator understands (A, A-, B+, B, B-, C+, C, D, F).
     */
    public static String percentToLetter(double pct) {
        if (pct >= 93) return "A";
        if (pct >= 90) return "A-";
        if (pct >= 87) return "B+";
        if (pct >= 83) return "B";
        if (pct >= 80) return "B-";
        if (pct >= 77) return "C+";
        if (pct >= 70) return "C";
        if (pct >= 60) return "D";
        return "F";
    }

    private static String stripHtml(String html) {
        if (html == null) return null;
        return html.replaceAll("<[^>]+>", "").trim();
    }
}
