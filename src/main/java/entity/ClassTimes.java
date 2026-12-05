package entity;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Parses user-confirmed class times; section numbers alone never imply a meeting time. */
public final class ClassTimes {
    private static final int COLUMN_COUNT = 6;
    private static final int DAY_COLUMN = 1;
    private static final int START_COLUMN = 2;
    private static final int END_COLUMN = 3;
    private static final int FIRST_COLUMN = 4;
    private static final int LAST_COLUMN = 5;

    private ClassTimes() {
    }

    /**
     * Reads one weekly class per line in the documented format.
     * @param text schedule text entered by the account owner
     * @return immutable list of validated class times
     * @throws IllegalArgumentException if a row is invalid
     */
    public static List<WeeklyClassTime> parse(String text) {
        final List<WeeklyClassTime> classes = new ArrayList<>();
        final String[] lines = text.split("\\R");
        for (int index = 0; index < lines.length; index++) {
            if (!lines[index].isBlank()) {
                classes.add(parseLine(lines[index], index + 1));
            }
        }
        return List.copyOf(classes);
    }

    private static WeeklyClassTime parseLine(String line, int lineNumber) {
        final String[] fields = line.strip().split("\\s*\\|\\s*", -1);
        if (fields.length != COLUMN_COUNT) {
            throw new IllegalArgumentException("Line " + lineNumber + ": expected six fields separated by |.");
        }
        try {
            return new WeeklyClassTime(normalizeLabel(fields[0]),
                    DayOfWeek.valueOf(fields[DAY_COLUMN].strip().toUpperCase(Locale.ROOT)),
                    LocalTime.parse(fields[START_COLUMN].strip()), LocalTime.parse(fields[END_COLUMN].strip()),
                    LocalDate.parse(fields[FIRST_COLUMN].strip()), LocalDate.parse(fields[LAST_COLUMN].strip()));
        }
        catch (IllegalArgumentException | DateTimeException exception) {
            throw new IllegalArgumentException("Invalid course, section, day, time or dates on line " + lineNumber,
                    exception);
        }
    }

    private static String normalizeLabel(String text) {
        final String[] parts = text.strip().toUpperCase(Locale.ROOT).split("\\s+");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Expected course code and section.");
        }
        final String code = CourseEnrollment.normalizeCourseCode(parts[0]);
        final String section = parts[1];
        if (!CourseEnrollment.LEC_SECTION_PATTERN.matcher(section).matches()
                && !CourseEnrollment.TUT_SECTION_PATTERN.matcher(section).matches()) {
            throw new IllegalArgumentException("Invalid section.");
        }
        return code + " " + section;
    }
}
