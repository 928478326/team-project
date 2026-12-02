package use_case.remind_events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import data_access.in_memory.InMemoryNotificationDataAccess;
import entity.Notification;
import entity.NotificationType;

/** Tests deterministic reminder timing and recipient isolation. */
class RemindEventsInteractorTest {
    private static final String OWNER = "user-one";
    private static final String OTHER = "user-two";
    private static final Instant START = Instant.parse("2026-12-03T18:00:00Z");
    private static final Duration DAY = Duration.ofDays(1);
    private static final Duration HOUR = Duration.ofHours(1);
    private static final ReminderEvent EVENT = new ReminderEvent("event-one", "Study session", START);
    private final InMemoryNotificationDataAccess store = new InMemoryNotificationDataAccess();
    private final RecordingOutput output = new RecordingOutput();

    @Test
    void dayThresholdIsInclusiveButNotEarly() {
        synchronize(OWNER, START.minus(DAY).minusSeconds(1), List.of(EVENT), List.of());
        assertTrue(store.findNotificationsByUser(OWNER).isEmpty());
        synchronize(OWNER, START.minus(DAY), List.of(EVENT), List.of());
        final Notification reminder = store.findNotificationsByUser(OWNER).get(0);
        assertEquals(NotificationType.EVENT_REMINDER, reminder.getType());
        assertTrue(reminder.getMessage().contains("24 hours"));
    }

    @Test
    void hourThresholdCreatesSeparateReminderExactlyOnce() {
        synchronize(OWNER, START.minus(DAY), List.of(EVENT), List.of());
        synchronize(OWNER, START.minus(HOUR), List.of(EVENT), List.of());
        synchronize(OWNER, START.minusSeconds(1), List.of(EVENT), List.of());
        final List<Notification> notifications = store.findNotificationsByUser(OWNER);
        assertEquals(2, notifications.size());
        assertTrue(notifications.get(1).getMessage().contains("1 hour"));
    }

    @Test
    void lateJoinDoesNotBackfillStaleDayReminder() {
        synchronize(OWNER, START.minus(HOUR), List.of(EVENT), List.of());
        synchronize(OWNER, START, List.of(EVENT), List.of());
        assertEquals(1, store.findNotificationsByUser(OWNER).size());
        assertTrue(store.findNotificationsByUser(OWNER).get(0).getMessage().contains("1 hour"));
    }

    @Test
    void repeatedRefreshPreservesReadFlag() {
        final Instant now = START.minus(DAY);
        synchronize(OWNER, now, List.of(EVENT), List.of());
        final String noticeId = store.findNotificationsByUser(OWNER).get(0).getNotificationId();
        assertTrue(store.markAsRead(OWNER, noticeId));
        synchronize(OWNER, now.plusSeconds(1), List.of(EVENT), List.of());
        assertEquals(1, store.findNotificationsByUser(OWNER).size());
        assertTrue(store.findNotificationsByUser(OWNER).get(0).isRead());
    }

    @Test
    void pendingFeedbackIsDeduplicatedAndRemovedAfterCompletion() {
        synchronize(OWNER, START.minusSeconds(1), List.of(), List.of(EVENT));
        assertTrue(store.findNotificationsByUser(OWNER).isEmpty());
        synchronize(OWNER, START, List.of(), List.of(EVENT, EVENT));
        synchronize(OWNER, START.plusSeconds(1), List.of(), List.of(EVENT));
        assertEquals(1, store.findNotificationsByUser(OWNER).size());
        assertEquals(NotificationType.FEEDBACK_REMINDER, store.findNotificationsByUser(OWNER).get(0).getType());
        synchronize(OWNER, START.plusSeconds(1), List.of(), List.of());
        assertTrue(store.findNotificationsByUser(OWNER).isEmpty());
    }

    @Test
    void feedbackCleanupDoesNotAffectOtherRecipientsOrEventNotifications() {
        synchronize(OWNER, START.minus(DAY), List.of(EVENT), List.of());
        synchronize(OWNER, START, List.of(), List.of(EVENT));
        synchronize(OTHER, START, List.of(), List.of(EVENT));
        synchronize(OWNER, START.plusSeconds(1), List.of(), List.of());
        assertEquals(1, store.findNotificationsByUser(OWNER).size());
        assertEquals(NotificationType.EVENT_REMINDER, store.findNotificationsByUser(OWNER).get(0).getType());
        assertEquals(1, store.findNotificationsByUser(OTHER).size());
    }

    @Test
    void sourceFailureReportsErrorAndKeepsExistingFeedback() {
        synchronize(OWNER, START, List.of(), List.of(EVENT));
        final PendingFeedbackSource unavailable = (userId, now) -> {
            throw new IllegalStateException("Unavailable");
        };
        final ReminderEventSource empty = (userId, start, end) -> {
            return List.of();
        };
        new RemindEventsInteractor(empty, unavailable, store, output, Clock.fixed(START, ZoneOffset.UTC))
                .execute(new RemindEventsInputData(OWNER));
        assertFalse(output.success);
        assertFalse(output.error.isEmpty());
        assertEquals(1, store.findNotificationsByUser(OWNER).size());
    }

    @Test
    void blankRecipientDoesNotReadOrWriteStorage() {
        synchronize("", START, List.of(EVENT), List.of(EVENT));
        assertFalse(output.success);
        assertFalse(output.error.isEmpty());
        assertTrue(store.findNotificationsByUser(OWNER).isEmpty());
    }

    private void synchronize(String userId, Instant now, List<ReminderEvent> events, List<ReminderEvent> feedback) {
        final ReminderEventSource eventSource = (owner, start, end) -> {
            return events;
        };
        final PendingFeedbackSource feedbackSource = (owner, instant) -> {
            return feedback;
        };
        new RemindEventsInteractor(eventSource, feedbackSource, store, output, Clock.fixed(now, ZoneOffset.UTC))
                .execute(new RemindEventsInputData(userId));
    }

    private static final class RecordingOutput implements RemindEventsOutputBoundary {
        private boolean success;
        private String error = "";

        @Override
        public void prepareSuccessView(String userId) {
            success = true;
            error = "";
        }

        @Override
        public void prepareFailView(String userId, String errorMessage) {
            success = false;
            error = errorMessage;
        }
    }
}
