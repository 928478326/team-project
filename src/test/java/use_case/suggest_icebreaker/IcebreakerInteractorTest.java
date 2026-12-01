package use_case.suggest_icebreaker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import use_case.suggest_icebreaker.IcebreakerGateway.Topic;

/** Covers private and public evidence, model selection, and local fallbacks. */
class IcebreakerInteractorTest {
    @Test
    void onlyEligibleTopicsAndGeneralReachTheSelectorInStableOrder() {
        final var interactor = new IcebreakerInteractor(topics -> {
            assertEquals(List.of(Topic.SHARED_FORMAT, Topic.SHARED_COURSE, Topic.GENERAL), topics);
            return Optional.of(Topic.SHARED_COURSE);
        });
        assertEquals("Which topic would you like to study together?",
                interactor.suggest(List.of("private note", "SHARED_FORMAT", "POSITIVE_MEETUP",
                        "SHARED_COURSE", "SHARED_FORMAT")));
    }

    @Test
    void privateOrMissingReasonsUseGenericQuestionWithoutCallingService() {
        final var interactor = new IcebreakerInteractor(topics -> fail("Unexpected external request"));
        assertEquals("What would you like to do together on campus?", interactor.suggest(List.of()));
        assertEquals(interactor.suggest(List.of()), interactor.suggest(List.of("POSITIVE_MEETUP", "8/10", "UNKNOWN")));
    }

    @Test
    void missingOrIneligibleSelectionsDefaultToTheFirstSupportedTopic() {
        final var unavailable = new IcebreakerInteractor(topics -> Optional.empty());
        assertEquals("What have you been enjoying outside class lately?",
                unavailable.suggest(List.of("SHARED_INTERESTS")));
        assertEquals("Which topic would you like to study together?", unavailable.suggest(List.of("SHARED_COURSE")));
        assertEquals("What kind of meetup would you enjoy?",
                unavailable.suggest(List.of("SHARED_FORMAT", "SHARED_INTERESTS", "SHARED_FORMAT")));
        final var unsupported = new IcebreakerInteractor(topics -> Optional.of(Topic.SHARED_COURSE));
        assertEquals("When would you like to meet up?", unsupported.suggest(List.of("OVERLAPPING_TIME")));
    }
}
