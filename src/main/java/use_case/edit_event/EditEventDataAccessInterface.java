package use_case.edit_event;

import java.util.List;
import java.util.Optional;

import entity.Event;

/**
 * Narrow Data Access Interface for editing an event (ISP).
 */
public interface EditEventDataAccessInterface {

    /**
     * Finds an event by ID.
     *
     * @param eventId target event ID
     * @return event if found
     */
    Optional<Event> findEventById(String eventId);

    /**
     * Counts the students who joined an event.
     *
     * @param eventId target event ID
     * @return number of participants
     */
    int countParticipants(String eventId);

    /**
     * Lists the students who joined an event.
     *
     * @param eventId target event ID
     * @return IDs of the students who joined
     */
    List<String> findParticipantIds(String eventId);

    /**
     * Replaces the stored details of an existing event with {@code event}'s details.
     *
     * @param event edited event with the same ID
     */
    void updateEvent(Event event);
}
