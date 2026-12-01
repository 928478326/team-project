package interface_adapter.community;

import java.util.Objects;

import use_case.browse_events.BrowseEventsInputBoundary;
import use_case.browse_events.BrowseEventsInputData;
import use_case.browse_events.recommended.RecommendActivitiesInputBoundary;

/**
 * Routes the Community filter selection to the corresponding input boundary.
 *
 * <p><b>Owner: Track B (Community &amp; Calendar Lead)</b>
 */
public final class BrowseEventsController {

    /** Filter ID used by the Community view for personalized recommendations. */
    public static final String RECOMMENDED = "recommended";

    private final BrowseEventsInputBoundary interactor;
    private final RecommendActivitiesInputBoundary recommendations;

    public BrowseEventsController(BrowseEventsInputBoundary interactor,
            RecommendActivitiesInputBoundary recommendations) {
        this.recommendations = Objects.requireNonNull(recommendations);
        this.interactor = Objects.requireNonNull(interactor, "interactor must not be null");
    }

    /**
     * Triggers loading events for the selected community.
     *
     * @param currentUserId active user ID read by the View
     * @param communityId community ID or {@code "ALL"}
     */
    public void execute(String currentUserId, String communityId) {
        final BrowseEventsInputData request = new BrowseEventsInputData(currentUserId, communityId);
        if (RECOMMENDED.equalsIgnoreCase(request.getCommunityId())) {
            recommendations.execute(request.getCurrentUserId());
        }
        else {
            interactor.execute(request);
        }
    }
}
