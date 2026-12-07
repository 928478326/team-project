package interface_adapter.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import app.IntentTestSupport;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import use_case.discover_people.DiscoveryInputBoundary;
import use_case.discover_people.RecommendedPerson;
import use_case.intent_ranking.IntentRatingGateway.Rating;
import use_case.intent_ranking.TwoStageRanking.Surface;

class PeopleIntentPresenterTest {
    @Test
    void usesOnlyPublicTextAndRechecksConsentBeforePublishing() {
        final var session = new SessionViewModel();
        session.setState(SessionState.loggedIn("viewer", "viewer", "Viewer"));
        session.setRecommendationIntent("weekly walks");
        final var a = new RecommendedPerson("id-a", "Alex", "Board games", "chill", "Meet friends", 70);
        final var b = new RecommendedPerson("id-b", "Bea", "Weekly walks", "chill", "Find an activity buddy", 60);
        final var c = new RecommendedPerson("id-c", "Chris", "", "", "", 50);
        final var roster = new ArrayList<>(List.of(a, b, c));
        final var refined = new AtomicReference<List<PersonRow>>();
        final var ranking = IntentTestSupport.refinement(session, (surface, intent, texts) -> {
            assertEquals(Surface.PEOPLE, surface);
            assertEquals("weekly walks", intent);
            assertEquals("Find an activity buddy\nWeekly walks", texts.get(1));
            assertFalse(String.join("", texts).contains("id-b"));
            roster.remove(c);
            return Map.of(1, new Rating(5, "Both want weekly walks."));
        });
        final DiscoveryInputBoundary discovery = new DiscoveryInputBoundary() {
            @Override
            public List<RecommendedPerson> recommendations(String actor) {
                assertEquals("viewer", actor);
                return List.copyOf(roster);
            }

            @Override
            public List<String> enter(String actor) {
                throw new AssertionError("Reading a list cannot reserve introductions.");
            }

            @Override
            public void decide(String actor, String peer, boolean like) {
                throw new AssertionError("Reading a list cannot record a decision.");
            }
        };
        final var presenter = new PeopleIntentPresenter(session, discovery, ranking);
        final var local = roster.stream().map(PersonRow::new).collect(Collectors.toList());
        presenter.refine(local, refined::set);
        final var ids = refined.get().stream().map(PersonRow::getId).collect(Collectors.toList());
        assertEquals(List.of("id-b", "id-a"), ids);
        assertEquals("Both want weekly walks.", refined.get().get(0).getReason());
    }
}
