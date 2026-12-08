package use_case.create_event;

import java.time.Instant;

import entity.Event;

/**
 * Narrow Data Access Interface for creating an event (ISP).
 */
public interface CreateEventDataAccessInterface {

    /**
     * Verifies that the target community exists.
     *
     * @param communityId canonical community ID
     * @return {@code true} if present
     */
    boolean communityExists(String communityId);

    /**
     * Stores an event as it is, without adding anyone to it. Used to seed demo and test data.
     *
     * @param event validated event entity
     */
    void saveEvent(Event event);

    /**
     * Publishes a new event with its organizer as the first participant, in one atomic step:
     * either both are stored or neither is.
     *
     * @param event validated event entity
     * @param joinedAt when the organizer joined, normally the publishing time
     * @throws IllegalStateException if the event could not be stored
     */
    void saveEventWithOrganizer(Event event, Instant joinedAt);
}
