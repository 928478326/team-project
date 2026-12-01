package entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import entity.MeetupFeedback.Focus;
import entity.MeetupFeedback.MeetAgain;

/** Orders eligible introductions using the viewer's latest saved priority and each pair's latest answers. */
public final class MeetupRanking {
    private static final int HIGH_RATING = 4;
    private static final Comparator<MeetupSignal> BY_TIME = Comparator.comparing(MeetupSignal::getRatedAt)
            .thenComparing(MeetupSignal::getEventId).thenComparing(MeetupSignal::getPeerId);
    private final Map<String, MeetupSignal> given = new HashMap<>();
    private final Map<String, MeetupSignal> received = new HashMap<>();
    private Focus focus;

    public MeetupRanking(String actor, List<MeetupSignal> signals) {
        final List<MeetupSignal> chronological = new ArrayList<>(signals);
        chronological.sort(BY_TIME);
        for (MeetupSignal signal : chronological) {
            if (actor.equals(signal.getRaterId())) {
                given.put(signal.getPeerId(), signal);
                if (signal.getFocus() != null) {
                    focus = signal.getFocus();
                }
            }
            else if (actor.equals(signal.getPeerId())) {
                received.put(signal.getRaterId(), signal);
            }
        }
    }

    /**
     * Ranks by shared interests until a later round has a completed survey. The chosen focus then comes first.
     * @param own viewer's current profile signals
     * @param available previously unseen, eligible candidates
     * @param model the viewer's own learned card preferences
     * @param firstRound whether this is the first round for the account
     * @param limit maximum number of introductions
     * @return ordered candidate IDs
     */
    public List<String> rank(DiscoverySignals own, Map<String, DiscoverySignals> available, DiscoveryPreferences model,
            boolean firstRound, int limit) {
        final Map<String, Integer> scores = new HashMap<>();
        final Set<String> preferred = new HashSet<>();
        for (Map.Entry<String, DiscoverySignals> candidate : available.entrySet()) {
            final String peer = candidate.getKey();
            final DiscoverySignals signals = candidate.getValue();
            if (allowsIntroduction(peer)) {
                int score = own.sharedInterests(signals);
                if (!firstRound && focus != null) {
                    score = own.relevance(signals, model) + positiveBonus(given.get(peer));
                    if (own.matchesFocus(signals, focus)) {
                        preferred.add(peer);
                    }
                }
                scores.put(peer, score);
            }
        }
        final Comparator<String> order = Comparator.<String, Boolean>comparing(preferred::contains)
                .thenComparingInt(scores::get).reversed().thenComparing(Comparator.naturalOrder());
        return scores.keySet().stream().sorted(order).limit(limit).collect(Collectors.toUnmodifiableList());
    }

    /**
     * Checks the latest willingness in both directions, including after a deck has opened.
     * @param peer prospective buddy ID
     * @return whether both students still permit an introduction
     */
    public boolean allowsIntroduction(String peer) {
        return !declined(given.get(peer)) && !declined(received.get(peer));
    }

    /**
     * Indicates whether this round needs to load course enrollments.
     * @param firstRound whether the account is starting its first deck
     * @return whether the viewer selected course overlap for this round
     */
    public boolean usesCourses(boolean firstRound) {
        return !firstRound && focus == Focus.MAJOR_OR_COURSES;
    }

    private static boolean declined(MeetupSignal signal) {
        return signal != null && signal.getMeetAgain() == MeetAgain.NO;
    }

    private static int positiveBonus(MeetupSignal signal) {
        int result = 0;
        if (signal != null && signal.getScore() >= HIGH_RATING && signal.getMeetAgain() == MeetAgain.YES) {
            result = DiscoveryPreferences.SCALE;
        }
        return result;
    }

    /**
     * Finds the student's most recent explicit survey focus known at the scoring instant.
     * @param actor student whose suggestions are being ranked
     * @param signals structured answers involving the student
     * @param asOf inclusive cutoff
     * @return their selected focus, or null until the student supplies one
     */
    public static Focus latestFocus(String actor, List<MeetupSignal> signals, Instant asOf) {
        return signals.stream().filter(signal -> actor.equals(signal.getRaterId()) && signal.getFocus() != null)
                .filter(signal -> !signal.getRatedAt().isAfter(asOf)).max(BY_TIME)
                .map(MeetupSignal::getFocus).orElse(null);
    }
}
