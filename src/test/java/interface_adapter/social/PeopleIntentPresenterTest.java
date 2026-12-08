package interface_adapter.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import app.IntentTestSupport;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.recommendation.IntentRefinement;
import use_case.discover_people.DiscoveryInputBoundary;
import use_case.discover_people.RecommendedPerson;
import use_case.intent_ranking.IntentRatingGateway.Rating;
import use_case.intent_ranking.TwoStageRanking;
import use_case.intent_ranking.TwoStageRanking.Surface;

class PeopleIntentPresenterTest {
    private final SessionViewModel session = new SessionViewModel();

    PeopleIntentPresenterTest() {
        session.setState(SessionState.loggedIn("viewer", "viewer", "Viewer"));
        session.setRecommendationIntent("weekly walks");
    }

    @Test
    void usesOnlyPublicTextAndRechecksConsentBeforePublishing() {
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
        final var presenter = new PeopleIntentPresenter(session, discovery(roster), ranking);
        presenter.refine(refined::set);
        final var ids = refined.get().stream().map(PersonRow::getId).collect(Collectors.toList());
        assertEquals(List.of("id-b", "id-a"), ids);
        assertEquals("Both want weekly walks.", refined.get().get(0).getReason());
    }

    @Test
    void queuedRefinementSendsOnlyCurrentlyEligibleText() {
        final var withdrawn = new RecommendedPerson("a", "Alex", "Withdrawn bio", "", "Old goal", 70);
        final var original = new RecommendedPerson("b", "Bea", "Previous bio", "", "Previous goal", 60);
        final var roster = new ArrayList<>(List.of(withdrawn, original));
        final var discovery = discovery(roster);
        assertEquals(List.of(withdrawn, original), discovery.recommendations("viewer"));
        final var worker = new ArrayDeque<Runnable>();
        final var sent = new AtomicReference<List<String>>();
        final var refined = new AtomicReference<List<PersonRow>>();
        final var policy = new TwoStageRanking((surface, intent, texts) -> {
            sent.set(List.copyOf(texts));
            return Map.of(0, new Rating(5, "Current fit."));
        });
        final var presenter = new PeopleIntentPresenter(session, discovery,
                new IntentRefinement(session, policy, worker::add, Runnable::run));
        presenter.refine(refined::set);
        roster.remove(withdrawn);
        roster.set(0, new RecommendedPerson("b", "Bea", "Updated bio", "", "New goal", 60));
        worker.remove().run();
        assertEquals(List.of("New goal\nUpdated bio"), sent.get());
        assertEquals(1, refined.get().size());
        assertEquals("Updated bio", refined.get().get(0).getBio());
        assertEquals("Current fit.", refined.get().get(0).getReason());
    }

    @Test
    void emptyRosterClearsLocalRowsWithoutCallingTheGateway() {
        final var person = new RecommendedPerson("a", "Alex", "Public bio", "", "Meet friends", 70);
        final var roster = new ArrayList<>(List.of(person));
        final var worker = new ArrayDeque<Runnable>();
        final var calls = new AtomicInteger();
        final var refined = new AtomicReference<>(List.of(new PersonRow(person)));
        final var policy = new TwoStageRanking((surface, intent, texts) -> {
            calls.incrementAndGet();
            return Map.of();
        });
        final var presenter = new PeopleIntentPresenter(session, discovery(roster),
                new IntentRefinement(session, policy, worker::add, Runnable::run));
        presenter.refine(refined::set);
        roster.clear();
        worker.remove().run();
        assertEquals(0, calls.get());
        assertEquals(List.of(), refined.get());
    }

    private static DiscoveryInputBoundary discovery(List<RecommendedPerson> roster) {
        return new DiscoveryInputBoundary() {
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
    }
}
