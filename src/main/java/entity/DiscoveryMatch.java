package entity;

import java.util.List;
import java.util.Set;

/** A single scored candidate and the coarse evidence that can accompany the reservation. */
public final class DiscoveryMatch {
    /** Coarse reason codes in presentation order. */
    public enum Reason {
        SHARED_INTERESTS, SHARED_COURSE, SHARED_FORMAT, OVERLAPPING_TIME, POSITIVE_MEETUP
    }

    private final int score;
    private final Set<String> categories;
    private final List<String> reasons;

    DiscoveryMatch(int score, Set<String> categories, List<String> reasons) {
        this.score = score;
        this.categories = categories;
        this.reasons = reasons;
    }

    public int getScore() {
        return score;
    }

    public Set<String> getCategories() {
        return categories;
    }

    public List<String> getReasons() {
        return reasons;
    }
}
