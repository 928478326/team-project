package use_case.view_calendar;

import java.util.Map;
import java.util.Optional;

import entity.Event;
import entity.User;

/** Reads people for a single calendar activity, including completed activities. */
public interface CalendarPeopleDataAccessInterface {
    /**
     * Looks up the original activity.
     * @param eventId activity ID
     * @return the saved event, when present
     */
    Optional<Event> findEventById(String eventId);

    /**
     * Looks up the organizer even when they did not register as a participant.
     * @param userId student ID
     * @return the organizer's account, when present
     */
    Optional<User> findUserById(String userId);

    /**
     * Reads the display names of registered participants keyed by stable account ID.
     * @param eventId activity ID
     * @return participant names
     */
    Map<String, String> participantNames(String eventId);
}
