package app;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import entity.Event;
import entity.TimeWindow;
import use_case.check_conflicts.ConflictEvent;
import use_case.check_conflicts.ConflictEventSource;
import use_case.join_event.JoinEventDataAccessInterface;
import use_case.view_calendar.ViewCalendarDataAccessInterface;

/** Adapts existing event query ports without coupling the use-case packages. */
final class ConflictEventSources implements ConflictEventSource {
    private final JoinEventDataAccessInterface events;
    private final ViewCalendarDataAccessInterface calendar;
    private final ZoneId zone;

    ConflictEventSources(JoinEventDataAccessInterface events, ViewCalendarDataAccessInterface calendar, ZoneId zone) {
        this.events = events;
        this.calendar = calendar;
        this.zone = zone;
    }

    @Override
    public Optional<ConflictEvent> findTarget(String eventId) {
        return events.findEventById(eventId).map(ConflictEventSources::fromEvent);
    }

    @Override
    public List<ConflictEvent> findJoinedCandidates(String userId, ConflictEvent target) {
        final LocalDate date = target.getWindow().getStart().atZone(zone).toLocalDate();
        final Instant start = date.atStartOfDay(zone).toInstant();
        final Instant end = date.plusDays(1).atStartOfDay(zone).toInstant();
        final List<ConflictEvent> candidates = new ArrayList<>();
        for (Event event : calendar.findJoinedEventsBetween(userId, start, end)) {
            candidates.add(fromEvent(event));
        }
        return candidates;
    }

    private static ConflictEvent fromEvent(Event event) {
        // PR #23 stores startsAt only; do not pretend the event lasts for an arbitrary duration.
        return new ConflictEvent(event.getEventId(), event.getTitle(), new TimeWindow(event.getStartsAt(), null));
    }
}
