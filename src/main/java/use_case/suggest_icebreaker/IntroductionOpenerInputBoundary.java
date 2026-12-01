package use_case.suggest_icebreaker;

/** Suggests an opener for an active offer. */
public interface IntroductionOpenerInputBoundary {
    /**
     * Rechecks the offered card before and after the optional service call.
     * @param actor requesting account
     * @param peer offered peer
     * @return a public question appropriate for this introduction
     */
    String suggest(String actor, String peer);
}
