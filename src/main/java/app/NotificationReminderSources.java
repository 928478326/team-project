package app;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import entity.Event;
import use_case.remind_events.PendingFeedbackSource;
import use_case.remind_events.ReminderEvent;
import use_case.remind_events.ReminderEventSource;
import use_case.view_calendar.ViewCalendarDataAccessInterface;
import use_case.view_rateable_buddies.ViewRateableBuddiesDataAccessInterface;
import use_case.view_rateable_buddies.ViewRateableBuddiesOutputData.RateableBuddyItem;

/** Bridges existing event and rating read ports without coupling sibling use cases. */
final class NotificationReminderSources implements ReminderEventSource, PendingFeedbackSource {
    private final ViewCalendarDataAccessInterface events;
    private final ViewRateableBuddiesDataAccessInterface ratings;

    NotificationReminderSources(ViewCalendarDataAccessInterface events,
            ViewRateableBuddiesDataAccessInterface ratings) {
        this.events = Objects.requireNonNull(events);
        this.ratings = Objects.requireNonNull(ratings);
    }

    @Override
    public List<ReminderEvent> findJoinedEvents(String userId, Instant start, Instant end) {
        final List<ReminderEvent> result = new ArrayList<>();
        for (Event event : events.findJoinedEventsBetween(userId, start, end)) {
            result.add(new ReminderEvent(event.getEventId(), event.getTitle(), event.getStartsAt()));
        }
        return result;
    }

    @Override
    public List<ReminderEvent> findPendingFeedback(String userId, Instant now) {
        final Map<String, ReminderEvent> pending = new LinkedHashMap<>();
        for (RateableBuddyItem item : ratings.findRateableBuddies(userId, now)) {
            if (!item.isAlreadyRated()) {
                pending.putIfAbsent(item.getEventId(), new ReminderEvent(item.getEventId(),
                        item.getEventTitle(), item.getEventStartsAt()));
            }
        }
        return new ArrayList<>(pending.values());
    }
}
