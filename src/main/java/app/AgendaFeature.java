package app;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import data_access.social.CardStore;
import data_access.social.DiscoveryStore;
import entity.WeeklyTimes;
import interface_adapter.SessionViewModel;
import interface_adapter.buddy_rating.BuddyRatingViewModel;
import interface_adapter.buddy_rating.ViewRateableBuddiesController;
import interface_adapter.buddy_rating.ViewRateableBuddiesPresenter;
import interface_adapter.community.BrowseEventsPresenter;
import interface_adapter.community.CommunityEventsState.EventRow;
import use_case.social_profile.ProfileInteractor;
import use_case.view_rateable_buddies.ViewRateableBuddiesInteractor;
import view.AgendaSnapshot;
import view.CampusAgendaView;
import view.CommunityEventsView;
import view.MainShellView;

/** Reuses existing read use cases with request-local presenters for the two agenda screens. */
final class AgendaFeature {
    private final DataAccessBundle data;
    private final Clock clock;
    private final ZoneId zone;

    AgendaFeature(DataAccessBundle data, Clock clock, ZoneId zone) {
        this.data = data;
        this.clock = clock;
        this.zone = zone;
    }

    void install(MainShellView shell, SessionViewModel session, CommunityEventsView activities) {
        for (boolean today : new boolean[]{true, false}) {
            final var view = new CampusAgendaView(shell, session, clock.withZone(zone), today, this::load, id -> {
                shell.showTab(activities.getViewName());
                activities.selectEvent(id);
            });
            shell.addFeatureTab(view.getViewName(), view.getViewName(), view, view::refreshData);
        }
    }

    List<EventRow> upcoming(String owner) {
        return agendaRows(owner, clock.instant(), false);
    }

    private AgendaSnapshot load(String owner, boolean today) {
        final AgendaSnapshot snapshot;
        if (today) {
            snapshot = loadToday(owner);
        }
        else {
            snapshot = new AgendaSnapshot(upcoming(owner), List.of(), "", 0, false);
        }
        return snapshot;
    }

    private AgendaSnapshot loadToday(String owner) {
        final Instant now = clock.instant();
        final List<EventRow> rows = agendaRows(owner, now, true);
        final var groups = rows.stream().collect(Collectors.partitioningBy(EventRow::isJoinedByCurrentUser));
        final List<EventRow> suggestions = groups.get(false);
        final String times = new ProfileInteractor(new CardStore(data.socialTransactions()))
                .edit(owner).getAvailability().getTimes();
        final LocalDate date = now.atZone(zone).toLocalDate();
        final var score = new DiscoveryStore(data.socialTransactions()).eventScorer(owner);
        final Comparator<EventRow> relevance = Comparator.comparingInt(row -> {
            return score.applyAsInt(row.getCommunityId(), row.getStartsAt());
        });
        suggestions.sort(Comparator.comparing((EventRow row) -> !startsInWindow(row, times, date))
                .thenComparing(relevance.reversed()));
        final boolean fits = !suggestions.isEmpty() && startsInWindow(suggestions.get(0), times, date);
        return new AgendaSnapshot(groups.get(true), suggestions, times, feedbackCount(owner), fits);
    }

    private boolean startsInWindow(EventRow row, String times, LocalDate date) {
        return row.getStartsAt().atZone(zone).toLocalDate().equals(date)
                && WeeklyTimes.bonus(times, row.getStartsAt()) > 0;
    }

    private List<EventRow> agendaRows(String owner, Instant now, boolean includeSuggestions) {
        return data.browseEventsDataAccess().findUpcomingEvents(owner, now, includeSuggestions).stream()
                .map(item -> BrowseEventsPresenter.formatRow(item, zone)).collect(Collectors.toList());
    }

    private long feedbackCount(String owner) {
        final var model = new BuddyRatingViewModel();
        final var ratings = new ViewRateableBuddiesInteractor(data.viewRateableBuddiesDataAccess(),
                new ViewRateableBuddiesPresenter(model, zone), clock);
        new ViewRateableBuddiesController(ratings).execute(owner);
        return model.getState().getItems().stream().filter(item -> item.getExistingScore() == 0).count();
    }
}
