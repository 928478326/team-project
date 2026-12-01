package entity;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import entity.MeetupFeedback.Focus;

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
        this(categories, Set.of(), Set.of(), Set.of(), times, place);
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
        int result = preferences.score(categories, other.categories);
        if (WeeklyTimes.overlap(times, other.times)) {
            result += COMMON_FREE_TIME;
        }
        if (!place.isEmpty() && place.equalsIgnoreCase(other.place)) {
            result += DiscoveryPreferences.SCALE;
        }
        return result;
    }

    int sharedInterests(DiscoverySignals other) {
        return (int) interests.stream().filter(other.interests::contains).count();
    }

    boolean matchesFocus(DiscoverySignals other, Focus focus) {
        boolean shared = false;
        if (focus == Focus.INTERESTS) {
            shared = !Collections.disjoint(interests, other.interests);
        }
        else if (focus == Focus.AVAILABILITY) {
            shared = WeeklyTimes.overlap(times, other.times);
        }
        else if (focus == Focus.ACTIVITY_STYLE) {
            shared = !Collections.disjoint(formats, other.formats);
        }
        else if (focus == Focus.MAJOR_OR_COURSES) {
            shared = !Collections.disjoint(courses, other.courses);
        }
        return shared;
    }

    public Set<String> getCategories() {
        return categories;
    }
}
