package use_case.recommendation_history;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

/** Validates display callbacks and timestamps them using the application clock. */
public final class RecordImpressionInteractor implements ImpressionInputBoundary {
    private static final int MAX_ID_LENGTH = 256;
    private final ImpressionGateway gateway;
    private final Clock clock;

    /**
     * Creates the use case for actual display callbacks.
     * @param gateway account-scoped impression storage
     * @param clock time source for observed displays
     */
    public RecordImpressionInteractor(ImpressionGateway gateway, Clock clock) {
        this.gateway = Objects.requireNonNull(gateway);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public Runnable prepareShown(String actor, Surface surface, String deliveryId, String candidateId) {
        if (surface == null) {
            throw new IllegalArgumentException("A recommendation surface is required.");
        }
        requireId(actor);
        requireId(deliveryId);
        requireId(candidateId);
        final Instant shownAt = clock.instant();
        return () -> gateway.saveImpression(actor, surface, deliveryId, candidateId, shownAt);
    }

    private static void requireId(String value) {
        if (value == null || value.isBlank() || value.length() > MAX_ID_LENGTH
                || !StandardCharsets.UTF_8.newEncoder().canEncode(value)) {
            throw new IllegalArgumentException("A display identifier must contain 1 to 256 valid text characters.");
        }
    }
}
