package app;

import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.swing.SwingUtilities;

import entity.Event;
import interface_adapter.community.BrowseEventsController;
import interface_adapter.community.BrowseEventsPresenter;
import interface_adapter.community.CommunityEventsState;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.RecommendEventsPresenter;
import interface_adapter.recommendation.IntentRefinement;
import use_case.browse_events.BrowseEventsInteractor;
import use_case.intent_ranking.IntentOption;
import use_case.intent_ranking.TwoStageRanking.Surface;
import use_case.recommend_events.EventRanking;
import use_case.recommend_events.RankedActivity;
import use_case.recommend_events.RecommendEventsDataAccessInterface;
import use_case.recommend_events.RecommendEventsInputBoundary;
import use_case.recommend_events.RecommendEventsInteractor;
import use_case.recommend_events.RecommendEventsOutputBoundary;
import use_case.recommend_events.RecommendEventsOutputData;

/** Composes the catalog and local matches immediately, then refines the featured picks off the event thread. */
final class PersonalizedActivityFeed implements RecommendEventsInputBoundary, RecommendEventsOutputBoundary {
    private static final int FEATURED = 3;
    private final CommunityEventsViewModel catalog = new CommunityEventsViewModel();
    private final BrowseEventsController browse;
    private final Function<RecommendEventsOutputBoundary, RecommendEventsInputBoundary> rank;
    private final RecommendEventsPresenter presenter;
    private final CommunityEventsViewModel target;
    private final IntentRefinement refinement;
    private final Predicate<String> current;
    private final Clock clock;
    private final RecommendEventsDataAccessInterface events;
    private int homeRequest;

    PersonalizedActivityFeed(DataAccessBundle campus, EventRanking ranking, Clock clock, ZoneId zone,
            CommunityEventsViewModel target, Predicate<String> current, IntentRefinement refinement) {
        this.refinement = refinement;
        this.clock = clock;
        events = campus.recommendEventsDataAccess();
        this.target = target;
        this.current = current;
        presenter = new RecommendEventsPresenter(target, zone);
        browse = new BrowseEventsController(new BrowseEventsInteractor(campus.browseEventsDataAccess(),
                new BrowseEventsPresenter(catalog, zone), clock));
        rank = output -> new RecommendEventsInteractor(events, ranking, output, clock);
    }

    @Override
    public void execute(String actor) {
        catalog.setState(new CommunityEventsState());
        browse.execute(actor, "ALL");
        if (catalog.getState().getErrorMessage().isEmpty()) {
            rank.apply(this).execute(actor);
        }
        else {
            fail(catalog.getState().getErrorMessage());
        }
    }

    @Override
    public void fail(String message) {
        presenter.showCatalogAfterFailure(message, catalog.getState().getEvents(), catalog.getState().getCommunities());
    }

    void loadHomePicks(String actor, Executor worker) {
        final int request = ++homeRequest;
        target.setState(new CommunityEventsState());
        target.firePropertyChanged(CommunityEventsViewModel.LOADING_PICKS);
        final var output = new RecommendEventsOutputBoundary() {
            @Override
            public void present(RecommendEventsOutputData data) {
                publish(() -> PersonalizedActivityFeed.this.present(data));
            }

            @Override
            public void fail(String message) {
                publish(() -> PersonalizedActivityFeed.this.fail(message));
            }

            private void publish(Runnable display) {
                SwingUtilities.invokeLater(() -> {
                    if (homeRequest == request && current.test(actor)) {
                        display.run();
                    }
                });
            }
        };
        worker.execute(() -> rank.apply(output).execute(actor));
    }

    @Override
    public void present(RecommendEventsOutputData data) {
        final var ranked = data.getEvents();
        final var listing = catalog.getState().getEvents();
        final var local = ranked.subList(0, Math.min(FEATURED, ranked.size()));
        presenter.presentFeed(data, local, listing, false);
        if (current.test(data.getActor())) {
            final var displayed = target.getState().getEvents();
            refinement.submit(data.getActor(), (policy, intent) -> {
                return policy.refine(Surface.EVENT, intent, options(ranked))
                        .filter(order -> eventsStillCurrent(ranked));
            }, order -> {
                if (current.test(data.getActor()) && target.getState().getEvents() == displayed) {
                    final var picks = order.stream().limit(FEATURED).map(option -> {
                        return option.getItem().withReason(option.getReason());
                    }).collect(Collectors.toList());
                    presenter.presentFeed(data, picks, listing, true);
                }
            });
        }
    }

    private boolean eventsStillCurrent(List<RankedActivity> ranked) {
        final var byId = events.findEventsByCommunity("ALL").stream()
                .collect(Collectors.toMap(Event::getEventId, Function.identity()));
        final var now = clock.instant();
        return ranked.stream().map(RankedActivity::getEvent)
                .allMatch(item -> item.matchesOpenEvent(byId.get(item.getEventId()), now));
    }

    private static List<IntentOption<RankedActivity>> options(List<RankedActivity> ranked) {
        return ranked.stream().map(activity -> {
            final var event = activity.getEvent();
            final String evidence = event.getTitle() + "\n" + event.getDescription();
            return new IntentOption<>(activity, activity.getPoints(), evidence);
        }).collect(Collectors.toList());
    }
}
