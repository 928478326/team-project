package app;

import java.time.Clock;
import java.time.ZoneOffset;

import data_access.social.IntroductionStore;
import interface_adapter.social.BuddyRankingPresenter;
import use_case.recommendation_history.RankCandidatesInteractor;

/** Connects the atomic deck reservation to the shared ranking boundary for this campus. */
public final class BuddyDiscoveryFeature {
    private BuddyDiscoveryFeature() {
    }

    /**
     * Creates the discovery gateway used by both Swing and the persistent round tests.
     * @param campus social profiles and private activity history
     * @return the store for ranking, reserving and deciding current introductions
     */
    public static IntroductionStore store(DataAccessBundle campus) {
        return new IntroductionStore(campus.socialTransactions(), (actor, now, history, candidates) -> {
            final var presenter = new BuddyRankingPresenter();
            final var ranker = new RankCandidatesInteractor(history, Clock.fixed(now, ZoneOffset.UTC), presenter);
            ranker.execute(actor, candidates);
            return presenter.getIds();
        });
    }
}
