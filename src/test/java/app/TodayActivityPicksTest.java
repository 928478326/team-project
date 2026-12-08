package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.onEdt;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import interface_adapter.community.CommunityEventsViewModel;
import use_case.recommend_events.EventRanking;

/** Completes Today requests out of order, including an old account's error after switching back. */
class TodayActivityPicksTest {
    @Test
    void publishesOnlyCurrentResultsOnTheEventThread() throws Exception {
        final var actor = new AtomicReference<>("first");
        final var deliveries = new AtomicInteger();
        final var model = new CommunityEventsViewModel();
        model.addPropertyChangeListener(event -> {
            assertTrue(SwingUtilities.isEventDispatchThread());
            if (!CommunityEventsViewModel.LOADING_PICKS.equals(event.getPropertyName())) {
                deliveries.incrementAndGet();
            }
        });
        final Clock clock = Clock.systemUTC();
        final var calls = new AtomicInteger();
        final EventRanking ranking = (owner, now, rows) -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            if (calls.incrementAndGet() > 1) {
                throw new IllegalStateException("Earlier request failed");
            }
            return List.of();
        };
        final var feed = new PersonalizedActivityFeed(new InMemoryDataAccessBundle(clock), ranking, clock,
                AppBuilder.TORONTO_ZONE, model, owner -> owner.equals(actor.get()),
                IntentRankingFeature.create(new interface_adapter.SessionViewModel()));
        final Deque<Runnable> queued = new ArrayDeque<>();
        onEdt(() -> {
            feed.loadHomePicks("first", queued::addLast);
            actor.set("second");
            feed.loadHomePicks("second", queued::addLast);
            return null;
        });
        queued.removeLast().run();
        onEdt(() -> {
            assertEquals(1, deliveries.get());
            actor.set("first");
            return null;
        });
        queued.removeFirst().run();
        onEdt(() -> {
            assertEquals(1, deliveries.get());
            assertFalse(model.getState().hasRecommendationLoadError());
            return null;
        });
    }
}
