package edu.uchicago.ucls.lablife.schoology.dto;

import com.google.gson.annotations.SerializedName;

public class SchoologyCourse {
    public String id;

    @SerializedName("course_title")
    public String courseTitle;

    @SerializedName("section_title")
    public String sectionTitle;

    public String displayTitle() {
        if (sectionTitle != null && !sectionTitle.isBlank()) {
            return courseTitle + " – " + sectionTitle;
        }
        return courseTitle != null ? courseTitle : id;
    }
}
