package use_case.view_agenda;

import java.time.Instant;
import java.util.List;

/** Reads upcoming bookings and activities in one query. */
public interface AgendaEventsDataAccessInterface {
    /**
     * Reads upcoming bookings, optionally alongside unjoined events with a free seat.
     * @param owner student whose bookings are requested
     * @param now only events starting strictly after this instant are included
     * @param includeSuggestions whether to also return joinable activities
     * @return rows ordered by start time and then event ID
     */
    List<AgendaEvent> findUpcomingEvents(String owner, Instant now, boolean includeSuggestions);
}
