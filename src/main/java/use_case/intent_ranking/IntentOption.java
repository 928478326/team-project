package use_case.intent_ranking;

/**
 * An eligible rule-ranked item and the public text available for matching.
 * @param <T> local item type
 */
public final class IntentOption<T> {
    private static final int TEXT_LIMIT = 800;
    private final T item;
    private final double points;
    private final String evidence;
    private final String reason;

    public IntentOption(T item, double points, String evidence) {
        this(item, points, evidence.strip(), "");
    }

    private IntentOption(T item, double points, String evidence, String reason) {
        this.item = item;
        this.points = points;
        this.evidence = evidence.substring(0, Math.min(evidence.length(), TEXT_LIMIT));
        this.reason = reason;
    }

    IntentOption<T> rated(double score, String explanation) {
        return new IntentOption<>(item, score, evidence, explanation);
    }

    public T getItem() {
        return item;
    }

    public double getPoints() {
        return points;
    }

    public String getEvidence() {
        return evidence;
    }

    public String getReason() {
        return reason;
    }
}
