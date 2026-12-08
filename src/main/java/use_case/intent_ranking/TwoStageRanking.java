package use_case.intent_ranking;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import use_case.intent_ranking.IntentRatingGateway.Rating;

/** Blends grounded semantic ratings into the first twelve items of an already eligible, rule-sorted list. */
public final class TwoStageRanking {
    public static final int MAX_RATING = 5;
    private static final int SHORTLIST = 12;
    private static final double SEMANTIC_WEIGHT = 0.5;
    private final IntentRatingGateway gateway;

    public TwoStageRanking(IntentRatingGateway gateway) {
        this.gateway = gateway;
    }

    /** Rule score ceilings for each independent ranking. */
    public enum Surface {
        EVENT(70), COMMUNITY(50), PEOPLE(100);

        private final double ceiling;

        Surface(double ceiling) {
            this.ceiling = ceiling;
        }

        double blend(double rule, int rating) {
            final double semantic = ceiling * (rating - 1) / (MAX_RATING - 1);
            return (1 - SEMANTIC_WEIGHT) * rule + SEMANTIC_WEIGHT * semantic;
        }
    }

    /**
     * Reranks the shortlist, retaining local scores for abstentions and local order for ties and the tail.
     * @param <T> local row type
     * @param surface independent ranking
     * @param intent submitted session intent
     * @param local candidates from the eligibility and rule-scoring stage
     * @return refined order, or empty to keep the already delivered local result
     */
    public <T> Optional<List<IntentOption<T>>> refine(Surface surface, String intent, List<IntentOption<T>> local) {
        final int count = Math.min(SHORTLIST, local.size());
        final var texts = local.subList(0, count).stream().map(IntentOption::getEvidence)
                .collect(Collectors.toUnmodifiableList());
        Optional<List<IntentOption<T>>> result = Optional.empty();
        if (!intent.isBlank() && texts.stream().anyMatch(text -> !text.isBlank())) {
            final var ratings = gateway.rate(surface, intent, texts);
            if (!ratings.isEmpty()) {
                result = Optional.of(blend(surface, local, count, ratings));
            }
        }
        return result;
    }

    private static <T> List<IntentOption<T>> blend(Surface surface, List<IntentOption<T>> local, int count,
            Map<Integer, Rating> ratings) {
        final List<IntentOption<T>> ordered = new ArrayList<>(local);
        for (int slot = 0; slot < count; slot++) {
            final IntentOption<T> option = local.get(slot);
            final Rating rating = ratings.get(slot);
            if (rating != null && !option.getEvidence().isBlank()) {
                final double points = surface.blend(option.getPoints(), rating.getValue());
                ordered.set(slot, option.rated(points, rating.getReason()));
            }
        }
        ordered.subList(0, count).sort(Comparator.comparingDouble(IntentOption<T>::getPoints).reversed());
        return List.copyOf(ordered);
    }
}
