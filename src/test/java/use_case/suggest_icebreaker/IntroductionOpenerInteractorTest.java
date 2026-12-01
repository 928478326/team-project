package use_case.suggest_icebreaker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayDeque;
import java.util.List;

import org.junit.jupiter.api.Test;

class IntroductionOpenerInteractorTest {
    @Test
    void refusedIntroductionNeverReachesTheQuestionProvider() {
        final var opener = new IntroductionOpenerInteractor((actor, peer) -> {
            throw new IllegalArgumentException("Consent withdrawn");
        }, topics -> {
            throw new AssertionError("Question provider was called for an unavailable introduction");
        });
        assertThrows(IllegalArgumentException.class, () -> opener.suggest("viewer", "peer"));
    }

    @Test
    void rechecksSharedEvidenceAfterGeneratingTheQuestion() {
        final var evidence = new ArrayDeque<>(List.of(List.of("SHARED_FORMAT"), List.of("SHARED_FORMAT"),
                List.of("SHARED_FORMAT"), List.of("SHARED_INTERESTS")));
        final var opener = new IntroductionOpenerInteractor((actor, peer) -> evidence.remove(),
                topics -> "A local question");
        assertEquals("A local question", opener.suggest("viewer", "peer"));
        assertThrows(IllegalArgumentException.class, () -> opener.suggest("viewer", "peer"));
    }
}
