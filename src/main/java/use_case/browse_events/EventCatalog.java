package use_case.browse_events;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import entity.Community;
import entity.Event;
import entity.User;
import use_case.browse_events.BrowseEventsOutputData.CommunityOption;
import use_case.browse_events.BrowseEventsOutputData.EventItem;

/** The common event and membership facts for one feed request, before any filtering or ordering policy. */
public final class EventCatalog {
    static final String UNKNOWN_CREATOR = "Unknown organizer";
    private final Map<String, String> communityNames = new LinkedHashMap<>();
    private final List<EventItem> rows = new ArrayList<>();

    public EventCatalog(EventCatalogGateway store, String actor, String communityFilter, Instant asOf) {
        for (Community community : store.findAllCommunities()) {
            communityNames.put(community.getCommunityId(), community.getName());
        }
        final Map<String, String> creators = new HashMap<>();
        for (Event event : store.findEventsByCommunity(communityFilter)) {
            final String creator = creators.computeIfAbsent(event.getCreatorId(),
                    id -> store.findUserById(id).map(User::getDisplayName).orElse(UNKNOWN_CREATOR));
            final String topic = event.getCommunityId();
            rows.add(new EventItem(event, communityNames.getOrDefault(topic, topic), creator,
                    store.countParticipants(event.getEventId()),
                    !actor.isEmpty() && store.hasUserJoined(actor, event.getEventId()), event.isOpenAt(asOf)));
        }
    }

    public List<EventItem> getEvents() {
        return List.copyOf(rows);
    }

    /**
     * Supplies the communities in directory display order.
     * @return filter and create-form options
     */
    public List<CommunityOption> getCommunities() {
        final List<CommunityOption> options = new ArrayList<>();
        communityNames.forEach((id, name) -> options.add(new CommunityOption(id, name)));
        return List.copyOf(options);
    }

    /**
     * Checks whether the event belongs to a listed community.
     * @param id community ID
     * @return whether the directory contains it
     */
    public boolean containsCommunity(String id) {
        return communityNames.containsKey(id);
    }
}
