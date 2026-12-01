package use_case.browse_events;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import entity.Community;
import entity.Event;
import entity.User;
import use_case.browse_events.BrowseEventsOutputData.EventItem;

/**
 * Narrow Data Access Interface for browsing community events (ISP).
 */
public interface BrowseEventsDataAccessInterface {

    /**
     * Checks whether the specified community ID exists.
     *
     * @param communityId canonical community ID
     * @return {@code true} if valid
     */
    boolean communityExists(String communityId);

    /**
     * Returns all communities for name resolution.
     *
     * @return list of communities
     */
    List<Community> findAllCommunities();

    /**
     * Returns events for a specific community, or all events if {@code communityId} is null/ALL.
     *
     * @param communityId community ID or {@code "ALL"}
     * @return matching events
     */
    List<Event> findEventsByCommunity(String communityId);

    /**
     * Reads upcoming bookings, optionally alongside unjoined events with a free seat.
     * @param owner student whose bookings are requested
     * @param now only events starting strictly after this instant are included
     * @param includeSuggestions whether to also return joinable activities
     * @return rows ordered by start time and then event ID
     */
    List<EventItem> findUpcomingEvents(String owner, Instant now, boolean includeSuggestions);

    /**
     * Counts current participants for an event.
     *
     * @param eventId event ID
     * @return participant count
     */
    int countParticipants(String eventId);

    /**
     * Checks whether a user has already joined the event.
     *
     * @param userId user ID
     * @param eventId event ID
     * @return {@code true} if already participating
     */
    boolean hasUserJoined(String userId, String eventId);

    /**
     * Looks up a user by ID (for creator display name).
     *
     * @param userId user ID
     * @return matching user if present
     */
    Optional<User> findUserById(String userId);
}
