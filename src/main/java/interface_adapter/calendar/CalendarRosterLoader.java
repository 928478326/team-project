package interface_adapter.calendar;

import use_case.view_calendar.EventRoster;

/** Opens a calendar activity's guest list for the current student. */
@FunctionalInterface
public interface CalendarRosterLoader {
    /**
     * Loads the current organizer and participants.
     * @param owner signed-in student ID
     * @param eventId activity ID
     * @return the activity roster
     */
    EventRoster load(String owner, String eventId);
}
