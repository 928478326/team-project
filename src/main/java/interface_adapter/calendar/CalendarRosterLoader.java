package interface_adapter.calendar;

/** Opens a calendar activity's guest list for the current student. */
@FunctionalInterface
public interface CalendarRosterLoader {
    /**
     * Loads the current organizer and participants.
     * @param owner signed-in student ID
     * @param eventId activity ID
     * @return the activity roster
     */
    CalendarRosterState load(String owner, String eventId);
}
