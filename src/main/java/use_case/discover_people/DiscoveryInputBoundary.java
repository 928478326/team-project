package use_case.discover_people;

import java.util.List;

/** Entry-only discovery batch and feedback on its displayed cards. */
public interface DiscoveryInputBoundary {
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

    /**
     * Rechecks whether a reserved card can still be shown to its owner.
     * @param actor signed-in student
     * @param peer reserved buddy
     * @return whether the offer remains eligible
     */
    boolean canIntroduce(String actor, String peer);

    /**
     * Returns coarse explanations for an eligible offer from the current round.
     * @param actor signed-in student
     * @param peer reserved buddy
     * @return the still-applicable reason codes, empty for an unavailable offer
     */
    List<String> reasons(String actor, String peer);
}
