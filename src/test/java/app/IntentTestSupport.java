package app;

import interface_adapter.SessionViewModel;
import interface_adapter.recommendation.IntentRefinement;
import use_case.intent_ranking.IntentRatingGateway;
import use_case.intent_ranking.TwoStageRanking;

/** Supplies synchronous, credential-free intent ratings to feature tests. */
public final class IntentTestSupport {
    private IntentTestSupport() {
    }

    /**
     * Installs a synchronous rating fixture.
     * @param session current session
     * @param gateway supplied ratings
     * @return test refinement
     */
    public static IntentRefinement refinement(SessionViewModel session, IntentRatingGateway gateway) {
        return new IntentRefinement(session, new TwoStageRanking(gateway), Runnable::run, Runnable::run);
    }
}
