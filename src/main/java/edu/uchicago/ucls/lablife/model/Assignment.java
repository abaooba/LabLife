package edu.uchicago.ucls.lablife.model;

import java.time.LocalDate;

public class Assignment {
    public final String    id;
    public final String    title;
    public final String    type;
    public final String    subject;
    public final LocalDate startDate;
    public final LocalDate dueDate;
    public final String    description;
    public final String    color;

    public Assignment(String id, String title, String type, String subject,
                      LocalDate startDate, LocalDate dueDate, String description, String color) {
        this.id          = id;
        this.title       = title;
        this.type        = type;
        this.subject     = subject;
        this.startDate   = startDate;
        this.dueDate     = dueDate;
        this.description = description;
        this.color       = color;
    }
}
