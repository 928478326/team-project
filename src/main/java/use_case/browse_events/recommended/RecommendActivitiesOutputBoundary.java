package use_case.browse_events.recommended;

import java.util.List;

import use_case.browse_events.BrowseEventsOutputData.CommunityOption;

/** Receives recommendations in their final order or an error for the current request. */
public interface RecommendActivitiesOutputBoundary {
    /**
     * Displays the ranked feed.
     * @param actor owner of the recommendations
     * @param activities ordered events and explanation facts
     * @param communities available directory filters
     */
    void present(String actor, List<RankedActivity> activities, List<CommunityOption> communities);

    /**
     * Clears a failed delivery.
     * @param message user-facing error
     */
    void prepareFailView(String message);
}
