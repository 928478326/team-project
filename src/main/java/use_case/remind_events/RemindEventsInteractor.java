package use_case.remind_events;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import entity.Notification;
import entity.NotificationType;

/** Generates due reminders and removes feedback reminders after feedback is complete. */
public final class RemindEventsInteractor implements RemindEventsInputBoundary {
    private static final Duration DAY = Duration.ofDays(1);
    private static final Duration HOUR = Duration.ofHours(1);
    private final ReminderEventSource events;
    private final PendingFeedbackSource feedback;
    private final ReminderNotificationStore store;
    private final RemindEventsOutputBoundary output;
    private final Clock clock;

    public RemindEventsInteractor(ReminderEventSource events, PendingFeedbackSource feedback,
            ReminderNotificationStore store, RemindEventsOutputBoundary output, Clock clock) {
        this.events = Objects.requireNonNull(events);
        this.feedback = Objects.requireNonNull(feedback);
        this.store = Objects.requireNonNull(store);
        this.output = Objects.requireNonNull(output);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(RemindEventsInputData inputData) {
        final String userId = inputData.getUserId();
        if (userId.isEmpty()) {
            output.prepareFailView(userId, "Sign in to synchronize reminders.");
        }
        else {
            synchronize(userId);
        }
    }

    private void synchronize(String userId) {
        final Instant now = clock.instant();
        boolean failed = false;
        try {
            synchronizeUpcoming(userId, now);
            synchronizeFeedback(userId, now);
        }
        catch (IllegalStateException ex) {
            failed = true;
        }
        if (failed) {
            output.prepareFailView(userId, "Could not synchronize reminders. Please refresh to retry.");
        }
        else {
            output.prepareSuccessView(userId);
        }
    }

    private void synchronizeUpcoming(String userId, Instant now) {
        final List<ReminderEvent> upcoming = events.findJoinedEvents(userId, now, now.plus(DAY).plusMillis(1));
        for (ReminderEvent event : upcoming) {
            final Duration remaining = Duration.between(now, event.getStartsAt());
            if (!remaining.isNegative() && !remaining.isZero() && remaining.compareTo(DAY) <= 0) {
                deliverUpcoming(userId, event, now, remaining);
            }
        }
    }

    private void deliverUpcoming(String userId, ReminderEvent event, Instant now, Duration remaining) {
        String prefix = "event-reminder-day-";
        String message = " starts within 24 hours.";
        if (remaining.compareTo(HOUR) <= 0) {
            prefix = "event-reminder-hour-";
            message = " starts within 1 hour.";
        }
        final String key = ReminderIds.key(prefix, userId, event.getEventId(), event.getStartsAt().toString());
        store.saveIfAbsent(new Notification(key, userId, NotificationType.EVENT_REMINDER,
                event.getTitle() + message, event.getEventId(), now, false));
    }

    private void synchronizeFeedback(String userId, Instant now) {
        final List<ReminderEvent> pending = feedback.findPendingFeedback(userId, now);
        final Set<String> pendingIds = new HashSet<>();
        for (ReminderEvent event : pending) {
            if (!event.getStartsAt().isAfter(now)) {
                final String key = ReminderIds.key(ReminderIds.FEEDBACK_PREFIX, userId, event.getEventId(), "");
                pendingIds.add(key);
                store.saveIfAbsent(new Notification(key, userId, NotificationType.FEEDBACK_REMINDER,
                        "Please submit feedback for " + event.getTitle() + ".", event.getEventId(), now, false));
            }
        }
        removeCompleted(userId, pendingIds);
    }

    private void removeCompleted(String userId, Set<String> pendingIds) {
        for (Notification notification : store.findNotificationsByUser(userId)) {
            final String key = notification.getNotificationId();
            if (notification.getType() == NotificationType.FEEDBACK_REMINDER
                    && key.startsWith(ReminderIds.FEEDBACK_PREFIX) && !pendingIds.contains(key)) {
                store.deleteOwned(userId, key);
            }
        }
    }
}
