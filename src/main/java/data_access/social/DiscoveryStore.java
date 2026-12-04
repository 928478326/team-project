package data_access.social;

import java.time.Instant;
import java.util.Set;
import java.util.function.ToIntBiFunction;

import entity.MatchFactors;
import entity.WeeklyTimes;

/** Reads the existing event feed's per-account category and schedule preferences. */
public final class DiscoveryStore {
    private static final String TIMES = "times";
    private final SocialTransactions transactions;

    public DiscoveryStore(SocialTransactions transactions) {
        this.transactions = transactions;
    }

    /**
     * Returns a fixed event scorer for a single feed refresh.
     * @param actor signed-in student ID
     * @return a function for ranking event categories and times
     */
    public ToIntBiFunction<String, Instant> eventScorer(String actor) {
        return transactions.transact(false, rows -> {
            final Set<String> interests = rows.interests(actor);
            final String times = CardStore.metadata(rows, actor).optString(TIMES);
            return (category, starts) -> {
                final int interest = Boolean.compare(interests.contains(category), false);
                final int available = Boolean.compare(WeeklyTimes.includes(times, starts), false);
                return (int) new MatchFactors(interest, 0, available, 0, false).withHistory(0);
            };
        });
    }
}
