package edu.uchicago.ucls.lablife.controllers.planner;

public class HomeworkRecord {
    public String  id;             // stable UUID for edit/delete
    public boolean done;
    public String  subject;
    public String  task;
    public String  dueDate;        // ISO-8601 "2026-04-23", null if not set
    public String  dueDateDisplay; // "Apr 23, 2026", "—" if not set
    public String  color;          // hex color e.g. "#800000"
    public String  type;           // Homework, Test, Quiz, Project, Other
    public String  description;    // optional notes
    public Double  gradeScore;     // 0–100 numeric, null = ungraded
    public String  gradeLetter;    // e.g. "A-", null = ungraded
}
