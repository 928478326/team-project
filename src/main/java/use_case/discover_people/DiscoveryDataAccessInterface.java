package use_case.discover_people;

import java.time.Instant;
import java.util.List;

/** Claims a round and records one choice atomically across concurrent sessions. */
public interface DiscoveryDataAccessInterface {
    /**
     * Reserves a single batch for the current entry.
     * @param actor signed-in student ID
     * @param now entry or decision time
     * @param cutoff most recent eligible previous entry
     * @param limit maximum number of cards
     * @return newly reserved profile IDs
     */
    List<String> claim(String actor, Instant now, Instant cutoff, int limit);

    /**
     * Records a decision on a previously presented card.
     * @param actor signed-in student ID
     * @param peer other student ID
     * @param like true for a like and false for a pass
     * @param now entry or decision time
     */
    void choose(String actor, String peer, boolean like, Instant now);
}
