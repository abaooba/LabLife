package edu.uchicago.ucls.lablife.controllers.planner;

import java.util.List;

public class RecurringScheduleBlock {
    public String id;
    public String title;
    public String subject;
    public List<String> days;    // DayOfWeek.name() e.g. ["MONDAY","WEDNESDAY","FRIDAY"]
    public String startTime;     // "09:30"
    public String endTime;       // "10:50"
    public String color;         // "#800000"
    public String notes;
    public String room;           // e.g. "C309"
}
