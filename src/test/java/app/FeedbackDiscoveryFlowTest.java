package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import data_access.social.CardStore;
import data_access.social.DiscoveryStore;
import entity.CommonUserFactory;
import entity.CourseEnrollment;
import entity.Event;
import interface_adapter.buddy_rating.BuddyRatingViewModel;
import interface_adapter.buddy_rating.RateBuddyController;
import interface_adapter.buddy_rating.RateBuddyPresenter;
import use_case.discover_people.DiscoveryInteractor;
import use_case.rate_buddy.RateBuddyInteractor;
import use_case.social_profile.Availability;
import use_case.social_profile.ProfileForm;
import use_case.social_profile.ProfileInteractor;

/** Replays matched SQLite campuses with exactly one different survey answer. */
class FeedbackDiscoveryFlowTest {
    private static final String ACTOR = "student";
    private static final String FIRST = "alex";
    private static final String CLASSMATE = "zoe";
    private static final String PRIOR = "previous-buddy";
    private static final String EVENT = "meetup";
    private static final Instant START = Instant.parse("2026-11-30T13:00:00Z");
    private static final Clock NOW = Clock.fixed(START.plusSeconds(3600), ZoneOffset.UTC);

    @Test
    void aSavedCoursePriorityChangesTheNextRealDeckAfterRestart(@TempDir Path directory) throws IOException {
        final String baseline = directory.resolve("baseline.db").toString();
        final String personalized = directory.resolve("personalized.db").toString();
        seed(baseline);
        final var data = seed(personalized);
        answer(data, ACTOR, PRIOR, "UNSURE", "MAJOR_OR_COURSES");
        final var before = discovery(baseline);
        final var after = discovery(personalized);
        assertEquals(List.of(FIRST, CLASSMATE), before.enter(ACTOR));
        assertEquals(List.of(CLASSMATE, FIRST), after.enter(ACTOR));
        assertTrue(after.reasons(ACTOR, CLASSMATE).contains("SHARED_COURSE"));
        assertTrue(after.canIntroduce(ACTOR, CLASSMATE));
        assertTrue(after.enter(ACTOR).isEmpty());

        answer(data, CLASSMATE, ACTOR, "NO", "NO_PREFERENCE");
        assertFalse(after.canIntroduce(ACTOR, CLASSMATE));
        assertTrue(after.reasons(ACTOR, CLASSMATE).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> after.decide(ACTOR, CLASSMATE, true));
    }

    private SqliteDataAccessBundle seed(String file) throws IOException {
        final var data = new SqliteDataAccessBundle(file);
        final var profiles = new ProfileInteractor(new CardStore(data.socialTransactions()));
        final String photo;
        try (var source = getClass().getResourceAsStream("/demo-profiles/coffee.jpg")) {
            photo = Base64.getEncoder().encodeToString(Objects.requireNonNull(source).readAllBytes());
        }
        for (String id : List.of(ACTOR, FIRST, CLASSMATE, PRIOR)) {
            assertTrue(data.signupDataAccess().saveUser(new CommonUserFactory().create(id, id, "hash")));
            if (!PRIOR.equals(id)) {
                profiles.save(id, new ProfileForm(Set.of("Study together"), Set.of("study"), Set.of("Small group"),
                        ProfileForm.MATCH, "", List.of(photo), new Availability("", "")));
            }
        }
        for (String id : List.of(ACTOR, CLASSMATE)) {
            data.editScheduleDataAccess().saveEnrollment(new CourseEnrollment(id, "CSC207H1F", "LEC0101", ""));
        }
        data.createEventDataAccess().saveEvent(new Event(EVENT, "study", ACTOR, "Campus meetup", "", 4, START));
        for (String id : List.of(ACTOR, CLASSMATE, PRIOR)) {
            data.joinEventDataAccess().joinAtomically(id, EVENT, START.minusSeconds(60));
        }
        return data;
    }

    private void answer(SqliteDataAccessBundle data, String actor, String peer, String again, String focus) {
        final var state = new BuddyRatingViewModel();
        final var useCase = new RateBuddyInteractor(data.rateBuddyDataAccess(), new RateBuddyPresenter(state), NOW);
        final var controller = new RateBuddyController(useCase);
        controller.execute(actor, peer, EVENT, new RateBuddyController.Answers(true, 4, again, focus, "", ""));
        assertTrue(state.getState().getErrorMessage().isEmpty());
    }

    private DiscoveryInteractor discovery(String file) {
        return new DiscoveryInteractor(new DiscoveryStore(new SqliteDataAccessBundle(file).socialTransactions()), NOW);
    }
}
