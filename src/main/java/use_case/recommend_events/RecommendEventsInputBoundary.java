package use_case.recommend_events;

/** Requests joinable activities for one signed-in student. */
public interface RecommendEventsInputBoundary {
    /**
     * Loads this account’s recommended activities.
     * @param actor signed-in account
     */
    void execute(String actor);
}
