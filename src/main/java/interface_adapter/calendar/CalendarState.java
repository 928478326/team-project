package interface_adapter.calendar;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import use_case.view_calendar.ViewCalendarOutputData.CalendarEventItem;

/**
 * UI state for the personal monthly Calendar view.
 *
 * <p>Rows carry their day of the month so the view can place them in a month grid without
 * re-parsing formatted text.
 *
 * <p><b>Owner: Track B (Community &amp; Calendar Lead)</b>
 */
public final class CalendarState {

    /** Zone shown before the first load; the presenter replaces it with the app's zone. */
    public static final String DEFAULT_ZONE = "America/Toronto";

    private int year;
    private int month;
    private String zoneLabel = DEFAULT_ZONE;
    private List<CalendarEventRow> events = Collections.emptyList();
    private List<HolidayRow> holidays = Collections.emptyList();
    private String statusMessage = "";
    private String errorMessage = "";
    private String ownerUserId = "";

    /** Starts on the current month in Toronto. */
    public CalendarState() {
        final YearMonth now = YearMonth.now(ZoneId.of(DEFAULT_ZONE));
        this.year = now.getYear();
        this.month = now.getMonthValue();
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public int getMonth() {
        return month;
    }

    public void setMonth(int month) {
        this.month = month;
    }

    public String getZoneLabel() {
        return zoneLabel;
    }

    /**
     * Resolves the displayed zone, using the campus zone if unavailable.
     * @return the zone for calendar dates and times
     */
    public ZoneId getDisplayZone() {
        ZoneId zone;
        try {
            zone = ZoneId.of(zoneLabel);
        }
        catch (DateTimeException ex) {
            zone = ZoneId.of(DEFAULT_ZONE);
        }
        return zone;
    }

    public void setZoneLabel(String zoneLabel) {
        this.zoneLabel = Objects.requireNonNullElse(zoneLabel, "");
    }

    public List<CalendarEventRow> getEvents() {
        return events;
    }

    public void setEvents(List<CalendarEventRow> events) {
        this.events = Collections.unmodifiableList(
                new ArrayList<>(Objects.requireNonNullElse(events, Collections.emptyList())));
    }

    public List<HolidayRow> getHolidays() {
        return holidays;
    }

    public void setHolidays(List<HolidayRow> holidays) {
        this.holidays = Collections.unmodifiableList(
                new ArrayList<>(Objects.requireNonNullElse(holidays, Collections.emptyList())));
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = Objects.requireNonNullElse(statusMessage, "");
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = Objects.requireNonNullElse(errorMessage, "");
    }

    /**
     * Returns the student whose events and messages this state holds.
     *
     * @return owner user ID, or {@code ""} before any calendar has loaded
     */
    public String getOwnerUserId() {
        return ownerUserId;
    }

    public void setOwnerUserId(String ownerUserId) {
        this.ownerUserId = Objects.requireNonNullElse(ownerUserId, "");
    }

    /**
     * Formatted calendar event row for Swing rendering.
     */
    public static final class CalendarEventRow {

        private final String eventId;
        private final String formattedDateTime;
        private final String communityName;
        private final String title;
        private final int dayOfMonth;
        private final String timeText;
        private final Instant startsAt;
        private final Instant endsAt;

        /**
         * Creates a row.
         *
         * @param item the joined event, with its exact start and end for comparing with the campus clock
         * @param formattedDateTime when it runs in local time, e.g. {@code Thu Dec 3, 14:00 - 16:00}
         * @param dayOfMonth local day of the month (1..31) the event starts on
         * @param timeText local start time, e.g. {@code 14:00}
         */
        public CalendarEventRow(CalendarEventItem item, String formattedDateTime, int dayOfMonth, String timeText) {
            this.eventId = item.getEventId();
            this.formattedDateTime = formattedDateTime;
            this.communityName = item.getCommunityName();
            this.title = item.getTitle();
            this.dayOfMonth = dayOfMonth;
            this.timeText = timeText;
            this.startsAt = item.getStartsAt();
            this.endsAt = item.getEndsAt();
        }

        public String getEventId() {
            return eventId;
        }

        public String getFormattedDateTime() {
            return formattedDateTime;
        }

        public String getCommunityName() {
            return communityName;
        }

        public String getTitle() {
            return title;
        }

        public int getDayOfMonth() {
            return dayOfMonth;
        }

        public Instant getStartsAt() {
            return startsAt;
        }

        public Instant getEndsAt() {
            return endsAt;
        }

        public String getTimeText() {
            return timeText;
        }
    }

    /**
     * Public holiday on a given day of the displayed month.
     */
    public static final class HolidayRow {

        private final int dayOfMonth;
        private final String name;

        public HolidayRow(int dayOfMonth, String name) {
            this.dayOfMonth = dayOfMonth;
            this.name = name;
        }

        public int getDayOfMonth() {
            return dayOfMonth;
        }

        public String getName() {
            return name;
        }
    }
}
