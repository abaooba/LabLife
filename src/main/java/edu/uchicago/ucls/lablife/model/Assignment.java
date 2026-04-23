package edu.uchicago.ucls.lablife.model;

import java.time.LocalDate;

public class Assignment {
    public final String    title;
    public final String    type;
    public final String    subject;
    public final LocalDate startDate;
    public final LocalDate dueDate;
    public final String    description;

    public Assignment(String title, String type, String subject,
                      LocalDate startDate, LocalDate dueDate, String description) {
        this.title       = title;
        this.type        = type;
        this.subject     = subject;
        this.startDate   = startDate;
        this.dueDate     = dueDate;
        this.description = description;
    }
}
