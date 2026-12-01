package data_access.social;

import java.time.Instant;

import entity.MeetupRanking;
import use_case.recommend_events.ActivityPreferences;
import use_case.recommend_events.ActivityPreferencesGateway;

/** Reads the event-relevant profile fields without loading photos or free-text feedback. */
public final class ActivityPreferencesStore implements ActivityPreferencesGateway {
    private final SocialTransactions transactions;

    public ActivityPreferencesStore(SocialTransactions transactions) {
        this.transactions = transactions;
    }

    @Override
    public ActivityPreferences read(String actor, Instant asOf) {
        return transactions.transact(false, rows -> {
            return new ActivityPreferences(rows.interests(actor),
                    CardStore.metadata(rows, actor).optString("times"),
                    MeetupRanking.latestFocus(actor, rows.meetupSignals(actor), asOf), CardStore.weights(rows, actor));
        });
    }
}
