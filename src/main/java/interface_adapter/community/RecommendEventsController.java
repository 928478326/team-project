package interface_adapter.community;

import use_case.recommend_events.RecommendEventsInputBoundary;

/** Requests recommendations for the account displayed in Community. */
public final class RecommendEventsController {
    private final RecommendEventsInputBoundary recommendations;

    public RecommendEventsController(RecommendEventsInputBoundary recommendations) {
        this.recommendations = recommendations;
    }

    /**
     * Requests recommendations for the active student.
     * @param actor signed-in account
     */
    public void execute(String actor) {
        recommendations.execute(actor);
    }
}
