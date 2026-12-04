package data_access.social;

import java.time.Instant;
import java.util.List;
import java.util.function.Supplier;

import entity.Community;
import entity.MeetupRanking;
import use_case.recommend_communities.CommunityCatalog;
import use_case.recommend_communities.CommunityCatalogGateway;

/** Reads the event browser's public directory and the requesting account's explicit choices. */
public final class CommunityCatalogStore implements CommunityCatalogGateway {
    private final Supplier<List<Community>> publicDirectory;
    private final SocialTransactions preferences;

    public CommunityCatalogStore(Supplier<List<Community>> publicDirectory, SocialTransactions preferences) {
        this.publicDirectory = publicDirectory;
        this.preferences = preferences;
    }

    @Override
    public CommunityCatalog read(String actor, Instant asOf) {
        final List<Community> accessible = publicDirectory.get();
        return preferences.transact(false, rows -> {
            return new CommunityCatalog(accessible, rows.interests(actor),
                    MeetupRanking.latestFocus(actor, rows.meetupSignals(actor), asOf));
        });
    }
}
