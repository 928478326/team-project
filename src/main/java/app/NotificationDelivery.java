package app;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

import entity.Notification;
import entity.NotificationType;
import use_case.remind_events.ReminderNotificationStore;

/** Delivery entry points for future event-change and direct-message notifier adapters. */
public final class NotificationDelivery {
    private final ReminderNotificationStore store;
    private final Clock clock;

    public NotificationDelivery(ReminderNotificationStore store, Clock clock) {
        this.store = Objects.requireNonNull(store);
        this.clock = Objects.requireNonNull(clock);
    }

    /**
     * Delivers an event change once for the specified recipient and change ID.
     * @param changeId unique occurrence ID, not just an event ID
     * @param userId recipient
     * @param type event change kind
     * @param eventId related event
     * @param title event title
     * @throws IllegalArgumentException if type is not an event change
     */
    public void eventChanged(String changeId, String userId, NotificationType type, String eventId, String title) {
        final String message;
        switch (type) {
            case EVENT_JOINED:
                message = "Someone joined " + title + '.';
                break;
            case EVENT_LEFT:
                message = "Someone left " + title + '.';
                break;
            case EVENT_UPDATED:
                message = title + " was updated.";
                break;
            case EVENT_CANCELLED:
                message = title + " was cancelled.";
                break;
            default:
                throw new IllegalArgumentException("Expected an event change notification type.");
        }
        deliver(changeId, userId, type, eventId, message);
    }

    /**
     * Delivers a new-message notification without copying private message contents.
     * @param messageId stable unique message ID
     * @param userId recipient
     * @param conversationId related conversation
     * @param senderName sender display name
     */
    public void messageReceived(String messageId, String userId, String conversationId, String senderName) {
        deliver(messageId, userId, NotificationType.NEW_MESSAGE, conversationId,
                "New message from " + senderName + '.');
    }

    private void deliver(String occurrence, String userId, NotificationType type, String target, String message) {
        final String identity = userId.length() + ":" + userId + type.name() + ":" + occurrence;
        final String key = "delivery-" + UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8));
        store.saveIfAbsent(new Notification(key, userId, type, message, target, clock.instant(), false));
    }
}
