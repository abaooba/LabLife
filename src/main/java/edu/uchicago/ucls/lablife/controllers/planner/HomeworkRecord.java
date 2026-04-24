package edu.uchicago.ucls.lablife.controllers.planner;

public class HomeworkRecord {
    public boolean done;
    public String  subject;
    public String  task;
    public String  dueDate;        // ISO-8601 "2026-04-23", null if not set
    public String  dueDateDisplay; // "Apr 23, 2026", "—" if not set
}
