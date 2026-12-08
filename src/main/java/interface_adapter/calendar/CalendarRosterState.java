package interface_adapter.calendar;

import java.util.Map;

import use_case.view_calendar.EventRoster;

/** The organizer and guest list displayed for one booked activity. */
public final class CalendarRosterState {
    private final EventRoster roster;

    public CalendarRosterState(EventRoster roster) {
        this.roster = roster;
    }

    public String getOrganizerId() {
        return roster.getOrganizerId();
    }

    public String getOrganizerName() {
        return roster.getOrganizerName();
    }

    public String getDescription() {
        return roster.getDescription();
    }

    public Map<String, String> getParticipants() {
        return roster.getParticipants();
    }

    public Map<String, String> getGuests() {
        return roster.getGuests();
    }
}
