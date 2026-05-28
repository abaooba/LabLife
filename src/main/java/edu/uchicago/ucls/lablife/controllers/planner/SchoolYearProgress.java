package edu.uchicago.ucls.lablife.controllers.planner;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class SchoolYearProgress {

    // Approximate Lab Schools 2025-2026 calendar dates
    private static final LocalDate YEAR_START   = LocalDate.of(2025,  9,  2);
    private static final LocalDate WINTER_START = LocalDate.of(2025, 12, 22);
    private static final LocalDate WINTER_END   = LocalDate.of(2026,  1,  5);
    private static final LocalDate SPRING_START = LocalDate.of(2026,  3, 30);
    private static final LocalDate SPRING_END   = LocalDate.of(2026,  4,  6);
    private static final LocalDate YEAR_END     = LocalDate.of(2026,  6,  5);

    private static final long BREAK_DAYS =
            ChronoUnit.DAYS.between(WINTER_START, WINTER_END)
            + ChronoUnit.DAYS.between(SPRING_START, SPRING_END);

    private static final long TOTAL_DAYS =
            ChronoUnit.DAYS.between(YEAR_START, YEAR_END) - BREAK_DAYS;

    public static final class Progress {
        public final double percent;
        public final long   daysLeft;
        public final String nextMilestone;
        public final long   daysToMilestone;

        Progress(double percent, long daysLeft, String nextMilestone, long daysToMilestone) {
            this.percent         = percent;
            this.daysLeft        = daysLeft;
            this.nextMilestone   = nextMilestone;
            this.daysToMilestone = daysToMilestone;
        }
    }

    private SchoolYearProgress() {}

    public static Progress compute() {
        LocalDate today = LocalDate.now();

        long elapsed;
        if (today.isBefore(YEAR_START)) {
            elapsed = 0;
        } else if (!today.isBefore(YEAR_END)) {
            elapsed = TOTAL_DAYS;
        } else {
            elapsed = ChronoUnit.DAYS.between(YEAR_START, today);
            if (!today.isBefore(WINTER_END)) elapsed -= ChronoUnit.DAYS.between(WINTER_START, WINTER_END);
            if (!today.isBefore(SPRING_END))  elapsed -= ChronoUnit.DAYS.between(SPRING_START, SPRING_END);
        }

        double percent = TOTAL_DAYS > 0 ? Math.min(100.0, elapsed * 100.0 / TOTAL_DAYS) : 0;
        long daysLeft  = Math.max(0, ChronoUnit.DAYS.between(today, YEAR_END));

        String nextMilestone;
        long daysToMilestone;
        if (today.isBefore(WINTER_START)) {
            nextMilestone   = "Winter Break";
            daysToMilestone = ChronoUnit.DAYS.between(today, WINTER_START);
        } else if (today.isBefore(SPRING_START)) {
            nextMilestone   = "Spring Break";
            daysToMilestone = ChronoUnit.DAYS.between(today, SPRING_START);
        } else {
            nextMilestone   = "Summer";
            daysToMilestone = daysLeft;
        }

        return new Progress(percent, daysLeft, nextMilestone, daysToMilestone);
    }

    /** One-line summary suitable for a dashboard label. */
    public static String summary() {
        Progress p = compute();
        if (p.daysToMilestone == 0) return "School year complete — enjoy summer!";
        String pct = String.format("%.0f", p.percent);
        return pct + "% through the year · " + p.daysToMilestone + " days until " + p.nextMilestone;
    }
}
