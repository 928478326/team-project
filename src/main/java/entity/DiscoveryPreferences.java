package entity;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Per-account online preference model over explicit activity categories. */
public final class DiscoveryPreferences {
    /** Fixed-point units used by both event and buddy ranking. */
    public static final int SCALE = 100;
    private static final int EXPLICIT_WEIGHT = 3 * SCALE;
    private static final int MAX_WEIGHT = 8 * SCALE;
    private static final double LEARNING_RATE = 2.0;
    private final Map<String, Integer> weights;

    public DiscoveryPreferences(Map<String, Integer> weights) {
        this.weights = new HashMap<>(weights);
    }

    /**
     * Learns from the categories shown on one card at decision time.
     * @param categories categories on the displayed profile
     * @param like true for a like and false for a pass
     * @return updated category weights
     */
    public Map<String, Integer> learn(Set<String> categories, boolean like) {
        double label = 0;
        if (like) {
            label = 1;
        }
        // One online logistic-regression step over the categories present on the offered card.
        final double norm = Math.sqrt(Math.max(1, categories.size()));
        final double logit = score(Set.of(), categories) / (SCALE * norm);
        final double predicted = 1.0 / (1.0 + Math.exp(-logit));
        final int delta = (int) Math.round(SCALE * LEARNING_RATE * (label - predicted) / norm);
        for (String category : categories) {
            final int updated = weights.getOrDefault(category, 0) + delta;
            weights.put(category, Math.max(-MAX_WEIGHT, Math.min(MAX_WEIGHT, updated)));
        }
        return Map.copyOf(weights);
    }

    /**
     * Measures how much of the viewer's declared preference set a candidate covers.
     * Earlier card decisions change the relative weight of each declared preference.
     * @param own viewer's current declared categories on one dimension
     * @param other candidate categories on that dimension
     * @return fraction covered, or zero when the viewer supplied no preferences
     */
    public double coverage(Set<String> own, Set<String> other) {
        int total = 0;
        int matched = 0;
        for (String tag : own) {
            final int weight = Math.max(1, EXPLICIT_WEIGHT + weights.getOrDefault(tag, 0));
            total += weight;
            if (other.contains(tag)) {
                matched += weight;
            }
        }
        return (double) matched / Math.max(1, total);
    }

    /**
     * Scores explicit common ground plus accumulated positive and negative evidence.
     * @param explicit stated categories of interest
     * @param candidate candidate categories
     * @return candidate relevance score
     */
    public int score(Set<String> explicit, Set<String> candidate) {
        int total = 0;
        for (String category : candidate) {
            if (explicit.contains(category)) {
                total += EXPLICIT_WEIGHT;
            }
            total += weights.getOrDefault(category, 0);
        }
        return total;
    }
}
