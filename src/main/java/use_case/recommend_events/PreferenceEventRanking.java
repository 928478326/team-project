package use_case.recommend_events;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToIntBiFunction;

import use_case.recommend_events.RecommendEventsOutputData.EventItem;

/** Orders by the student's saved preferences, then by start time and ID for equal scores. */
public final class PreferenceEventRanking implements EventRanking {
    private final Function<String, ToIntBiFunction<String, Instant>> preferences;

    public PreferenceEventRanking(Function<String, ToIntBiFunction<String, Instant>> preferences) {
        this.preferences = preferences;
    }

    @Override
    public List<EventItem> rank(String actor, Instant now, List<EventItem> candidates) {
        final var score = preferences.apply(actor);
        final List<EventItem> ranked = new ArrayList<>(candidates);
        ranked.sort(Comparator.comparingInt((EventItem item) -> {
            return score.applyAsInt(item.getCommunityId(), item.getStartsAt());
        }).reversed().thenComparing(EventItem::getStartsAt)
                .thenComparing(EventItem::getEventId));
        return ranked;
    }
}
