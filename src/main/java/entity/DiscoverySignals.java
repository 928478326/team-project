package entity;

import java.util.Set;

/** Explicit categories and private meeting constraints used for a pairwise comparison. */
public final class DiscoverySignals {
    private static final int COMMON_FREE_TIME = 3 * DiscoveryPreferences.SCALE;
    private final Set<String> categories;
    private final String times;
    private final String place;

    public DiscoverySignals(Set<String> categories, String times, String place) {
        this.categories = Set.copyOf(categories);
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

    public Set<String> getCategories() {
        return categories;
    }
}
