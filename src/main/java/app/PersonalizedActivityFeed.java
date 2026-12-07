package app;

import java.time.Clock;
import java.time.ZoneId;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.function.Predicate;

import javax.swing.SwingUtilities;

import data_access.gateway.GeminiActivityRanking;
import interface_adapter.community.BrowseEventsController;
import interface_adapter.community.BrowseEventsPresenter;
import interface_adapter.community.CommunityEventsState;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.RecommendEventsPresenter;
import use_case.browse_events.BrowseEventsInteractor;
import use_case.recommend_events.EventRanking;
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
    private final GeminiActivityRanking gemini = new GeminiActivityRanking();
    private final Predicate<String> current;
    private int homeRequest;

    PersonalizedActivityFeed(DataAccessBundle campus, EventRanking ranking, Clock clock, ZoneId zone,
            CommunityEventsViewModel target, Predicate<String> current) {
        this.target = target;
        this.current = current;
        presenter = new RecommendEventsPresenter(target, zone);
        browse = new BrowseEventsController(new BrowseEventsInteractor(campus.browseEventsDataAccess(),
                new BrowseEventsPresenter(catalog, zone), clock));
        rank = output -> new RecommendEventsInteractor(campus.recommendEventsDataAccess(), ranking, output, clock);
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
        if (ranked.size() > 1 && gemini.configured() && current.test(data.getActor())) {
            final var displayed = target.getState().getEvents();
            CompletableFuture.supplyAsync(() -> gemini.select(ranked, FEATURED)).thenAcceptAsync(result -> {
                if (result.isPresent() && current.test(data.getActor()) && target.getState().getEvents() == displayed) {
                    presenter.presentFeed(data, result.get(), listing, true);
                }
            }, SwingUtilities::invokeLater);
        }
    }
}
