package entity;

import java.util.List;

/** A single scored candidate and the coarse evidence that can accompany the reservation. */
public final class DiscoveryMatch {
    /** Coarse reason codes in presentation order. */
    public enum Reason {
        SHARED_INTERESTS, SHARED_COURSE, SHARED_FORMAT, OVERLAPPING_TIME, POSITIVE_MEETUP
    }

    private final int score;
    private final List<String> reasons;

    DiscoveryMatch(int score, List<String> reasons) {
        this.score = score;
        this.reasons = reasons;
    }

    public int getScore() {
        return score;
    }

    public List<String> getReasons() {
        return reasons;
    }
}
