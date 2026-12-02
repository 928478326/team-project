package entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;

import entity.DiscoveryMatch.Reason;
import entity.MeetupFeedback.Focus;
import entity.MeetupFeedback.MeetAgain;

/** A private, directional view of one student's actual meetups for the current round. */
public final class MeetupHistory {
    static final int INTEREST_POINTS = 100;
    public static final int DEFAULT_FOCUS_BONUS = 2 * INTEREST_POINTS;
    private static final int MAX_FOCUS_BONUS = 3 * INTEREST_POINTS;
    private static final int POSITIVE_BONUS = 2 * INTEREST_POINTS;
    private static final int HIGH_STARS = 4;
    private static final BinaryOperator<MeetupSignal> LATEST = BinaryOperator.maxBy(
            Comparator.nullsFirst(Comparator.comparing(MeetupSignal::getRatedAt).thenComparing(MeetupSignal::getEventId)
                    .thenComparing(MeetupSignal::getPeerId)));
    private static final Map<Focus, Reason> PRIORITIES = Map.of(Focus.INTERESTS, Reason.SHARED_INTERESTS,
            Focus.MAJOR_OR_COURSES, Reason.SHARED_COURSE, Focus.ACTIVITY_STYLE, Reason.SHARED_FORMAT,
            Focus.AVAILABILITY, Reason.OVERLAPPING_TIME);

    private final Map<String, MeetupSignal> outgoing = new HashMap<>();
    private final Map<String, MeetupSignal> incoming = new HashMap<>();
    private final Reason priority;
    private final int focusBonus;

    public MeetupHistory(String actor, List<MeetupSignal> signals, int focusBonus) {
        this.focusBonus = Math.max(0, Math.min(MAX_FOCUS_BONUS, focusBonus));
        MeetupSignal latestFocus = null;
        for (MeetupSignal signal : signals) {
            if (actor.equals(signal.getRaterId())) {
                outgoing.merge(signal.getPeerId(), signal, LATEST);
                if (signal.getFocus() != null) {
                    latestFocus = LATEST.apply(latestFocus, signal);
                }
            }
            else if (actor.equals(signal.getPeerId())) {
                incoming.merge(signal.getRaterId(), signal, LATEST);
            }
        }
        Reason selected = null;
        if (latestFocus != null) {
            selected = PRIORITIES.get(latestFocus.getFocus());
        }
        this.priority = selected;
    }

    /**
     * Checks the most recent actual meetup in each direction for an explicit refusal.
     * @param peer prospective buddy
     * @return whether this pair is excluded
     */
    public boolean excludes(String peer) {
        return declined(outgoing.get(peer)) || declined(incoming.get(peer));
    }

    private static boolean declined(MeetupSignal latest) {
        return latest != null && latest.getMeetAgain() == MeetAgain.NO;
    }

    boolean positive(String peer) {
        final MeetupSignal latest = outgoing.get(peer);
        return latest != null && latest.getMeetAgain() == MeetAgain.YES && latest.getScore() >= HIGH_STARS;
    }

    List<String> orderedReasons(Set<Reason> facts) {
        final List<Reason> ordered = new ArrayList<>(facts);
        if (focusBonus > 0 && ordered.remove(priority)) {
            ordered.add(0, priority);
        }
        return ordered.stream().map(Reason::name).collect(Collectors.toUnmodifiableList());
    }

    int bonus(Set<Reason> facts) {
        int result = 0;
        if (facts.contains(priority)) {
            result += focusBonus;
        }
        if (facts.contains(Reason.POSITIVE_MEETUP)) {
            result += POSITIVE_BONUS;
        }
        return result;
    }
}
