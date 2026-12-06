package use_case.remind_events;

import java.time.Instant;
import java.util.List;

/** Read port owned by reminders; feedback eligibility is determined by the ratings feature. */
public interface PendingFeedbackSource {
    /**
     * Finds participated events for which feedback remains outstanding.
     * @param userId recipient
     * @param now current time
     * @return events with pending feedback
     */
    List<ReminderEvent> findPendingFeedback(String userId, Instant now);
}
