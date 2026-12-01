package entity;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import entity.MeetupFeedback.Focus;
import entity.MeetupFeedback.MeetAgain;

/** Selects explicit, directional meetup answers for consent, compatibility and survey focus. */
public final class MeetupRanking {
    private static final int HIGH_RATING = 4;
    private static final Comparator<MeetupSignal> BY_TIME = Comparator.comparing(MeetupSignal::getRatedAt)
            .thenComparing(MeetupSignal::getEventId).thenComparing(MeetupSignal::getPeerId);
    private final Map<String, MeetupSignal> given = new HashMap<>();
    private final Map<String, MeetupSignal> received = new HashMap<>();

    private final Instant asOf;

    public MeetupRanking(String actor, List<MeetupSignal> signals, Instant asOf) {
        this.asOf = asOf;
        final List<MeetupSignal> chronological = signals.stream().filter(signal -> {
            return signal.getFocus() != null && signal.getMeetAgain() != MeetAgain.UNANSWERED
                    && (!signal.getRatedAt().isAfter(asOf) || signal.getMeetAgain() == MeetAgain.NO);
        }).sorted(BY_TIME).collect(Collectors.toList());
        for (MeetupSignal signal : chronological) {
            if (actor.equals(signal.getRaterId())) {
                given.put(signal.getPeerId(), signal);
            }
            else if (actor.equals(signal.getPeerId())) {
                received.put(signal.getRaterId(), signal);
            }
        }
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
     * Reads only the viewer's most recent feedback about this specific buddy.
     * @param peer candidate ID
     * @return strength of a four- or five-star affirmative answer, with the shared 30-day half-life
     */
    public double positiveExperience(String peer) {
        final MeetupSignal own = given.get(peer);
        double strength = 0;
        if (own != null && own.getScore() >= HIGH_RATING && own.getMeetAgain() == MeetAgain.YES) {
            strength = TopicAffinity.decay(own.getRatedAt(), asOf, TopicAffinity.STRONG_HALF_LIFE_DAYS);
        }
        return strength;
    }

    private static boolean declined(MeetupSignal signal) {
        return signal != null && signal.getMeetAgain() == MeetAgain.NO;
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
