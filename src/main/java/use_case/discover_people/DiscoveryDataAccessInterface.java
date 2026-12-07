package use_case.discover_people;

import java.time.Instant;
import java.util.List;

/** Claims a round and records one choice atomically across concurrent sessions. */
public interface DiscoveryDataAccessInterface {
    /**
     * Lists eligible people in recommendation order without reserving any introductions.
     * @param actor signed-in student
     * @param now ranking instant
     * @return public summaries in descending match order
     */
    List<RecommendedPerson> recommendations(String actor, Instant now);

    /**
     * Reserves a single batch for the current entry.
     * @param actor signed-in student ID
     * @param now entry or decision time
     * @param limit maximum number of cards
     * @return newly reserved profile IDs
     */
    List<String> claim(String actor, Instant now, int limit);

    /**
     * Records a decision on a previously presented card.
     * @param actor signed-in student ID
     * @param peer other student ID
     * @param like true for a like and false for a pass
     * @param now entry or decision time
     */
    void choose(String actor, String peer, boolean like, Instant now);
}
