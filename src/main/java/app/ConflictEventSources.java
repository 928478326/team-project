package app;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import entity.Event;
import entity.TimeWindow;
import use_case.check_conflicts.ConflictEvent;
import use_case.check_conflicts.ConflictEventSource;
import use_case.join_event.JoinEventDataAccessInterface;
import use_case.view_calendar.ViewCalendarDataAccessInterface;

/**
 * Adapts existing event query ports without coupling the use-case packages.
 *
 * <p>Every event has an end: the one its organizer chose, or {@link Event#DEFAULT_DURATION} after the
 * start for an older event saved without one.
 */
final class ConflictEventSources implements ConflictEventSource {
    private final JoinEventDataAccessInterface events;
    private final ViewCalendarDataAccessInterface calendar;

    ConflictEventSources(JoinEventDataAccessInterface events, ViewCalendarDataAccessInterface calendar) {
        this.events = events;
        this.calendar = calendar;
    }

    @Override
    public Optional<ConflictEvent> findTarget(String eventId) {
        return events.findEventById(eventId).map(ConflictEventSources::fromEvent);
    }

    /**
     * Lists the joined events that could overlap the target: those starting before it ends and at most
     * {@link Event#MAX_DURATION} before it starts, since no event lasts longer.
     *
     * @param userId student whose joined events are checked
     * @param target event the student is about to join, with its end
     * @return joined events that may overlap the target
     */
    @Override
    public List<ConflictEvent> findJoinedCandidates(String userId, ConflictEvent target) {
        final TimeWindow window = target.getWindow();
        final List<ConflictEvent> candidates = new ArrayList<>();
        for (Event event : calendar.findJoinedEventsBetween(userId, window.getStart().minus(Event.MAX_DURATION),
                window.getEnd())) {
            candidates.add(fromEvent(event));
        }
        return candidates;
    }

    private static ConflictEvent fromEvent(Event event) {
        return new ConflictEvent(event.getEventId(), event.getTitle(),
                new TimeWindow(event.getStartsAt(), event.getEndsAt()));
    }
}
