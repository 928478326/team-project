package use_case.browse_events;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import entity.Event;
import use_case.browse_events.BrowseEventsOutputData.EventItem;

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
    public static final String UNKNOWN_CREATOR = EventCatalog.UNKNOWN_CREATOR;

    private static final Comparator<EventItem> EVENT_ORDER =
            Comparator.comparing(EventItem::getStartsAt).thenComparing(EventItem::getEventId);

    private final BrowseEventsDataAccessInterface dataAccess;
    private final BrowseEventsOutputBoundary outputBoundary;
    private final Clock clock;

    public BrowseEventsInteractor(
            BrowseEventsDataAccessInterface dataAccess,
            BrowseEventsOutputBoundary outputBoundary,
            Clock clock) {
        this.dataAccess = Objects.requireNonNull(dataAccess, "dataAccess must not be null");
        this.outputBoundary =
                Objects.requireNonNull(outputBoundary, "outputBoundary must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public void execute(BrowseEventsInputData inputData) {
        final String communityFilter = normalizeFilter(inputData.getCommunityId());
        try {
            if (isAll(communityFilter) || dataAccess.communityExists(communityFilter)) {
                final EventCatalog catalog = new EventCatalog(dataAccess, inputData.getCurrentUserId(),
                        communityFilter, clock.instant());
                final List<EventItem> items = new ArrayList<>(catalog.getEvents());
                items.sort(EVENT_ORDER);
                outputBoundary.prepareSuccessView(new BrowseEventsOutputData(communityFilter, items,
                        catalog.getCommunities()));
            }
            else {
                outputBoundary.prepareFailView("Unknown community: " + inputData.getCommunityId());
            }
        }
        catch (IllegalStateException ex) {
            outputBoundary.prepareFailView("Could not load events. Please try again.");
        }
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
