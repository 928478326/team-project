package use_case.recommend_communities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import entity.Community;
import entity.MeetupFeedback.Focus;

class CommunitySuggestionsTest {
    private static final String STUDY = "study";
    private static final String ACTOR = "student";
    private static final Clock CLOCK = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);

    @Test
    void onlyAccessibleTopicsAndDeclaredInterestsCanMatchTheStudentsPriority() {
        final var suggestions = new CommunitySuggestionsInteractor((actor, asOf) -> {
            assertEquals(ACTOR, actor);
            assertEquals(CLOCK.instant(), asOf);
            return new CommunityCatalog(List.of(new Community(STUDY, "Study"), new Community("music", "Music")),
                    Set.of(STUDY, "inaccessible"), Focus.INTERESTS);
        }, CLOCK);
        final var options = suggestions.load(ACTOR);
        assertEquals(2, options.size());
        assertEquals(STUDY, options.get(0).getId());
        assertEquals("Study", options.get(0).getName());
        assertTrue(options.get(0).isInterest());
        assertTrue(options.get(0).matchesFocus());
        assertFalse(options.get(1).isInterest());
        assertFalse(options.get(1).matchesFocus());
    }

    @Test
    void aCommunityCannotPromiseCourseworkAvailabilityOrActivityStyle() {
        for (Focus focus : Focus.values()) {
            final var suggestions = new CommunitySuggestionsInteractor((actor, asOf) -> {
                return new CommunityCatalog(List.of(new Community(STUDY, "Study")), Set.of(STUDY), focus);
            }, CLOCK);
            assertEquals(focus == Focus.INTERESTS, suggestions.load(ACTOR).get(0).matchesFocus());
        }
    }

    @Test
    void requiresSignedInActorBeforeLoadingTheCatalogue() {
        final var suggestions = new CommunitySuggestionsInteractor((actor, asOf) -> {
            throw new AssertionError("Read data without a session");
        }, CLOCK);
        assertThrows(IllegalArgumentException.class, () -> suggestions.load(" "));
        assertThrows(IllegalArgumentException.class, () -> suggestions.load(null));
    }
}
