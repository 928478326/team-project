package use_case.remind_events;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Stable reminder keys; rescheduled events get new time-based reminder keys. */
final class ReminderIds {
    static final String FEEDBACK_PREFIX = "feedback-reminder-";

    private ReminderIds() {
    }

    static String key(String prefix, String userId, String eventId, String occurrence) {
        final String identity = userId.length() + ":" + userId + eventId.length() + ":" + eventId + occurrence;
        return prefix + UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8));
    }
}
