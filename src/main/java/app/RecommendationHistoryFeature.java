package app;

import java.time.Clock;
import java.time.Instant;

import data_access.social.BehaviorHistoryStore;
import data_access.social.ImpressionStore;
import use_case.recommendation_history.ImpressionInputBoundary;
import use_case.recommendation_history.QualifiedViewInputBoundary;
import use_case.recommendation_history.RankCandidatesInputBoundary;
import use_case.recommendation_history.RankCandidatesInteractor;
import use_case.recommendation_history.RankCandidatesOutputBoundary;
import use_case.recommendation_history.RecordImpressionInteractor;
import use_case.recommendation_history.RecordViewInteractor;

/** Wires the shared recommendation use cases to the selected campus data store. */
public final class RecommendationHistoryFeature {
    private final BehaviorHistoryStore store;
    private final ImpressionInputBoundary impressions;
    private final Clock clock;

    public RecommendationHistoryFeature(DataAccessBundle campus, Clock clock) {
        store = new BehaviorHistoryStore(campus.socialTransactions());
        impressions = new RecordImpressionInteractor(new ImpressionStore(campus.socialTransactions()), clock);
        this.clock = clock;
    }

    /**
     * Supplies the command boundary for an active dwell controller.
     * @return recorder backed by this campus store
     */
    public QualifiedViewInputBoundary views() {
        return new RecordViewInteractor(store, clock);
    }

    /**
     * Supplies the measurement boundary called when a candidate actually appears on screen.
     * @return account-scoped impression recorder
     */
    public ImpressionInputBoundary impressions() {
        return impressions;
    }

    /**
     * Builds the ranker for a surface with its own eligible pool and presenter.
     * @param presenter receives ordered candidate IDs and scores
     * @return ranking input boundary
     */
    public RankCandidatesInputBoundary ranker(RankCandidatesOutputBoundary presenter) {
        return new RankCandidatesInteractor(store, clock, presenter);
    }

    RankCandidatesInputBoundary rankerAt(Instant asOf, RankCandidatesOutputBoundary presenter) {
        return new RankCandidatesInteractor(store, Clock.fixed(asOf, clock.getZone()), presenter);
    }
}
