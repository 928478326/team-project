package use_case.browse_events;

import java.util.Objects;

/**
 * Immutable input data for browsing community events.
 */
public final class BrowseEventsInputData {

    /** Filter constant indicating all communities should be included. */
    public static final String ALL_COMMUNITIES = "ALL";

    /** Filter for personalized, joinable activities. */
    public static final String RECOMMENDED = "recommended";

    private final String currentUserId;
    private final String communityId;

    public BrowseEventsInputData(String currentUserId, String communityId) {
        this.currentUserId = Objects.toString(currentUserId, "").trim();
        if (communityId == null || communityId.isBlank()) {
            this.communityId = ALL_COMMUNITIES;
        }
        else {
            this.communityId = communityId.trim();
        }
    }

    public String getCurrentUserId() {
        return currentUserId;
    }

    public String getCommunityId() {
        return communityId;
    }
}
