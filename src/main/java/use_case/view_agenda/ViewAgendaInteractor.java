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
        final List<AgendaEvent> all = events.findUpcomingEvents(owner, now, today);
        final ViewAgendaOutputData result;
        if (today) {
            final List<AgendaEvent> booked = new ArrayList<>();
            final List<AgendaEvent> suggestions = new ArrayList<>();
            for (AgendaEvent event : all) {
                if (event.isJoinedByCurrentUser()) {
                    booked.add(event);
                }
                else {
                    suggestions.add(event);
                }
            }
            final String times = context.weeklyTimes(owner);
            final LocalDate date = now.atZone(clock.getZone()).toLocalDate();
            final var scorer = context.eventScorer(owner);
            final Comparator<AgendaEvent> relevance = Comparator.comparingInt(event -> {
                return scorer.applyAsInt(event.getCommunityId(), event.getStartsAt());
            });
            suggestions.sort(Comparator.comparing((AgendaEvent event) -> !fits(event, times, date))
                    .thenComparing(relevance.reversed()));
            final boolean available = !suggestions.isEmpty() && fits(suggestions.get(0), times, date);
            result = new ViewAgendaOutputData(booked, suggestions, times, context.unanswered(owner, now), available);
        }
        else {
            result = new ViewAgendaOutputData(all, List.of(), "", 0, false);
        }
        return result;
    }

    private boolean fits(AgendaEvent event, String times, LocalDate date) {
        return event.getStartsAt().atZone(clock.getZone()).toLocalDate().equals(date)
                && WeeklyTimes.bonus(times, event.getStartsAt()) > 0;
    }
}
