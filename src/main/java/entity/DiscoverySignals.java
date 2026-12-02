package entity;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import entity.DiscoveryMatch.Reason;

/** Explicit categories and private meeting constraints used for a pairwise comparison. */
public final class DiscoverySignals {
    private final Set<String> interests;
    private final Set<String> formats;
    private final Set<String> courses;
    private final String times;

    public DiscoverySignals(Set<String> interests, Set<String> formats, Set<String> courses, String times) {
        this.interests = Set.copyOf(interests);
        this.formats = Set.copyOf(formats);
        this.courses = Set.copyOf(courses);
        this.times = times;
    }

    int interestPoints(DiscoverySignals other) {
        return (int) interests.stream().filter(other.interests::contains).count() * MeetupHistory.INTEREST_POINTS;
    }

    /**
     * Scores an eligible peer using this viewer's own feedback and verified common ground.
     * @param peer candidate account ID
     * @param other candidate signals
     * @param history viewer's latest actual meetup answers
     * @return ranked evidence for this card
     */
    public DiscoveryMatch assess(String peer, DiscoverySignals other, MeetupHistory history) {
        final Set<Reason> facts = evidence(peer, other, history);
        final int base = interestPoints(other);
        return new DiscoveryMatch(base + history.bonus(facts), history.orderedReasons(facts));
    }

    /**
     * Rechecks displayable facts from the two profiles and the viewer's own experience.
     * @param peer candidate account ID
     * @param other current candidate signals
     * @param history current viewer history
     * @return coarse nonprivate facts in presentation order
     */
    public List<String> reasons(String peer, DiscoverySignals other, MeetupHistory history) {
        return history.orderedReasons(evidence(peer, other, history));
    }

    private Set<Reason> evidence(String peer, DiscoverySignals other, MeetupHistory history) {
        final Set<Reason> facts = EnumSet.noneOf(Reason.class);
        if (!Collections.disjoint(interests, other.interests)) {
            facts.add(Reason.SHARED_INTERESTS);
        }
        if (!Collections.disjoint(courses, other.courses)) {
            facts.add(Reason.SHARED_COURSE);
        }
        if (!Collections.disjoint(formats, other.formats)) {
            facts.add(Reason.SHARED_FORMAT);
        }
        if (WeeklyTimes.overlap(times, other.times)) {
            facts.add(Reason.OVERLAPPING_TIME);
        }
        if (history.positive(peer)) {
            facts.add(Reason.POSITIVE_MEETUP);
        }
        return facts;
    }
}
