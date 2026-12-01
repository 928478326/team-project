package use_case.recommend_events;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import entity.Community;
import entity.Event;
import entity.User;
import use_case.recommend_events.RecommendEventsOutputData.EventItem;

/** Selects joinable activities and delivers them in personalized order. */
public final class RecommendEventsInteractor implements RecommendEventsInputBoundary {
    private final RecommendEventsDataAccessInterface data;
    private final EventRanking ranking;
    private final ActivityPreferencesGateway preferences;
    private final RecommendEventsOutputBoundary output;
    private final Clock clock;

    public RecommendEventsInteractor(RecommendEventsDataAccessInterface data, EventRanking ranking,
            ActivityPreferencesGateway preferences, RecommendEventsOutputBoundary output, Clock clock) {
        this.data = data;
        this.ranking = ranking;
        this.preferences = preferences;
        this.output = output;
        this.clock = clock;
    }

    @Override
    public void execute(String actor) {
        if (actor == null || actor.isBlank()) {
            output.fail("Sign in to see recommended activities.");
        }
        else {
            try {
                final Instant now = clock.instant();
                final Map<String, String> communities = new LinkedHashMap<>();
                for (Community community : data.findAllCommunities()) {
                    communities.put(community.getCommunityId(), community.getName());
                }
                final List<EventItem> eligible = candidates(actor, now, communities);
                output.present(new RecommendEventsOutputData(actor, ranking.rank(actor, now, eligible), communities));
            }
            catch (IllegalStateException unavailable) {
                output.fail("Could not load recommended activities. Please try again.");
            }
        }
    }

    private List<EventItem> candidates(String actor, Instant now, Map<String, String> communities) {
        final List<EventItem> eligible = new ArrayList<>();
        final ActivityPreferences profile = preferences.read(actor, now);
        final Map<String, String> organizers = new HashMap<>();
        for (Event event : data.findEventsByCommunity("ALL")) {
            final String name = communities.get(event.getCommunityId());
            if (name != null && event.isOpenAt(now) && !data.hasUserJoined(actor, event.getEventId())) {
                final int count = data.countParticipants(event.getEventId());
                if (event.hasRemainingSeat(count)) {
                    final String organizer = organizers.computeIfAbsent(event.getCreatorId(),
                            id -> data.findUserById(id).map(User::getDisplayName).orElse("Unknown organizer"));
                    eligible.add(new EventItem(event, name, organizer, count,
                            profile.match(event.getCommunityId(), event.getStartsAt()), false));
                }
            }
        }
        return eligible;
    }
}
