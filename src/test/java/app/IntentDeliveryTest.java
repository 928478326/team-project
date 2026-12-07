package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.recommendation.IntentRefinement;
import use_case.intent_ranking.IntentOption;
import use_case.intent_ranking.IntentRatingGateway.Rating;
import use_case.intent_ranking.TwoStageRanking;
import use_case.intent_ranking.TwoStageRanking.Surface;
import use_case.recommend_events.ActivityPreferences;
import use_case.recommend_events.RankedActivity;

/** Exercises the event feed's local-first delivery and rejection of old session results. */
class IntentDeliveryTest {
    @Test
    void activityFeedUsesPublicTextAndPublishesTheGroundedReason() {
        final var session = signedIn();
        final var picks = new CommunityEventsViewModel();
        final var refinement = IntentTestSupport.refinement(session, (surface, intent, texts) -> {
            assertEquals(Surface.EVENT, surface);
            assertTrue(texts.get(1).contains("\n"));
            return Map.of(1, new Rating(5, "Matches the stated goal."));
        });
        final Clock clock = Clock.systemUTC();
        final var preferences = new ActivityPreferences(java.util.Set.of(), "", null);
        final var feed = new PersonalizedActivityFeed(new InMemoryDataAccessBundle(clock), (owner, now, items) -> {
            final var first = items.get(0);
            final var second = items.get(1);
            final var match = preferences.match(first.getCommunityId(), first.getStartsAt());
            return List.of(new RankedActivity(first, match, false, 20), new RankedActivity(second, match, false, 10));
        }, clock, AppBuilder.TORONTO_ZONE, picks, actor -> true, refinement);
        final var titles = new java.util.ArrayList<String>();
        picks.addPropertyChangeListener(event -> titles.add(picks.getState().getEvents().get(0).getTitle()));
        feed.execute("u-henry");
        assertEquals(2, titles.size());
        assertNotEquals(titles.get(0), titles.get(1));
        assertTrue(picks.getState().getEvents().get(0).getExplanation().contains("Matches the stated goal."));
    }

    @Test
    void oldRequestCannotPublishAfterGoalChangeLogoutOrRelogin() {
        final var session = signedIn();
        final var worker = new ArrayDeque<Runnable>();
        final var ui = new ArrayDeque<Runnable>();
        final var calls = new AtomicInteger();
        final var deliveries = new AtomicInteger();
        final var ranking = new TwoStageRanking((surface, intent, texts) -> {
            calls.incrementAndGet();
            return Map.of(0, new Rating(5, "Evidence"));
        });
        final var refinement = new IntentRefinement(session, ranking, worker::add, ui::add);
        final Runnable submit = () -> {
            refinement.submit("u-henry", Surface.EVENT, () -> List.of(new IntentOption<>("event", 10, "text")),
                    rows -> deliveries.incrementAndGet());
        };
        submit.run();
        session.setRecommendationIntent("a new goal");
        worker.remove().run();
        ui.remove().run();
        assertEquals(0, calls.get());
        submit.run();
        worker.remove().run();
        session.setState(SessionState.loggedOut());
        session.setState(SessionState.loggedIn("u-henry", "henry", "Henry"));
        ui.remove().run();
        assertEquals("", session.intentFor("u-henry"));
        assertEquals(0, deliveries.get());
    }

    private static SessionViewModel signedIn() {
        final var session = new SessionViewModel();
        session.setState(SessionState.loggedIn("u-henry", "henry", "Henry"));
        session.setRecommendationIntent("weekly practice");
        return session;
    }
}
