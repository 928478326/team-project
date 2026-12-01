package use_case.browse_events.recommended;

/** Requests the joinable activity recommendations for one signed-in student. */
@FunctionalInterface
public interface RecommendActivitiesInputBoundary {
    /**
     * Loads the student's personalized activity feed.
     * @param actor signed-in student ID
     */
    void execute(String actor);
}
