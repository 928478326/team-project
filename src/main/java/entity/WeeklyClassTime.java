package entity;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.zone.ZoneOffsetTransition;

/** A user-confirmed weekly lecture, tutorial or practical, within an explicit date range. */
public final class WeeklyClassTime {
    private final String label;
    private final DayOfWeek day;
    private final LocalTime start;
    private final LocalTime end;
    private final LocalDate firstDate;
    private final LocalDate lastDate;

    /**
     * Creates a recurring class with an inclusive effective date range.
     * @param label course and section label
     * @param day weekday of the class
     * @param start local start time
     * @param end local end time
     * @param firstDate first possible occurrence date
     * @param lastDate last possible occurrence date
     * @throws IllegalArgumentException if the time or date interval is invalid
     */
    public WeeklyClassTime(String label, DayOfWeek day, LocalTime start, LocalTime end,
            LocalDate firstDate, LocalDate lastDate) {
        if (!end.isAfter(start) || lastDate.isBefore(firstDate)) {
            throw new IllegalArgumentException("Class end must follow start; last date must not precede first date.");
        }
        this.label = label;
        this.day = day;
        this.start = start;
        this.end = end;
        this.firstDate = firstDate;
        this.lastDate = lastDate;
    }

    /**
     * Tests known event times against actual occurrences, in the campus time zone.
     * @param event event interval or start-only time
     * @param zone campus time zone
     * @return true if a class occurrence intersects the known event times
     */
    public boolean overlaps(TimeWindow event, ZoneId zone) {
        LocalDate date = event.getStart().atZone(zone).toLocalDate();
        LocalDate through = date;
        if (event.getEnd() != null) {
            through = event.getEnd().atZone(zone).toLocalDate();
        }
        if (date.isBefore(firstDate)) {
            date = firstDate;
        }
        if (through.isAfter(lastDate)) {
            through = lastDate;
        }
        boolean collision = false;
        while (!date.isAfter(through) && !collision) {
            if (date.getDayOfWeek() == day) {
                collision = overlapsOccurrence(event, date, zone);
            }
            date = date.plusDays(1);
        }
        return collision;
    }

    private boolean overlapsOccurrence(TimeWindow event, LocalDate date, ZoneId zone) {
        final Instant occurrenceStart = resolve(date.atTime(start), zone);
        final Instant occurrenceEnd = resolve(date.atTime(end), zone);
        return occurrenceEnd.isAfter(occurrenceStart)
                && event.overlaps(new TimeWindow(occurrenceStart, occurrenceEnd));
    }

    // Clip endpoints in a spring-forward gap to the transition instant instead of shifting them forward.
    // A class entirely inside the skipped hour has no real occurrence on that date.
    private static Instant resolve(LocalDateTime localTime, ZoneId zone) {
        final ZoneOffsetTransition transition = zone.getRules().getTransition(localTime);
        final Instant instant;
        if (transition != null && transition.isGap()) {
            instant = transition.getInstant();
        }
        else {
            instant = localTime.atZone(zone).toInstant();
        }
        return instant;
    }

    /**
     * Describes the confirmed recurring class.
     * @return readable class conflict information
     */
    public String describe() {
        return label + " (" + day + " " + start + " - " + end + ")";
    }
}
