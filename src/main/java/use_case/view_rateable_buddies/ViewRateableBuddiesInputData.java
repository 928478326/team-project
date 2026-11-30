package use_case.view_rateable_buddies;

import java.util.Objects;

/**
 * Immutable input data for viewing rateable buddies.
 */
public final class ViewRateableBuddiesInputData {

    private final String userId;

    public ViewRateableBuddiesInputData(String userId) {
        this.userId = Objects.toString(userId, "").trim();
    }

    public String getUserId() {
        return userId;
    }
}
