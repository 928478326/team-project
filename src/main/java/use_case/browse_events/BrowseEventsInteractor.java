package use_case.browse_events;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import entity.Community;
import entity.Event;
import entity.User;

/**
 * Interactor for browsing events within a community (or across all communities).
 *
 * <p>Events are listed by start time (earliest first, ties broken by event ID). Each row says
 * how many people have joined, whether the current user is one of them, and whether the event
 * is still open for joining.
 *
 * <p><b>Owner: Track B (Community &amp; Calendar Lead)</b>
 */
public final class BrowseEventsInteractor implements BrowseEventsInputBoundary {

    /** Shown when an event's creator account can no longer be found. */
    public static final String UNKNOWN_CREATOR = "Unknown organizer";

    private static final Comparator<Event> EVENT_ORDER =
            Comparator.comparing(Event::getStartsAt).thenComparing(Event::getEventId);

    private final BrowseEventsDataAccessInterface dataAccess;
    private final BrowseEventsOutputBoundary outputBoundary;
    private final Clock clock;
    private final ActivityPreferencesGateway preferences;

    public BrowseEventsInteractor(
            BrowseEventsDataAccessInterface dataAccess,
            BrowseEventsOutputBoundary outputBoundary,
            Clock clock) {
        this(dataAccess, outputBoundary, clock, (actor, asOf) -> new ActivityPreferences(Set.of(), "", null));
    }

    public BrowseEventsInteractor(BrowseEventsDataAccessInterface dataAccess, BrowseEventsOutputBoundary outputBoundary,
            Clock clock, ActivityPreferencesGateway preferences) {
        this.preferences = preferences;
        this.dataAccess = Objects.requireNonNull(dataAccess, "dataAccess must not be null");
        this.outputBoundary =
                Objects.requireNonNull(outputBoundary, "outputBoundary must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public void execute(BrowseEventsInputData inputData) {
        final String communityFilter = normalizeFilter(inputData.getCommunityId());
        try {
            final String actor = inputData.getCurrentUserId();
            final boolean recommended = BrowseEventsInputData.RECOMMENDED.equals(communityFilter);
            if (recommended && actor.isEmpty()) {
                outputBoundary.prepareFailView("Sign in to see recommended activities.");
            }
            else if (isAll(communityFilter) || recommended || dataAccess.communityExists(communityFilter)) {
                final List<Community> communities = dataAccess.findAllCommunities();
                final Instant now = clock.instant();
                String query = communityFilter;
                if (recommended) {
                    query = BrowseEventsInputData.ALL_COMMUNITIES;
                }
                final List<BrowseEventsOutputData.EventItem> items = loadItems(actor, query, namesById(communities),
                        now, recommended);
                if (recommended) {
                    final ActivityPreferences profile = preferences.read(actor, now);
                    final Map<String, ActivityPreferences.Match> matches = new HashMap<>();
                    items.forEach(item -> {
                        matches.put(item.getEventId(), profile.match(item.getCommunityId(), item.getStartsAt()));
                    });
                    outputBoundary.prepareSuccessView(new BrowseEventsOutputData(communityFilter, items,
                            toOptions(communities), actor, matches));
                }
                else {
                    outputBoundary.prepareSuccessView(new BrowseEventsOutputData(communityFilter, items,
                            toOptions(communities)));
                }
            }
            else {
                outputBoundary.prepareFailView("Unknown community: " + inputData.getCommunityId());
            }
        }
        catch (IllegalStateException ex) {
            outputBoundary.prepareFailView("Could not load events. Please try again.");
        }
    }

    private List<BrowseEventsOutputData.EventItem> loadItems(
            String currentUserId, String query, Map<String, String> communityNames, Instant now, boolean recommended) {
        final List<Event> events = new ArrayList<>(dataAccess.findEventsByCommunity(query));
        events.sort(EVENT_ORDER);

        final Map<String, String> creatorNames = new HashMap<>();
        final List<BrowseEventsOutputData.EventItem> items = new ArrayList<>();
        for (Event event : events) {
            final String creatorName =
                    creatorNames.computeIfAbsent(event.getCreatorId(), this::creatorDisplayName);
            items.add(new BrowseEventsOutputData.EventItem(
                    event, communityNames.getOrDefault(event.getCommunityId(), event.getCommunityId()), creatorName,
                    dataAccess.countParticipants(event.getEventId()),
                    !currentUserId.isEmpty() && dataAccess.hasUserJoined(currentUserId, event.getEventId()),
                    event.isOpenAt(now)));
        }
        if (recommended) {
            items.removeIf(item -> {
                return !communityNames.containsKey(item.getCommunityId()) || !item.isOpenForJoin()
                        || item.isJoinedByCurrentUser() || item.getJoinedCount() >= item.getCapacity();
            });
        }
        return items;
    }

    private static Map<String, String> namesById(List<Community> communities) {
        final Map<String, String> names = new HashMap<>();
        for (Community community : communities) {
            names.put(community.getCommunityId(), community.getName());
        }
        return names;
    }

    private static List<BrowseEventsOutputData.CommunityOption> toOptions(List<Community> communities) {
        final List<BrowseEventsOutputData.CommunityOption> options = new ArrayList<>();
        for (Community community : communities) {
            options.add(new BrowseEventsOutputData.CommunityOption(community.getCommunityId(), community.getName()));
        }
        return options;
    }

    private String creatorDisplayName(String creatorId) {
        return dataAccess.findUserById(creatorId).map(User::getDisplayName).orElse(UNKNOWN_CREATOR);
    }

    /**
     * Turns the requested filter into either {@link BrowseEventsInputData#ALL_COMMUNITIES} or a
     * lowercase community ID, matching how {@link Event} stores community IDs.
     *
     * @param communityId requested community ID
     * @return the normalized filter
     */
    private static String normalizeFilter(String communityId) {
        final String filter;
        if (isAll(communityId)) {
            filter = BrowseEventsInputData.ALL_COMMUNITIES;
        }
        else {
            filter = communityId.trim().toLowerCase(Locale.ROOT);
        }
        return filter;
    }

    private static boolean isAll(String communityId) {
        return BrowseEventsInputData.ALL_COMMUNITIES.equalsIgnoreCase(communityId.trim());
    }
}
