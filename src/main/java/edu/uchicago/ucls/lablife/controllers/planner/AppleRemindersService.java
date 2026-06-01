package edu.uchicago.ucls.lablife.controllers.planner;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Bridges LabLife reminders to the macOS Reminders app via AppleScript (osascript).
 *
 * <p>This is macOS-only: AppleScript is the only public way to script the Reminders
 * app, and there is no equivalent on Windows/Linux, so callers should gate any UI on
 * {@link #isAvailable()}. The first time it runs, macOS shows a one-time permission
 * dialog asking the user to let LabLife (or the JVM/terminal running it) control
 * Reminders; if the user declines, {@link #addReminder} fails with a message.
 *
 * <p>Note this is fire-and-forget: it creates the reminder once and does not keep the
 * two apps in sync afterwards.
 */
public final class AppleRemindersService {

    private static final LocalTime DEFAULT_TIME = LocalTime.of(9, 0);

    private AppleRemindersService() {
    }

    /** True only on macOS, where the Reminders app and osascript exist. */
    public static boolean isAvailable() {
        String os = System.getProperty("os.name", "").toLowerCase();
        return os.contains("mac");
    }

    /**
     * Creates a reminder in the macOS Reminders app from a LabLife reminder.
     *
     * <p>If the reminder has a date, a due date is set (using its time, or 9:00 AM
     * when no time was given). With no date, a reminder with no due date is created.
     *
     * @throws IllegalStateException if called on a non-macOS platform
     * @throws IOException if osascript cannot be launched, times out, or returns an error
     */
    public static void addReminder(ReminderRecord reminder) throws IOException {
        if (!isAvailable()) {
            throw new IllegalStateException("Apple Reminders is only available on macOS.");
        }
        if (reminder == null || reminder.title == null || reminder.title.isBlank()) {
            throw new IOException("Reminder needs a title.");
        }

        String script = buildScript(reminder);

        List<String> command = new ArrayList<>();
        command.add("osascript");
        command.add("-e");
        command.add(script);

        try {
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .start();
            // The first run can block on the system permission dialog, so allow plenty of time.
            if (!process.waitFor(60, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IOException("Adding to Apple Reminders timed out.");
            }
            if (process.exitValue() != 0) {
                String output = new String(process.getInputStream().readAllBytes()).trim();
                throw new IOException(output.isBlank()
                        ? "Apple Reminders rejected the request (permission may be denied)."
                        : output);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while adding to Apple Reminders.", ex);
        }
    }

    private static String buildScript(ReminderRecord reminder) {
        StringBuilder properties = new StringBuilder();
        properties.append("name:\"").append(escape(reminder.title)).append("\"");
        if (reminder.notes != null && !reminder.notes.isBlank()) {
            properties.append(", body:\"").append(escape(reminder.notes)).append("\"");
        }

        LocalDateTime due = parseDue(reminder);
        StringBuilder script = new StringBuilder();
        if (due != null) {
            // Build the date by setting fields rather than parsing a locale-dependent
            // date string. Set day to 1 first so changing month/year can't overflow.
            script.append("set theDate to current date\n");
            script.append("set day of theDate to 1\n");
            script.append("set year of theDate to ").append(due.getYear()).append("\n");
            script.append("set month of theDate to ").append(due.getMonthValue()).append("\n");
            script.append("set day of theDate to ").append(due.getDayOfMonth()).append("\n");
            script.append("set hours of theDate to ").append(due.getHour()).append("\n");
            script.append("set minutes of theDate to ").append(due.getMinute()).append("\n");
            script.append("set seconds of theDate to 0\n");
            properties.append(", due date:theDate");
        }

        script.append("tell application \"Reminders\" to make new reminder with properties {")
                .append(properties)
                .append("}");
        return script.toString();
    }

    private static LocalDateTime parseDue(ReminderRecord reminder) {
        if (reminder.date == null || reminder.date.isBlank()) {
            return null;
        }
        LocalDate date;
        try {
            date = LocalDate.parse(reminder.date);
        } catch (Exception ex) {
            return null;
        }
        LocalTime time = DEFAULT_TIME;
        if (reminder.time != null && !reminder.time.isBlank()) {
            try {
                time = LocalTime.parse(reminder.time);
            } catch (Exception ignored) {
                // Fall back to the default time on an unparseable value.
            }
        }
        return LocalDateTime.of(date, time);
    }

    /** Escapes a value for use inside an AppleScript double-quoted string. */
    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
