package interface_adapter.recommendation_history;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import use_case.recommendation_history.ImpressionInputBoundary.Surface;

class VisibleImpressionControllerTest {
    @Test
    void deduplicatesRedrawsRetriesOriginalDisplayAndDropsStaleDeliveries() {
        final List<String> stored = new ArrayList<>();
        final AtomicInteger stamps = new AtomicInteger();
        final var recorder = new VisibleImpressionController((account, surface, batch, id) -> {
            final int stamp = stamps.incrementAndGet();
            return () -> {
                if (stamp == 1 && stored.isEmpty()) {
                    stored.add("retry");
                    throw new IllegalStateException("busy");
                }
                stored.add(account + "/" + id + "/" + stamp);
            };
        }, Surface.EVENT);
        recorder.delivered("alex");
        recorder.shown("alex", List.of("study"));
        recorder.shown("alex", List.of("study", "study"));
        recorder.shown("pat", List.of("study"));
        recorder.shown("alex", List.of("study"));
        recorder.clear();
        recorder.shown("alex", List.of("new"));
        recorder.delivered("pat");
        recorder.shown("pat", List.of("study"));
        assertEquals(List.of("retry", "alex/study/1", "pat/study/2"), stored);
    }
}
