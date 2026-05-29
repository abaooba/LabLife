package edu.uchicago.ucls.lablife.schoology.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * One section's grades, as returned by Schoology's {@code /users/{id}/grades}
 * endpoint. We only need the section's final (overall) grade to drive the GPA
 * and What-If calculators, so the per-assignment detail is ignored.
 */
public class SchoologyGrade {

    @SerializedName("section_id")
    public String sectionId;

    @SerializedName("final_grade")
    public List<FinalGrade> finalGrade;

    public static class FinalGrade {
        @SerializedName("period_id")
        public String periodId;

        /** Numeric final grade as a percent (0–100). */
        public double grade;
    }

    /**
     * The section's overall final grade percent, or {@code -1} if none is
     * posted yet. Schoology lists grading periods first and the course-wide
     * total last, so we take the last entry.
     */
    public double overallPercent() {
        if (finalGrade == null || finalGrade.isEmpty()) return -1;
        return finalGrade.get(finalGrade.size() - 1).grade;
    }
}
