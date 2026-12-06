package use_case.recommendation_history;

/** Accepts explicit, active visits from an input adapter that has qualified dwell time. */
public interface QualifiedViewInputBoundary {
    /**
     * Captures a qualified visit to the selected event.
     * @param actor signed-in student
     * @param eventId selected event
     * @param communityId owning community
     * @return idempotent write command carrying the original qualification time
     */
    Runnable eventVisit(String actor, String eventId, String communityId);

    /**
     * Captures a qualified visit to the selected community.
     * @param actor signed-in student
     * @param communityId selected community
     * @return idempotent write command carrying the original qualification time
     */
    Runnable communityVisit(String actor, String communityId);
}
