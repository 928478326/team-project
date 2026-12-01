package entity;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

/** Validates weekly time ranges written in Toronto local time. */
public final class WeeklyTimes {
    private static final int MAX_TEXT = 2000;
    private static final int START_INDEX = 4;
    private static final int DASH_INDEX = 9;
    private static final int END_INDEX = 10;
    private static final int DAY_LENGTH = 3;
    private static final Pattern SLOT = Pattern.compile("(MON|TUE|WED|THU|FRI|SAT|SUN) "
            + "([01][0-9]|2[0-3]):[0-5][0-9]-([01][0-9]|2[0-3]):[0-5][0-9]");

    private static final int AVAILABILITY_BONUS = 3 * DiscoveryPreferences.SCALE;

    private WeeklyTimes() {
    }

    /**
     * Checks the input against the permitted format and length.
     * @param times weekly free intervals
     * @throws IllegalArgumentException if a submitted value fails validation
     */
    public static void validate(String times) {
        if (times.length() > MAX_TEXT) {
            throw new IllegalArgumentException("Shorten the weekly schedule.");
        }
        for (String line : times.lines().toArray(String[]::new)) {
            if (!SLOT.matcher(line).matches()
                    || line.substring(START_INDEX, DASH_INDEX).compareTo(line.substring(END_INDEX)) >= 0) {
                throw new IllegalArgumentException("Enter each time as MON 09:00-12:00, with the end after the start.");
            }
        }
    }

    /**
     * Scores events starting inside a stated weekly free block.
     * @param times weekly free intervals
     * @param starts event start instant
     * @return availability bonus for the event
     */
    public static int bonus(String times, Instant starts) {
        final var local = starts.atZone(ZoneId.of("America/Toronto"));
        final String day = local.getDayOfWeek().name().substring(0, DAY_LENGTH);
        final String time = local.format(DateTimeFormatter.ofPattern("HH:mm"));
        int score = 0;
        if (times.lines().anyMatch(line -> {
            return line.startsWith(day) && line.substring(START_INDEX, DASH_INDEX).compareTo(time) <= 0
                    && line.substring(END_INDEX).compareTo(time) > 0;
        })) {
            score = AVAILABILITY_BONUS;
        }
        return score;
    }

    /**
     * Determines whether two weekly schedules share a free interval.
     * @param first first weekly schedule
     * @param second second weekly schedule
     * @return whether an interval overlaps
     */
    public static boolean overlap(String first, String second) {
        return first.lines().anyMatch(left -> second.lines().anyMatch(right -> intersects(left, right)));
    }

    private static boolean intersects(String left, String right) {
        return left.regionMatches(0, right, 0, DAY_LENGTH)
                && left.substring(START_INDEX, DASH_INDEX).compareTo(right.substring(END_INDEX)) < 0
                && right.substring(START_INDEX, DASH_INDEX).compareTo(left.substring(END_INDEX)) < 0;
    }
}
