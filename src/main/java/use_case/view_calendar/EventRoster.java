package use_case.view_calendar;

import java.util.HashMap;
import java.util.Map;

import entity.Event;
import entity.User;

/** The organizer and actual registrations on an activity the viewer joined or organizes. */
public final class EventRoster {
    private final String organizerId;
    private final String organizerName;
    private final String description;
    private final Map<String, String> participants;
    private final Map<String, String> guests;

    private EventRoster(Event event, String organizerName, Map<String, String> participants) {
        this.organizerId = event.getCreatorId();
        this.description = event.getDescription();
        this.organizerName = organizerName;
        this.participants = Map.copyOf(participants);
        final Map<String, String> others = new HashMap<>(participants);
        others.remove(organizerId);
        this.guests = Map.copyOf(others);
    }

    /**
     * Opens the live guest list for a student registered for the event, or for its organizer.
     *
     * <p>Organizers of events published before they joined their own events automatically are not
     * registered, but they can still see who is going.
     * @param data calendar queries
     * @param viewer signed-in student ID
     * @param eventId activity ID
     * @return organizer and registered participants
     * @throws IllegalArgumentException if the event is missing, or the viewer neither joined nor organizes it
     */
    public static EventRoster load(CalendarPeopleDataAccessInterface data, String viewer, String eventId) {
        final Map<String, String> names = data.participantNames(eventId);
        final Event event = data.findEventById(eventId)
                .filter(found -> names.containsKey(viewer) || found.getCreatorId().equals(viewer))
                .orElseThrow(() -> new IllegalArgumentException("This activity is no longer on your calendar."));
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

    /**
     * Everyone registered for the event, including the organizer when they are registered.
     * @return student ID to display name
     */
    public Map<String, String> getParticipants() {
        return participants;
    }

    /**
     * Registered students other than the organizer, so a guest list can show the organizer once on their own.
     * @return student ID to display name
     */
    public Map<String, String> getGuests() {
        return guests;
    }
}
