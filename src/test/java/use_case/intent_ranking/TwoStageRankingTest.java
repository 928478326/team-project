package use_case.intent_ranking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import use_case.intent_ranking.IntentRatingGateway.Rating;
import use_case.intent_ranking.TwoStageRanking.Surface;

class TwoStageRankingTest {
    @ParameterizedTest
    @CsvSource({"EVENT,70", "COMMUNITY,50", "PEOPLE,100"})
    void blendsOnTheSurfaceScaleAndPreservesTheUnratedTail(Surface surface, double ceiling) {
        final var policy = new TwoStageRanking((kind, intent, texts) -> {
            assertEquals(surface, kind);
            assertEquals(12, texts.size());
            assertFalse(texts.contains("tail"));
            return Map.of(0, new Rating(1, "Advanced sessions only."), 1, new Rating(5, "Beginner practice."));
        });
        final List<IntentOption<Integer>> options = new ArrayList<>();
        options.add(new IntentOption<>(0, ceiling, "Advanced"));
        options.add(new IntentOption<>(1, ceiling * 0.8, "Beginner practice"));
        for (int slot = 2; slot < 12; slot++) {
            options.add(new IntentOption<>(slot, ceiling / 2, ""));
        }
        options.add(new IntentOption<>(12, 0, "tail"));
        final var ranked = policy.refine(surface, "learn", options).orElseThrow();
        assertEquals(1, ranked.get(0).getItem());
        assertEquals(ceiling * 0.9, ranked.get(0).getPoints(), 0.00001);
        assertEquals("Beginner practice.", ranked.get(0).getReason());
        assertEquals(0, ranked.get(1).getItem());
        assertEquals(2, ranked.get(2).getItem());
        assertEquals(12, ranked.get(12).getItem());
        assertEquals("", ranked.get(2).getReason());
    }

    @Test
    void missingIntentTextAndServiceResponsesLeaveLocalOrder() {
        final var calls = new AtomicInteger();
        final var offline = new TwoStageRanking((surface, intent, texts) -> {
            calls.incrementAndGet();
            return Map.of();
        });
        final var local = List.of(new IntentOption<>("id", 20, "activity"));
        assertTrue(offline.refine(Surface.EVENT, "", local).isEmpty());
        assertTrue(offline.refine(Surface.COMMUNITY, "try", List.of(new IntentOption<>("id", 10, ""))).isEmpty());
        assertTrue(offline.refine(Surface.EVENT, "try", local).isEmpty());
        assertEquals(1, calls.get());
        assertThrows(IllegalArgumentException.class, () -> new Rating(6, "unsupported"));
    }
}
