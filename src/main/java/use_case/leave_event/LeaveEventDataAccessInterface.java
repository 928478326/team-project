package use_case.leave_event;

import java.util.Optional;

import entity.Event;

/**
 * Narrow Data Access Interface for leaving an event (ISP).
 */
public interface LeaveEventDataAccessInterface {

    /**
     * Finds an event by ID.
     *
     * @param eventId target event ID
     * @return event if found
     */
    Optional<Event> findEventById(String eventId);

    /**
     * Removes the participation of {@code userId} in {@code eventId} in one step, so the freed spot
     * can be taken by someone else right away.
     *
     * @param userId student leaving the event
     * @param eventId target event ID
     * @return {@code true} if the student had joined and the spot was removed
     */
    boolean removeParticipation(String userId, String eventId);
}
