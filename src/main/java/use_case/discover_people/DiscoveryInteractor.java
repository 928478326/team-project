package use_case.discover_people;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/** Offers up to three eligible photo profiles on each sign-in. */
public final class DiscoveryInteractor implements DiscoveryInputBoundary {
    public static final int LIMIT = 3;
    private final DiscoveryDataAccessInterface store;
    private final Clock clock;
    private final DiscoveryOutputBoundary output;

    public DiscoveryInteractor(DiscoveryDataAccessInterface store, Clock clock) {
        this(store, clock, peers -> { });
    }

    public DiscoveryInteractor(DiscoveryDataAccessInterface store, Clock clock, DiscoveryOutputBoundary output) {
        this.output = output;
        this.store = store;
        this.clock = clock;
    }

    @Override
    public List<RecommendedPerson> recommendations(String actor) {
        return store.recommendations(actor, clock.instant());
    }

    @Override
    public List<String> enter(String actor) {
        final Instant now = clock.instant();
        final List<String> peers = store.claim(actor, now, LIMIT);
        output.present(peers);
        return peers;
    }

    @Override
    public void decide(String actor, String peer, boolean like) {
        store.choose(actor, peer, like, clock.instant());
    }
}
