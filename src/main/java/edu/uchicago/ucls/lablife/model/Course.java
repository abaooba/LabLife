package edu.uchicago.ucls.lablife.model;

import java.util.List;

public class Course {
    public final String code;
    public final String name;
    public final String department;
    public final double credits;
    public final String description;
    public final List<String> prerequisites;
    public final List<String> corequisites;
    public final List<String> offeringSemesters;
    public final String notes;
    public final String rawPrereq;

    public Course(String code, String name, String department, double credits, String description,
                  List<String> prerequisites, List<String> corequisites, List<String> offeringSemesters,
                  String notes, String rawPrereq) {
        this.code = code;
        this.name = name;
        this.department = department;
        this.credits = credits;
        this.description = description;
        this.prerequisites = prerequisites;
        this.corequisites = corequisites;
        this.offeringSemesters = offeringSemesters;
        this.notes = notes;
        this.rawPrereq = rawPrereq;
    }

    @Override
    public String toString() {
        return code + " - " + name;
    }
}
