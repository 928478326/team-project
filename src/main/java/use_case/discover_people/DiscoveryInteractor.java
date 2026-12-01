package use_case.discover_people;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Offers up to three new photo profiles on the first entry in a rolling 210-minute window. */
public final class DiscoveryInteractor implements DiscoveryInputBoundary {
    public static final Duration INTERVAL = Duration.ofMinutes(210);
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
    public List<String> enter(String actor) {
        final Instant now = clock.instant();
        final List<String> peers = store.claim(actor, now, now.minus(INTERVAL), LIMIT);
        output.present(peers);
        return peers;
    }

    @Override
    public void decide(String actor, String peer, boolean like) {
        store.choose(actor, peer, like, clock.instant());
    }

    @Override
    public boolean canIntroduce(String actor, String peer) {
        return store.canIntroduce(actor, peer);
    }

    @Override
    public List<String> reasons(String actor, String peer) {
        return store.reasons(actor, peer);
    }
}
