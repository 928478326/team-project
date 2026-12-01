package use_case.recommend_buddies;

import java.time.Clock;
import java.util.Objects;

import entity.BuddyScoringStrategy;

/**
 * Interactor implementing the 3+4 buddy recommendation pipeline with resilient LLM explanations.
 *
 * <p><b>Owner: Track D (Profile, 3+4 Recommendation &amp; LLM Lead)</b>
 */
public final class RecommendBuddiesInteractor implements RecommendBuddiesInputBoundary {

    /** Maximum number of suggested upcoming events included alongside buddy cards. */
    public static final int MAX_SUGGESTED_EVENTS = 3;

    private final RecommendBuddiesDataAccessInterface dataAccess;
    private final BuddyScoringStrategy scoringStrategy;
    private final LlmRecommendationGateway primaryLlmGateway;
    private final LlmRecommendationGateway fallbackGateway;
    private final RecommendBuddiesOutputBoundary outputBoundary;
    private final Clock clock;

    public RecommendBuddiesInteractor(
            RecommendBuddiesDataAccessInterface dataAccess,
            BuddyScoringStrategy scoringStrategy,
            LlmRecommendationGateway primaryLlmGateway,
            LlmRecommendationGateway fallbackGateway,
            RecommendBuddiesOutputBoundary outputBoundary,
            Clock clock) {
        this.dataAccess = Objects.requireNonNull(dataAccess, "dataAccess must not be null");
        this.scoringStrategy =
                Objects.requireNonNull(scoringStrategy, "scoringStrategy must not be null");
        this.primaryLlmGateway =
                Objects.requireNonNull(primaryLlmGateway, "primaryLlmGateway must not be null");
        this.fallbackGateway =
                Objects.requireNonNull(fallbackGateway, "fallbackGateway must not be null");
        this.outputBoundary =
                Objects.requireNonNull(outputBoundary, "outputBoundary must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public void execute(RecommendBuddiesInputData inputData) {
        // Legacy callers must not bypass photo eligibility, consent or the rolling entry window.
        outputBoundary.prepareFailView("Your introductions open when you sign in for an eligible visit.");
    }
}
