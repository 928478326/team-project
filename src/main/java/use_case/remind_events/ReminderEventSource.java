package use_case.remind_events;

import java.time.Instant;
import java.util.List;

/** Read port for events joined by a recipient. */
public interface ReminderEventSource {
    /**
     * Finds joined events in an inclusive start and exclusive end time range.
     * @param userId recipient
     * @param start inclusive range start
     * @param end exclusive range end
     * @return joined events in the range
     */
    List<ReminderEvent> findJoinedEvents(String userId, Instant start, Instant end);
}
