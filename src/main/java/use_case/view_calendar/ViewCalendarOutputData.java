package use_case.view_calendar;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable output data for a student's monthly calendar view.
 */
public final class ViewCalendarOutputData {

    private final String userId;
    private final int year;
    private final int month;
    private final String zoneId;
    private final List<CalendarEventItem> events;
    private final List<HolidayItem> holidays;
    private final String statusMessage;

    /**
     * Creates the output for one student's month.
     *
     * @param userId the student this calendar belongs to
     * @param year calendar year
     * @param month calendar month (1-12)
     * @param zoneId zone the times are shown in
     * @param events joined events in that month
     * @param holidays public holidays in that month
     * @param statusMessage optional confirmation, such as a finished export
     */
    public ViewCalendarOutputData(
            String userId,
            int year,
            int month,
            String zoneId,
            List<CalendarEventItem> events,
            List<HolidayItem> holidays,
            String statusMessage) {
        this.userId = Objects.requireNonNullElse(userId, "");
        this.year = year;
        this.month = month;
        this.zoneId = zoneId;
        this.events = Collections.unmodifiableList(
                new ArrayList<>(Objects.requireNonNullElse(events, Collections.emptyList())));
        this.holidays = Collections.unmodifiableList(
                new ArrayList<>(Objects.requireNonNullElse(holidays, Collections.emptyList())));
        this.statusMessage = Objects.requireNonNullElse(statusMessage, "");
    }

    public String getUserId() {
        return userId;
    }

    public int getYear() {
        return year;
    }

    public int getMonth() {
        return month;
    }

    public String getZoneId() {
        return zoneId;
    }

    public List<CalendarEventItem> getEvents() {
        return events;
    }

    public List<HolidayItem> getHolidays() {
        return holidays;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    /**
     * Immutable DTO describing one joined event on the calendar.
     */
    public static final class CalendarEventItem {

        private final String eventId;
        private final String communityName;
        private final String title;
        private final Instant startsAt;
        private final Instant endsAt;

        public CalendarEventItem(
                String eventId, String communityName, String title, Instant startsAt, Instant endsAt) {
            this.eventId = eventId;
            this.communityName = communityName;
            this.title = title;
            this.startsAt = startsAt;
            this.endsAt = endsAt;
        }

        public String getEventId() {
            return eventId;
        }

        public String getCommunityName() {
            return communityName;
        }

        public String getTitle() {
            return title;
        }

        public Instant getStartsAt() {
            return startsAt;
        }

        public Instant getEndsAt() {
            return endsAt;
        }
    }

    /**
     * Immutable DTO describing a public holiday falling in the viewed month.
     */
    public static final class HolidayItem {

        private final LocalDate date;
        private final String name;

        public HolidayItem(LocalDate date, String name) {
            this.date = date;
            this.name = name;
        }

        public LocalDate getDate() {
            return date;
        }

        public String getName() {
            return name;
        }
    }
}
