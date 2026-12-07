package use_case.discover_people;

import java.util.List;

/** Entry-only discovery batch and feedback on its displayed cards. */
public interface DiscoveryInputBoundary {
    /**
     * Browses the full ranked pool of eligible students.
     * @param actor signed-in student
     * @return public summaries in recommendation order
     */
    List<RecommendedPerson> recommendations(String actor);

    /**
     * Opens the account's next eligible set of introductions.
     * @param actor signed-in student ID
     * @return eligible profile IDs in display order
     */
    List<String> enter(String actor);

    /**
     * Records a like or pass.
     * @param actor signed-in student ID
     * @param peer other student ID
     * @param like true for a like and false for a pass
     */
    void decide(String actor, String peer, boolean like);
}
