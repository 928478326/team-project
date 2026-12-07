package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import data_access.in_memory.InMemoryNotificationDataAccess;
import entity.Notification;
import entity.NotificationType;

/** Tests cross-feature delivery entry points before upstream integration. */
class NotificationDeliveryTest {
    private static final String OWNER = "user-one";
    private static final String OTHER = "user-two";
    private final InMemoryNotificationDataAccess store = new InMemoryNotificationDataAccess();
    private final NotificationDelivery delivery = new NotificationDelivery(store, Clock.fixed(Instant.EPOCH,
            ZoneOffset.UTC));

    @Test
    void eventChangesDeduplicateByOccurrenceAndRecipient() {
        delivery.eventChanged("change-one", OWNER, NotificationType.EVENT_UPDATED, "event-one", "Study");
        delivery.eventChanged("change-one", OWNER, NotificationType.EVENT_UPDATED, "event-one", "Study");
        delivery.eventChanged("change-one", OTHER, NotificationType.EVENT_UPDATED, "event-one", "Study");
        delivery.eventChanged("change-two", OWNER, NotificationType.EVENT_UPDATED, "event-one", "Study");
        assertEquals(2, store.findNotificationsByUser(OWNER).size());
        assertEquals(1, store.findNotificationsByUser(OTHER).size());
    }

    @Test
    void messageDeliveryPreservesReadFlagAndConversationTarget() {
        delivery.messageReceived("message-one", OWNER, "conversation-one", "Sender");
        final Notification first = store.findNotificationsByUser(OWNER).get(0);
        assertEquals(NotificationType.NEW_MESSAGE, first.getType());
        assertEquals("conversation-one", first.getTargetId());
        assertTrue(store.markAsRead(OWNER, first.getNotificationId()));
        delivery.messageReceived("message-one", OWNER, "conversation-one", "Sender");
        assertEquals(1, store.findNotificationsByUser(OWNER).size());
        assertTrue(store.findNotificationsByUser(OWNER).get(0).isRead());
    }
}
