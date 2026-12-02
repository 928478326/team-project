package use_case.cancel_event;

import java.util.List;
import java.util.Optional;

import entity.Event;

/**
 * Narrow Data Access Interface for cancelling an event (ISP).
 */
public interface CancelEventDataAccessInterface {

    /**
     * Finds an event by ID.
     *
     * @param eventId target event ID
     * @return event if found
     */
    Optional<Event> findEventById(String eventId);

    /**
     * Lists the students who joined an event.
     *
     * @param eventId target event ID
     * @return IDs of the students who joined
     */
    List<String> findParticipantIds(String eventId);

    /**
     * Stores that an event is cancelled. Participations are kept so the record of who joined stays.
     *
     * @param eventId target event ID
     */
    void markCancelled(String eventId);
}
