package use_case.recommend_events;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import use_case.recommend_events.ActivityPreferences.Match;
import use_case.recommend_events.RecommendEventsOutputData.EventItem;

/** Orders by shared recommendation score, learned category preference and stable event ID. */
public final class PreferenceEventRanking implements EventRanking {
    private static final Comparator<RankedActivity> ORDER = Comparator.comparingDouble(RankedActivity::getPoints)
            .reversed().thenComparing(Comparator.comparingInt((RankedActivity row) -> {
                return row.getMatch().getLearnedPreference();
            }).reversed())
            .thenComparing(row -> row.getEvent().getEventId());
    private final ActivityPreferencesGateway preferences;
    private final ActivityRanking scoring;

    public PreferenceEventRanking(ActivityPreferencesGateway preferences, ActivityRanking scoring) {
        this.preferences = preferences;
        this.scoring = scoring;
    }

    @Override
    public List<RankedActivity> rank(String actor, Instant now, List<EventItem> candidates) {
        final ActivityPreferences profile = preferences.read(actor, now);
        final Map<EventItem, Match> eligible = new HashMap<>();
        for (EventItem item : candidates) {
            eligible.put(item, profile.match(item.getCommunityId(), item.getStartsAt()));
        }
        final List<RankedActivity> ranked = new ArrayList<>(scoring.rank(actor, eligible));
        ranked.sort(ORDER);
        return ranked;
    }
}
