package data_access.demo;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

import entity.Community;
import entity.Event;

/** Shared campus activity fixtures, scheduled in Toronto local time. */
public final class DemoActivities {
    public static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final int AFTERNOON = 14;
    private static final int DINNER = 16;
    private static final int EVENING = 18;

    private static final int REVIEW_CAPACITY = 4;
    private static final int GAMES_CAPACITY = 3;
    private static final int HOTPOT_CAPACITY = 5;
    private static final int TABLE_CAPACITY = 6;

    private DemoActivities() {
    }

    /**
     * Schedules a sample meetup relative to the campus date.
     * @param today campus date
     * @return tomorrow's course review
     */
    public static Event review(LocalDate today) {
        return new Event("e-csc207-review", Community.STUDY_ID, DemoStudent.JAMES.id(),
                "CSC207 Final Review @ Bahen", "Reviewing Clean Architecture, SOLID, and Design Patterns.",
                REVIEW_CAPACITY,
                today.plusDays(1).atTime(AFTERNOON, 0).atZone(TORONTO).toInstant());
    }

    /**
     * Schedules a sample meetup relative to the campus date.
     * @param today campus date
     * @return next Saturday's board games
     */
    public static Event games(LocalDate today) {
        return new Event("e-boardgame-night", Community.GAMING_ID, DemoStudent.GRACIE.id(),
                "Weekend Boardgame Night", "Catan & Codenames near St. George campus.", GAMES_CAPACITY,
                today.with(TemporalAdjusters.next(DayOfWeek.SATURDAY)).atTime(EVENING, 0).atZone(TORONTO).toInstant());
    }

    /**
     * Schedules a sample meetup relative to the campus date.
     * @param today campus date
     * @return the completed meetup used for feedback
     */
    public static Event hotpot(LocalDate today) {
        return new Event("e-midterm-hotpot", Community.FOOD_ID, DemoStudent.JAMES.id(),
                "Post-Midterm Hotpot Hangout", "Celebrating finishing CSC207 Midterm 2!", HOTPOT_CAPACITY,
                today.minusDays(1).atTime(DINNER, 0).atZone(TORONTO).toInstant());
    }

    /**
     * Creates the daily booked study session.
     * @param day occurrence date
     * @return the study table that Henry attends
     */
    public static Event studyTable(LocalDate day) {
        return new Event("e-robarts-table-" + day, Community.STUDY_ID, DemoStudent.HERRY.id(),
                "Robarts study table", "Meet Herry on the second floor of Robarts for a quiet study session.",
                TABLE_CAPACITY,
                day.atTime(EVENING, 0).atZone(TORONTO).toInstant());
    }
}
