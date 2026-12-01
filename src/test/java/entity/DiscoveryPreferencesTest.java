package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** Exercises private preference learning, cold start and the effect on both ranking targets. */
class DiscoveryPreferencesTest {
    @Test
    void aSwipeChangesFuturePeopleAndEventsEvenAfterModelReload() {
        final Set<String> boardGames = Set.of("gaming", "Small group");
        final var owner = new DiscoverySignals(Set.of("gaming", "sports"), "", "");
        final var gameBuddy = new DiscoverySignals(boardGames, "", "");
        final var sportBuddy = new DiscoverySignals(Set.of("sports"), "", "");
        final var cold = new DiscoveryPreferences(Map.of());
        assertEquals(owner.interestCoverage(gameBuddy, cold), owner.interestCoverage(sportBuddy, cold));
        final var restored = new DiscoveryPreferences(cold.learn(boardGames, true));
        assertTrue(owner.interestCoverage(gameBuddy, restored) > owner.interestCoverage(sportBuddy, restored));
        assertTrue(restored.score(Set.of(), Set.of("gaming")) > restored.score(Set.of(), Set.of("sports")));
        final var updated = new DiscoveryPreferences(restored.learn(Set.of("sports"), false));
        assertTrue(updated.score(Set.of(), Set.of("sports")) < 0);
        assertEquals(0, updated.score(Set.of(), Set.of("food")));
    }

    @Test
    void unexpectedChoicesChangeWeightsMoreThanRepeatedChoices() {
        final Set<String> categories = Set.of("sports");
        final var memory = new DiscoveryPreferences(Map.of());
        final Map<String, Integer> first = memory.learn(categories, true);
        final Map<String, Integer> second = memory.learn(categories, true);
        assertTrue(second.get("sports") - first.get("sports") < first.get("sports"));
        final Map<String, Integer> correction = memory.learn(categories, false);
        assertTrue(second.get("sports") - correction.get("sports") > second.get("sports") - first.get("sports"));
    }
}
