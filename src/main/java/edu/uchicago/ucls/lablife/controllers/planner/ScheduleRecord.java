package edu.uchicago.ucls.lablife.controllers.planner;

import java.util.List;

public class ScheduleRecord {
    public String       id;
    public String       period;     // "Period 1", "Advisory", etc.
    public String       subject;
    public String       teacher;
    public String       room;
    public List<String> days;       // ["MON","TUE","WED","THU","FRI"]
    public String       startTime;
    public String       endTime;
    public String       color;
}
