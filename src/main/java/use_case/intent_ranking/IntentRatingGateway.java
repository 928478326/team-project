package use_case.intent_ranking;

import java.util.List;
import java.util.Map;

/** Rates anonymized shortlist slots using only the submitted intent and public descriptions. */
@FunctionalInterface
public interface IntentRatingGateway {
    /**
     * Scores slots that have textual evidence for a judgment.
     * @param surface kind of recommendation
     * @param intent user's current goal
     * @param descriptions slot-indexed candidate text
     * @return evidence-backed ratings, empty when unavailable
     */
    Map<Integer, Rating> rate(TwoStageRanking.Surface surface, String intent, List<String> descriptions);

    /** A semantic judgment supported by a short quotation from the candidate. */
    final class Rating {
        private final int value;
        private final String reason;

        public Rating(int value, String reason) {
            if (value < 1 || value > TwoStageRanking.MAX_RATING || reason.isBlank()) {
                throw new IllegalArgumentException("Invalid intent rating.");
            }
            this.value = value;
            this.reason = reason;
        }

        public int getValue() {
            return value;
        }

        public String getReason() {
            return reason;
        }
    }
}
