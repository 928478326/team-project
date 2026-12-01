package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import entity.MeetupFeedback.Focus;
import entity.MeetupFeedback.MeetAgain;

class MeetupRankingPolicyTest {
    private static final String ACTOR = "viewer";
    private static final String OLD = "old";
    private static final String COURSE = "CSC207H1F";
    private static final String FORMAT = "Small group";
    private static final String FREE = "MON 11:00-12:00";
    private static final Set<String> GAMING = Set.of("gaming");
    private static final DiscoveryPreferences MODEL = new DiscoveryPreferences(Map.of());
    private static final DiscoverySignals OWN =
            new DiscoverySignals(GAMING, Set.of(), Set.of(FORMAT), Set.of(COURSE), FREE, "");

    @Test
    void eachStructuredFocusPrioritizesItsOwnEvidence() {
        final Map<String, DiscoverySignals> pool = Map.of(
                "interest", new DiscoverySignals(GAMING, "", ""),
                "course", new DiscoverySignals(Set.of(), Set.of(), Set.of(), Set.of(COURSE), "", ""),
                "time", new DiscoverySignals(Set.of(), FREE, ""),
                "format", new DiscoverySignals(Set.of(), Set.of(), Set.of(FORMAT), Set.of(), "", ""));
        final var options = Map.of(Focus.INTERESTS, "interest", Focus.MAJOR_OR_COURSES, "course",
                Focus.AVAILABILITY, "time", Focus.ACTIVITY_STYLE, "format");
        options.forEach((focus, expected) -> {
            final var ranking = new MeetupRanking(ACTOR, List.of(signal(ACTOR, OLD, 0, MeetAgain.UNSURE, focus)));
            assertEquals(List.of(expected), ranking.rank(OWN, pool, MODEL, false, 1));
            assertEquals(List.of("interest"), ranking.rank(OWN, pool, MODEL, true, 1));
        });
    }

    @Test
    void latestAnswerReplacesOldFocusAndOnlyMyPositiveRatingBoostsThePeer() {
        final var pool = Map.of("alpha", new DiscoverySignals(GAMING, FREE, ""),
                "beta", new DiscoverySignals(GAMING, Set.of(), Set.of(FORMAT), Set.of(), "", ""));
        final var clear = signal(ACTOR, "beta", 2, MeetAgain.YES, Focus.NO_PREFERENCE);
        final var older = signal(ACTOR, OLD, 1, MeetAgain.UNSURE, Focus.AVAILABILITY);
        assertEquals(List.of("alpha", "beta"), new MeetupRanking(ACTOR, List.of(older))
                .rank(OWN, pool, MODEL, false, 2));
        final var incoming = signal("alpha", ACTOR, 3, MeetAgain.YES, Focus.INTERESTS);
        final var ranking = new MeetupRanking(ACTOR, List.of(clear, incoming, older));
        assertEquals(List.of("beta", "alpha"), ranking.rank(OWN, pool, MODEL, false, 2));
        final var withOther = new MeetupRanking(ACTOR, List.of(signal(ACTOR, OLD, 0, MeetAgain.UNSURE, Focus.OTHER)));
        assertEquals(List.of("alpha", "beta"), withOther.rank(OWN, pool, MODEL, false, 2));
        assertEquals(List.of("alpha", "beta"), ranking.rank(OWN, pool, MODEL, true, 2));
    }

    @Test
    void aSavedPlaceBreaksTiesOnlyAfterFeedbackInLaterRounds() {
        final var own = new DiscoverySignals(GAMING, "", "Robarts");
        final var pool = Map.of("alex", OWN, "zoe", new DiscoverySignals(GAMING, "", "ROBARTS"));
        final var ranking = new MeetupRanking(ACTOR, List.of(signal(ACTOR, OLD, 1, MeetAgain.UNSURE, Focus.OTHER)));
        assertEquals(List.of("alex", "zoe"), ranking.rank(own, pool, MODEL, true, 2));
        assertEquals(List.of("zoe", "alex"), ranking.rank(own, pool, MODEL, false, 2));
    }

    @Test
    void latestExplicitNoInEitherDirectionExcludesThatPair() {
        final var earlier = signal("c", ACTOR, 0, MeetAgain.NO, Focus.AVAILABILITY);
        final var ranking = new MeetupRanking(ACTOR, List.of(
                signal(ACTOR, "a", 1, MeetAgain.NO, Focus.OTHER),
                signal("b", ACTOR, 1, MeetAgain.NO, Focus.INTERESTS), earlier,
                signal("c", ACTOR, 2, MeetAgain.UNSURE, Focus.NO_PREFERENCE)));
        assertFalse(ranking.allowsIntroduction("a"));
        assertFalse(ranking.allowsIntroduction("b"));
        assertTrue(ranking.allowsIntroduction("c"));
        assertEquals(List.of("c"), ranking.rank(OWN, Map.of("a", OWN, "b", OWN, "c", OWN), MODEL, false, 3));
    }

    private static MeetupSignal signal(String rater, String peer, int second, MeetAgain again, Focus focus) {
        return new MeetupSignal(rater, peer, "event-" + second, Instant.ofEpochSecond(second), 4, again, focus);
    }
}
