package use_case.recommendation_history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import use_case.recommendation_history.ImpressionInputBoundary.Surface;

class RecordImpressionInteractorTest {
    private static final Instant SHOWN = Instant.parse("2026-12-01T16:00:00.123456789Z");
    private static final Clock CLOCK = Clock.fixed(SHOWN, ZoneOffset.UTC);

    @Test
    void passesTheActualDisplayIdentityAndUseCaseClockToTheGateway() {
        final AtomicInteger calls = new AtomicInteger();
        final ImpressionGateway store = (actor, surface, delivery, candidate, displayTime) -> {
            assertEquals("student", actor);
            assertEquals(Surface.EVENT, surface);
            assertEquals("Batch:A", delivery);
            assertEquals("Event/One", candidate);
            assertEquals(SHOWN, displayTime);
            calls.incrementAndGet();
        };
        final ImpressionInputBoundary impressions = new RecordImpressionInteractor(store, CLOCK);
        impressions.recordShown("student", Surface.EVENT, "Batch:A", "Event/One");
        assertEquals(1, calls.get());
    }

    @Test
    void retryAfterAnUnavailableWriteKeepsTheOriginalVisibleInstant() {
        final List<Instant> attempts = new ArrayList<>();
        final ImpressionGateway store = (actor, surface, delivery, candidate, displayTime) -> {
            attempts.add(displayTime);
            if (attempts.size() == 1) {
                throw new IllegalStateException("Unavailable.");
            }
        };
        final ImpressionInputBoundary impressions = new RecordImpressionInteractor(store, new AdvancingClock());
        final Runnable observed = impressions.prepareShown("student", Surface.BUDDY, "deck", "person");
        assertEquals(List.of(), attempts);
        assertThrows(IllegalStateException.class, observed::run);
        observed.run();
        assertEquals(List.of(SHOWN, SHOWN), attempts);
    }

    @Test
    void rejectsMissingOrOversizedIdentifiersAndMissingSurfaceBeforeWriting() {
        final AtomicInteger calls = new AtomicInteger();
        final ImpressionGateway store = (actor, surface, delivery, candidate, displayTime) -> calls.incrementAndGet();
        final var impressions = new RecordImpressionInteractor(store, CLOCK);
        assertThrows(IllegalArgumentException.class, () -> impressions.recordShown(null, Surface.BUDDY, "d", "c"));
        assertThrows(IllegalArgumentException.class, () -> impressions.recordShown("a", Surface.BUDDY, " ", "c"));
        assertThrows(IllegalArgumentException.class,
                () -> impressions.recordShown("a", Surface.BUDDY, "d", "c".repeat(257)));
        assertThrows(IllegalArgumentException.class, () -> impressions.recordShown("a", null, "d", "c"));
        final String invalidText = String.valueOf(Character.MIN_HIGH_SURROGATE);
        assertThrows(IllegalArgumentException.class,
                () -> impressions.recordShown("a", Surface.EVENT, "d", invalidText));
        assertEquals(0, calls.get());
    }

    private static final class AdvancingClock extends Clock {
        private long elapsed;

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant(), zone);
        }

        @Override
        public Instant instant() {
            return SHOWN.plusSeconds(elapsed++);
        }
    }
}
