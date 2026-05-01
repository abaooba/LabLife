package edu.uchicago.ucls.lablife.schoology.dto;

import com.google.gson.annotations.SerializedName;

public class SchoologyAssignment {
    public String id;
    public String title;
    public String description;

    /** "YYYY-MM-DD HH:MM:SS" or null */
    public String due;

    /** "assignment" | "test/quiz" | "discussion" | "media-album" */
    public String type;

    @SerializedName("max_points")
    public double maxPoints;
}
