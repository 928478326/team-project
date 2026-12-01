package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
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
            pool.forEach((id, signals) -> assertEquals(id.equals(expected), OWN.matchesFocus(signals, focus)));
        });
        assertFalse(OWN.matchesFocus(OWN, Focus.NO_PREFERENCE));
        assertFalse(OWN.matchesFocus(OWN, Focus.OTHER));
    }

    @Test
    void directionalCoverageAndOwnFeedbackUseDistinctEvidence() {
        final var mixed = new DiscoverySignals(Set.of("gaming", "food"), Set.of(), Set.of(FORMAT), Set.of(), "",
                "Robarts");
        assertEquals(1, OWN.interestCoverage(mixed, MODEL));
        assertEquals(0.5, mixed.interestCoverage(OWN, MODEL));
        final var history = new MeetupRanking(ACTOR, List.of(signal(ACTOR, "p", 2, MeetAgain.YES, Focus.OTHER),
                signal("q", ACTOR, 1, MeetAgain.YES, Focus.INTERESTS)), Instant.ofEpochSecond(2));
        assertEquals(1, history.positiveExperience("p"));
        assertEquals(0, history.positiveExperience("q"));
        final var samePlace = new DiscoverySignals(GAMING, "", "ROBARTS");
        assertEquals(0.5, mixed.compatibility(samePlace, MODEL, history.positiveExperience("p")));
        assertEquals(0.25, mixed.compatibility(samePlace, MODEL, history.positiveExperience("q")));
    }

    @Test
    void aSpecificPositiveAnswerHalvesInThirtyDaysAndStartsOnlyWhenSubmitted() {
        final var answer = signal(ACTOR, "peer", 1, MeetAgain.YES, Focus.INTERESTS);
        final var savedAt = answer.getRatedAt();
        assertEquals(0, new MeetupRanking(ACTOR, List.of(answer), savedAt.minusMillis(1)).positiveExperience("peer"));
        assertEquals(1, new MeetupRanking(ACTOR, List.of(answer), savedAt).positiveExperience("peer"));
        final var later = new MeetupRanking(ACTOR, List.of(answer), savedAt.plus(Duration.ofDays(30)));
        assertEquals(0.5, later.positiveExperience("peer"));
        final var refusal = signal(ACTOR, "peer", 0, MeetAgain.NO, Focus.OTHER);
        assertFalse(new MeetupRanking(ACTOR, List.of(refusal, answer), Instant.EPOCH).allowsIntroduction("peer"));
    }

    @Test
    void latestExplicitNoInEitherDirectionExcludesThatPair() {
        final var earlier = signal("c", ACTOR, 0, MeetAgain.NO, Focus.AVAILABILITY);
        final var ranking = new MeetupRanking(ACTOR, List.of(
                signal(ACTOR, "a", 1, MeetAgain.NO, Focus.OTHER),
                signal("b", ACTOR, 1, MeetAgain.NO, Focus.INTERESTS), earlier,
                signal("c", ACTOR, 2, MeetAgain.UNSURE, Focus.NO_PREFERENCE)), Instant.ofEpochSecond(3));
        assertFalse(ranking.allowsIntroduction("a"));
        assertFalse(ranking.allowsIntroduction("b"));
        assertTrue(ranking.allowsIntroduction("c"));
    }

    @Test
    void anAmbiguousLegacyAnswerCannotReopenAnExplicitRefusal() {
        final var refusal = signal("p", ACTOR, 1, MeetAgain.NO, Focus.INTERESTS);
        final var legacy = signal("p", ACTOR, 2, MeetAgain.UNANSWERED, null);
        final var history = new MeetupRanking(ACTOR, List.of(legacy, refusal), Instant.ofEpochSecond(3));
        assertFalse(history.allowsIntroduction("p"));
    }

    private static MeetupSignal signal(String rater, String peer, int second, MeetAgain again, Focus focus) {
        return new MeetupSignal(rater, peer, "event-" + second, Instant.ofEpochSecond(second), 4, again, focus);
    }
}
