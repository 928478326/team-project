package use_case.view_agenda;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import entity.WeeklyTimes;

/** Orders today's suggestions and separates them from the student's existing bookings. */
public final class ViewAgendaInteractor implements ViewAgendaInputBoundary {
    private final AgendaEventsDataAccessInterface events;
    private final AgendaContextGateway context;
    private final Clock clock;

    public ViewAgendaInteractor(AgendaEventsDataAccessInterface events, AgendaContextGateway context, Clock clock) {
        this.events = events;
        this.context = context;
        this.clock = clock;
    }

    @Override
    public ViewAgendaOutputData load(String owner, boolean today) {
        final Instant now = clock.instant();
        final LocalDate date = now.atZone(clock.getZone()).toLocalDate();
        final ViewAgendaOutputData result;
        if (today) {
            final List<AgendaEvent> booked = new ArrayList<>();
            final List<AgendaEvent> discoveries = new ArrayList<>();
            final List<AgendaEvent> suggestions = new ArrayList<>();
            final Instant midnight = date.atStartOfDay(clock.getZone()).toInstant();
            for (AgendaEvent event : events.findUpcomingEvents(owner, midnight.minusMillis(1), true)) {
                if (!event.getStartsAt().atZone(clock.getZone()).toLocalDate().equals(date)) {
                    if (!event.isJoinedByCurrentUser() && discoveries.size() < 2) {
                        discoveries.add(event);
                    }
                    continue;
                }
                if (event.isJoinedByCurrentUser()) {
                    booked.add(event);
                }
                else if (event.getStartsAt().isAfter(now)) {
                    suggestions.add(event);
                }
            }
            final String times = context.weeklyTimes(owner);
            final var scorer = context.eventScorer(owner);
            final Comparator<AgendaEvent> relevance = Comparator.comparingInt(event -> {
                return scorer.applyAsInt(event.getCommunityId(), event.getStartsAt());
            });
            suggestions.sort(Comparator.comparing((AgendaEvent event) -> !fits(event, times, date))
                    .thenComparing(relevance.reversed()));
            final boolean available = !suggestions.isEmpty() && fits(suggestions.get(0), times, date);
            result = new ViewAgendaOutputData(booked, suggestions, discoveries, times, available);
        }
        else {
            result = new ViewAgendaOutputData(events.findUpcomingEvents(owner, now, false), List.of(), List.of(),
                    "", false);
        }
        return result;
    }

    private boolean fits(AgendaEvent event, String times, LocalDate date) {
        return event.getStartsAt().atZone(clock.getZone()).toLocalDate().equals(date)
                && WeeklyTimes.includes(times, event.getStartsAt());
    }
}
