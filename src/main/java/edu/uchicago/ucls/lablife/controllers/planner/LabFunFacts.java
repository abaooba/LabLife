package edu.uchicago.ucls.lablife.controllers.planner;

import java.time.LocalDate;
import java.util.List;

public final class LabFunFacts {

    // Daily commit: append one new fact to the end of this list.
    // The list rotates by date, so today's fact stays the same all day.
    public static final List<String> FACTS = List.of(
            "Lab was founded in 1896 by philosopher and education reformer John Dewey.",
            "The Laboratory Schools span Nursery through Grade 12 — one of the few N–12 schools in the country.",
            "Lab's campus sits in Hyde Park, right next to the University of Chicago's main quads.",
            "The Phoenix is Lab's symbol, shared with the University of Chicago.",
            "Maroon (#800000) has been Lab's school color for over a century.",
            "Blaine Hall, one of Lab's original buildings, opened in 1903 and is still in daily use.",
            "Lab pioneered progressive education in the U.S., emphasizing learning by doing."
    );

    private LabFunFacts() {}

    public static String factForDate(LocalDate date) {
        if (FACTS.isEmpty()) return "";
        int index = Math.floorMod(date.toEpochDay(), FACTS.size());
        return FACTS.get(index);
    }
}
