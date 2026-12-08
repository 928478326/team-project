package app;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.function.Supplier;

import data_access.gateway.GeminiIcebreakerGateway;
import data_access.social.IntroductionStore;
import interface_adapter.social.BuddyRankingPresenter;
import interface_adapter.social.IcebreakerController;
import use_case.discover_people.IcebreakerInteractor;
import use_case.recommendation_history.RankCandidatesInteractor;

/** Connects the atomic deck reservation to the shared ranking boundary for this campus. */
public final class BuddyDiscoveryFeature {
    private BuddyDiscoveryFeature() {
    }

    static IcebreakerController openers(Supplier<String> viewer, IntroductionStore store, Clock clock) {
        return new IcebreakerController(viewer, new IcebreakerInteractor(new GeminiIcebreakerGateway(),
                (actor, peer) -> store.openerTopics(actor, peer, clock.instant()),
                (actor, peer) -> store.openerTopicsForDisplay(actor, peer, clock.instant())));
    }

    /**
     * Creates the discovery gateway used by both Swing and the persistent round tests.
     * @param campus social profiles and private activity history
     * @return the store for ranking, reserving and deciding current introductions
     */
    public static IntroductionStore store(DataAccessBundle campus) {
        return new IntroductionStore(campus.socialTransactions(), ranker());
    }

    static IntroductionStore.BuddyRanking ranker() {
        return (actor, now, history, candidates) -> {
            final var presenter = new BuddyRankingPresenter();
            final var ranker = new RankCandidatesInteractor(history, Clock.fixed(now, ZoneOffset.UTC), presenter);
            ranker.execute(actor, candidates);
            return presenter.getCandidates();
        };
    }
}
