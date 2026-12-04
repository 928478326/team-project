package data_access.social;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import use_case.recommendation_history.ImpressionGateway;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;

/** Persists actual card displays and their all-time counts per account and recommendation surface. */
public final class ImpressionStore implements ImpressionGateway {
    private static final String COUNTS = "recommendation_impression_counts";
    private final SocialTransactions transactions;

    /**
     * Creates a store backed by the campus application's transaction provider.
     * @param transactions account-scoped data access
     */
    public ImpressionStore(SocialTransactions transactions) {
        this.transactions = Objects.requireNonNull(transactions);
    }

    @Override
    public void saveImpression(String actor, Surface surface, String deliveryId, String candidateId, Instant shownAt) {
        final String key = key(deliveryId, candidateId);
        transactions.transact(true, rows -> {
            save(rows, actor, surface, key, shownAt);
            return null;
        });
    }

    private static void save(SocialRows rows, String actor, Surface surface, String key, Instant shownAt) {
        rows.name(actor);
        final String bucket = bucket(surface);
        final String timestamp = shownAt.toString();
        final String previous = rows.entry(bucket, actor, key);
        if (previous == null) {
            final long total = Math.incrementExact(readCount(rows, actor, surface));
            rows.put(COUNTS, actor, surface.name(), Long.toString(total));
            rows.put(bucket, actor, key, timestamp);
        }
        else if (shownAt.isBefore(Instant.parse(previous))) {
            rows.put(bucket, actor, key, timestamp);
        }
    }

    /**
     * Returns the all-time number of distinct cards displayed across this account's deliveries on one surface.
     * @param actor account whose impressions to count
     * @param surface recommendation surface
     * @return one count per displayed delivery and candidate pair
     */
    public long count(String actor, Surface surface) {
        return transactions.transact(false, rows -> {
            rows.name(actor);
            return readCount(rows, actor, surface);
        });
    }

    /**
     * Looks up the first observed display of one card in a particular delivery.
     * @param actor account that saw the card
     * @param surface recommendation surface
     * @param deliveryId delivery identifier
     * @param candidateId displayed candidate identifier
     * @return the earliest display instant if this account saw the card in that delivery
     */
    public Optional<Instant> firstShownAt(String actor, Surface surface, String deliveryId, String candidateId) {
        return transactions.transact(false, rows -> {
            rows.name(actor);
            final String timestamp = rows.entry(bucket(surface), actor, key(deliveryId, candidateId));
            return Optional.ofNullable(timestamp).map(Instant::parse);
        });
    }

    private static long readCount(SocialRows rows, String actor, Surface surface) {
        final String total = rows.entry(COUNTS, actor, surface.name());
        return Long.parseLong(Objects.toString(total, "0"));
    }

    private static String bucket(Surface surface) {
        return "recommendation_impressions_" + surface.name();
    }

    private static String key(String deliveryId, String candidateId) {
        // The length makes the boundary between opaque IDs unambiguous even if either ID contains punctuation.
        return deliveryId.length() + ":" + deliveryId + candidateId;
    }
}
