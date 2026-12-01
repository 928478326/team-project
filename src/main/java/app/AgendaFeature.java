package app;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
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
import interface_adapter.community.BrowseEventsController;
import interface_adapter.community.BrowseEventsPresenter;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.community.CommunityEventsViewModel;
import use_case.browse_events.BrowseEventsInteractor;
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
        return events(owner, "ALL").stream().filter(row -> row.isOpenForJoin() && row.isJoinedByCurrentUser())
                .collect(Collectors.toList());
    }

    private AgendaSnapshot load(String owner, boolean today) {
        final List<EventRow> plans = upcoming(owner);
        AgendaSnapshot snapshot = new AgendaSnapshot(plans, List.of(), "", 0, false);
        if (today) {
            final String times = new ProfileInteractor(new CardStore(data.socialTransactions()))
                    .edit(owner).getAvailability().getTimes();
            final List<EventRow> suggestions = new ArrayList<>(events(owner, "recommended"));
            final LocalDate date = LocalDate.now(clock.withZone(zone));
            suggestions.sort(Comparator.comparing(row -> !startsInWindow(row, times, date)));
            final boolean fits = !suggestions.isEmpty() && startsInWindow(suggestions.get(0), times, date);
            snapshot = new AgendaSnapshot(plans, suggestions, times, feedbackCount(owner), fits);
        }
        return snapshot;
    }

    private boolean startsInWindow(EventRow row, String times, LocalDate date) {
        return row.getStartsAt().atZone(zone).toLocalDate().equals(date)
                && WeeklyTimes.bonus(times, row.getStartsAt()) > 0;
    }

    private List<EventRow> events(String owner, String filter) {
        final var model = new CommunityEventsViewModel();
        final var presenter = new BrowseEventsPresenter(model, zone);
        final var browse = new BrowseEventsInteractor(data.browseEventsDataAccess(), presenter, clock,
                new DiscoveryStore(data.socialTransactions())::eventScorer);
        new BrowseEventsController(browse).execute(owner, filter);
        if (!model.getState().getErrorMessage().isBlank()) {
            throw new IllegalStateException(model.getState().getErrorMessage());
        }
        return model.getState().getEvents();
    }

    private long feedbackCount(String owner) {
        final var model = new BuddyRatingViewModel();
        final var ratings = new ViewRateableBuddiesInteractor(data.viewRateableBuddiesDataAccess(),
                new ViewRateableBuddiesPresenter(model, zone), clock);
        new ViewRateableBuddiesController(ratings).execute(owner);
        return model.getState().getItems().stream().filter(item -> item.getExistingScore() == 0).count();
    }
}
