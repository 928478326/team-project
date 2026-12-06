package use_case.view_calendar;

import java.util.Map;

import entity.Event;
import entity.User;

/** The organizer and actual registrations on an activity in the viewer's personal calendar. */
public final class EventRoster {
    private final String organizerId;
    private final String organizerName;
    private final String description;
    private final Map<String, String> participants;

    private EventRoster(Event event, String organizerName, Map<String, String> participants) {
        this.organizerId = event.getCreatorId();
        this.description = event.getDescription();
        this.organizerName = organizerName;
        this.participants = Map.copyOf(participants);
    }

    /**
     * Opens the live guest list for a student registered for the event.
     * @param data calendar queries
     * @param viewer signed-in student ID
     * @param eventId activity ID
     * @return organizer and registered participants
     * @throws IllegalArgumentException if the event does not belong to the viewer's calendar
     */
    public static EventRoster load(CalendarPeopleDataAccessInterface data, String viewer, String eventId) {
        final Map<String, String> names = data.participantNames(eventId);
        if (!names.containsKey(viewer)) {
            throw new IllegalArgumentException("This activity is no longer on your calendar.");
        }
        final Event event = data.findEventById(eventId).orElseThrow();
        final String organizer = data.findUserById(event.getCreatorId()).map(User::getDisplayName)
                .orElse("Unknown organizer");
        return new EventRoster(event, organizer, names);
    }

    public String getOrganizerId() {
        return organizerId;
    }

    public String getOrganizerName() {
        return organizerName;
    }

    public String getDescription() {
        return description;
    }

    public Map<String, String> getParticipants() {
        return participants;
    }
}
