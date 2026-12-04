package use_case.discover_people;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import entity.DiscoverySignals;
import use_case.discover_people.IcebreakerGateway.Topic;

/** Checks context minimization, fallback and the final offer check. */
class IcebreakerInteractorTest {
    @Test
    void selectsOnlySharedCategoriesAndRechecksAfterTheProviderFinishes() {
        final var signals = new DiscoverySignals(Set.of("study"), Set.of(), Set.of("small"), Set.of("CSC207"),
                "MON 10:00-12:00", "");
        final List<Topic> shared = Topic.shared(signals, signals);
        assertEquals(List.of(Topic.SHARED_COURSE, Topic.SHARED_INTERESTS, Topic.SHARED_FORMAT,
                Topic.OVERLAPPING_TIME), shared);
        final var latest = new AtomicReference<>(shared);
        final var interactor = new IcebreakerInteractor(options -> {
            assertEquals(List.of(Topic.SHARED_COURSE, Topic.SHARED_INTERESTS, Topic.SHARED_FORMAT,
                    Topic.OVERLAPPING_TIME, Topic.GENERAL), options);
            return Optional.of(Topic.OVERLAPPING_TIME);
        }, (viewer, peer) -> latest.get());
        final var suggestion = interactor.prepare("viewer", "peer");
        assertEquals("When would you like to meet up?", suggestion.get());
        latest.set(List.of(Topic.SHARED_INTERESTS));
        assertThrows(IllegalArgumentException.class, suggestion::get);
    }

    @Test
    void fallsBackToAnEligibleTopicOrUsesGeneralWithoutCallingTheProvider() {
        final var empty = new IcebreakerInteractor(topics -> fail("Unexpected external request"),
                (viewer, peer) -> List.of());
        assertEquals("What would you like to do together on campus?", empty.prepare("viewer", "peer").get());
        final var unsupported = new IcebreakerInteractor(topics -> Optional.of(Topic.SHARED_FORMAT),
                (viewer, peer) -> List.of(Topic.SHARED_INTERESTS));
        assertEquals("What have you been enjoying outside class lately?", unsupported.prepare("viewer", "peer").get());
    }
}
