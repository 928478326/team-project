package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import entity.MeetupFeedback.Focus;
import entity.MeetupFeedback.MeetAgain;

/** Checks deterministic, directional meetup evidence separately from storage or the UI. */
class MeetupHistoryTest {
    private static final String VIEWER = "viewer";
    private static final String PEER = "peer";
    private static final Instant NOW = Instant.parse("2026-11-30T15:00:00Z");
    private static final String TIME = "MON 08:00-10:00";
    private static final DiscoveryPreferences COLD = new DiscoveryPreferences(Map.of());
    private static final DiscoverySignals OWN = new DiscoverySignals(Set.of("study"), Set.of("goal"),
            Set.of("Small group"), Set.of("CSC207H1F"), TIME, "Library");
    private static final DiscoverySignals NO_OVERLAP = new DiscoverySignals(Set.of("other"), Set.of("study"),
            Set.of("Other format"), Set.of(), "MON 10:00-11:00", "Gym");

    @ParameterizedTest
    @EnumSource(value = Focus.class, names = {"INTERESTS", "MAJOR_OR_COURSES", "AVAILABILITY", "ACTIVITY_STYLE"})
    void prioritiesNeedVerifiedEvidenceAndContributeOnlyOnce(Focus focus) {
        final var past = signal(VIEWER, "past", "event", NOW, MeetAgain.UNSURE, focus);
        final var history = new MeetupHistory(VIEWER, List.of(past), 150);
        assertEquals(OWN.relevance(OWN, COLD) + 150, OWN.assess(PEER, OWN, COLD, history).getScore());
        final var unrelated = OWN.assess(PEER, NO_OVERLAP, COLD, history);
        assertEquals(OWN.relevance(NO_OVERLAP, COLD), unrelated.getScore());
        assertEquals(List.of(), unrelated.getReasons());
    }

    @Test
    void eachSurveyOptionRewardsOnlyItsCorrespondingDimension() {
        final Map<Focus, DiscoverySignals> peers = Map.of(
                Focus.INTERESTS, new DiscoverySignals(Set.of("study"), Set.of(), Set.of(), Set.of(), "", ""),
                Focus.MAJOR_OR_COURSES, new DiscoverySignals(Set.of(), Set.of(), Set.of(), Set.of("CSC207H1F"), "", ""),
                Focus.ACTIVITY_STYLE, new DiscoverySignals(Set.of(), Set.of(), Set.of("Small group"), Set.of(), "", ""),
                Focus.AVAILABILITY, new DiscoverySignals(Set.of(), Set.of(), Set.of(), Set.of(), TIME, ""));
        for (Focus focus : peers.keySet()) {
            final var past = signal(VIEWER, "past", "event", NOW, MeetAgain.UNSURE, focus);
            final var history = new MeetupHistory(VIEWER, List.of(past), 100);
            peers.forEach((dimension, candidate) -> {
                int bonus = 0;
                if (focus == dimension) {
                    bonus = 100;
                }
                assertEquals(OWN.relevance(candidate, COLD) + bonus, OWN.assess(PEER, candidate, COLD,
                        history).getScore(), focus + " matched against " + dimension);
            });
        }
    }

    @Test
    void legacyCategoriesAloneCannotProveSharedInterests() {
        final var legacy = new DiscoverySignals(Set.of("study", "Small group"), "", "");
        final var history = new MeetupHistory(VIEWER, List.of(), 100);
        assertTrue(OWN.relevance(legacy, COLD) > 0);
        assertEquals(List.of(), OWN.assess(PEER, legacy, COLD, history).getReasons());
    }

    @ParameterizedTest
    @EnumSource(value = Focus.class, names = {"OTHER", "NO_PREFERENCE"})
    void newerExplicitNonScoringPriorityClearsAnOlderOne(Focus neutral) {
        final var first = signal(VIEWER, "previous", "a", NOW, MeetAgain.NO, Focus.INTERESTS);
        final var clear = signal(VIEWER, "different", "z", NOW, MeetAgain.UNSURE, neutral);
        final var incoming = signal(PEER, VIEWER, "newest", NOW.plusSeconds(1), MeetAgain.YES, Focus.AVAILABILITY);
        final var history = new MeetupHistory(VIEWER, List.of(clear, incoming, first), 300);
        assertEquals(OWN.relevance(OWN, COLD), OWN.assess(PEER, OWN, COLD, history).getScore());
    }

    @Test
    void latestDirectionalAnswerControlsBothExclusionAndOwnPositiveEvidence() {
        final List<MeetupSignal> signals = new ArrayList<>(List.of(
                signal(VIEWER, PEER, "first", NOW, MeetAgain.NO, Focus.ACTIVITY_STYLE),
                signal(VIEWER, PEER, "second", NOW, MeetAgain.YES, Focus.INTERESTS),
                signal(PEER, VIEWER, "reverse", NOW, MeetAgain.NO, Focus.MAJOR_OR_COURSES),
                signal(PEER, VIEWER, "legacy", NOW.plusSeconds(1), MeetAgain.UNANSWERED, null)));
        for (int index = 0; index < 2; index++) {
            final var history = new MeetupHistory(VIEWER, signals, 100);
            assertFalse(history.excludes(PEER));
            assertEquals(OWN.relevance(OWN, COLD) + 300, OWN.assess(PEER, OWN, COLD, history).getScore());
            assertEquals(List.of("SHARED_INTERESTS", "SHARED_COURSE", "SHARED_FORMAT", "OVERLAPPING_TIME",
                    "POSITIVE_MEETUP"), OWN.assess(PEER, OWN, COLD, history).getReasons());
            Collections.reverse(signals);
        }
        signals.add(signal(VIEWER, PEER, "latest", NOW.plusSeconds(2), MeetAgain.NO, Focus.OTHER));
        assertTrue(new MeetupHistory(VIEWER, signals, 0).excludes(PEER));
    }

    @Test
    void lowStarsAndAmbiguousLegacyAnswersGiveNoPositiveSignal() {
        final var low = new MeetupSignal(VIEWER, PEER, "low", NOW, 3, MeetAgain.YES, null);
        final var ambiguous = signal(VIEWER, "other", "legacy", NOW, MeetAgain.UNANSWERED, null);
        final var history = new MeetupHistory(VIEWER, List.of(low, ambiguous), 0);
        for (String target : List.of(PEER, "other", "stranger")) {
            assertFalse(history.excludes(target));
            assertEquals(List.of(), OWN.assess(target, NO_OVERLAP, COLD, history).getReasons());
        }
    }

    @Test
    void missingLegacyFocusKeepsTheLatestExplicitPriorityAndBoundsItsWeight() {
        final var explicit = signal(VIEWER, "earlier", "a", NOW, MeetAgain.UNSURE, Focus.AVAILABILITY);
        final var legacy = signal(VIEWER, "later", "b", NOW.plusSeconds(1), MeetAgain.UNANSWERED, null);
        final var signals = List.of(legacy, explicit);
        final int base = OWN.relevance(OWN, COLD);
        assertEquals(base + 300, OWN.assess(PEER, OWN, COLD, new MeetupHistory(VIEWER, signals, 500)).getScore());
        assertEquals(base, OWN.assess(PEER, OWN, COLD, new MeetupHistory(VIEWER, signals, -1)).getScore());
        assertEquals(Set.of("study", "goal", "Small group"), OWN.getCategories());
    }

    private static MeetupSignal signal(String author, String peer, String event, Instant time,
            MeetAgain again, Focus focus) {
        return new MeetupSignal(author, peer, event, time, 4, again, focus);
    }
}
