package entity;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import entity.DiscoveryMatch.Reason;

/** Explicit categories and private meeting constraints used for a pairwise comparison. */
public final class DiscoverySignals {
    private static final int COMMON_FREE_TIME = 3 * DiscoveryPreferences.SCALE;
    private final Set<String> categories;
    private final Set<String> interests;
    private final Set<String> formats;
    private final Set<String> courses;
    private final String times;
    private final String place;

    public DiscoverySignals(Set<String> categories, String times, String place) {
        this(Set.of(), categories, Set.of(), Set.of(), times, place);
    }

    public DiscoverySignals(Set<String> interests, Set<String> goals, Set<String> formats, Set<String> courses,
            String times, String place) {
        final Set<String> combined = new HashSet<>(interests);
        combined.addAll(goals);
        combined.addAll(formats);
        this.categories = Set.copyOf(combined);
        this.interests = Set.copyOf(interests);
        this.formats = Set.copyOf(formats);
        this.courses = Set.copyOf(courses);
        this.times = times;
        this.place = place;
    }

    /**
     * Combines learned category affinity with shared availability and preferred location.
     * @param other candidate signals
     * @param preferences viewer's private learned weights
     * @return relative relevance of the candidate
     */
    public int relevance(DiscoverySignals other, DiscoveryPreferences preferences) {
        return relevance(other, preferences, WeeklyTimes.overlap(times, other.times));
    }

    private int relevance(DiscoverySignals other, DiscoveryPreferences preferences, boolean sharedTime) {
        int result = preferences.score(categories, other.categories);
        if (sharedTime) {
            result += COMMON_FREE_TIME;
        }
        if (!place.isEmpty() && place.equalsIgnoreCase(other.place)) {
            result += DiscoveryPreferences.SCALE;
        }
        return result;
    }

    /**
     * Scores an eligible peer using this viewer's own feedback and verified common ground.
     * @param peer candidate account ID
     * @param other candidate signals
     * @param preferences viewer's private learned category weights
     * @param history viewer's latest actual meetup answers
     * @return ranked evidence for this card
     */
    public DiscoveryMatch assess(String peer, DiscoverySignals other, DiscoveryPreferences preferences,
            MeetupHistory history) {
        final Set<Reason> facts = evidence(peer, other, history);
        final int base = relevance(other, preferences, facts.contains(Reason.OVERLAPPING_TIME));
        return new DiscoveryMatch(base + history.bonus(facts), other.getCategories(), history.orderedReasons(facts));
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

    public Set<String> getCategories() {
        return categories;
    }
}
