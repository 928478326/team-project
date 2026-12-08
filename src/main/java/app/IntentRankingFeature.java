package app;

import java.util.concurrent.ForkJoinPool;

import javax.swing.SwingUtilities;

import data_access.gateway.GeminiIntentRatingGateway;
import interface_adapter.SessionViewModel;
import interface_adapter.recommendation.IntentRefinement;
import use_case.intent_ranking.TwoStageRanking;

/** Wires the shared semantic rating policy to Gemini and Swing. */
final class IntentRankingFeature {
    private static final TwoStageRanking RANKING = new TwoStageRanking(new GeminiIntentRatingGateway());

    private IntentRankingFeature() {
    }

    static IntentRefinement create(SessionViewModel session) {
        return new IntentRefinement(session, RANKING, ForkJoinPool.commonPool(), SwingUtilities::invokeLater);
    }
}
