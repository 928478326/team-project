package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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

/** Drives the production deck and survey use cases across two rounds and a SQLite restart. */
class MeetupRankingTest {
    private static final String VIEWER = "viewer";
    private static final String PRIOR = "prior-buddy";
    private static final String EVENT = "study-meetup";
    private static final String TIME = "MON 09:00-12:00";
    private static final Instant START = Instant.parse("2026-11-30T13:00:00Z");

    @ParameterizedTest
    @CsvSource({"false, AVAILABILITY", "true, AVAILABILITY", "true, MAJOR_OR_COURSES"})
    void onlyMySavedSurveyChangesMyNextRound(boolean saveMySurvey, String focus, @TempDir Path folder)
            throws IOException {
        final String file = folder.resolve("campus.db").toString();
        final var first = new SqliteDataAccessBundle(file);
        final String photo = samplePhoto();
        add(first, VIEWER, "gaming", TIME, photo);
        first.signupDataAccess().saveUser(new CommonUserFactory().create(PRIOR, PRIOR, "hash"));
        addCandidates(first, "1", TIME, photo);
        assertEquals(List.of("games1", "available1"), deck(first, START).enter(VIEWER));
        meetup(first, PRIOR);
        answer(first, PRIOR, VIEWER, "UNSURE", focus);
        if (saveMySurvey) {
            answer(first, VIEWER, PRIOR, "UNSURE", focus);
        }
        final var reopened = new SqliteDataAccessBundle(file);
        if ("MAJOR_OR_COURSES".equals(focus)) {
            addCandidates(reopened, "2", "", photo);
            for (String id : List.of(VIEWER, "available2")) {
                reopened.editScheduleDataAccess().saveEnrollment(new CourseEnrollment(id, "CSC207H1F", "LEC0101", ""));
            }
        }
        else {
            addCandidates(reopened, "2", TIME, photo);
        }
        assertTrue(deck(reopened, START.plusSeconds(60)).enter(VIEWER).isEmpty());
        final var next = deck(reopened, START.plus(DiscoveryInteractor.INTERVAL)).enter(VIEWER);
        if (saveMySurvey) {
            assertEquals(List.of("available2", "games2"), next);
        }
        else {
            assertEquals(List.of("games2", "available2"), next);
        }
    }

    @ParameterizedTest
    @CsvSource({"viewer, prior-buddy", "prior-buddy, viewer"})
    void aNewDeclineClosesAnAlreadyOfferedCard(String author, String other, @TempDir Path folder) throws IOException {
        final String file = folder.resolve("campus.db").toString();
        final var data = new SqliteDataAccessBundle(file);
        final String photo = samplePhoto();
        add(data, VIEWER, "gaming", TIME, photo);
        add(data, PRIOR, "gaming", TIME, photo);
        final var discovery = deck(data, START);
        assertEquals(List.of(PRIOR), discovery.enter(VIEWER));
        final var profiles = new ProfileInteractor(new CardStore(data.socialTransactions()));
        assertEquals(List.of(photo), profiles.introduction(VIEWER, PRIOR).getPhotos());
        assertEquals(PRIOR, profiles.introduction(VIEWER, PRIOR).getName());
        meetup(data, PRIOR);
        answer(new SqliteDataAccessBundle(file), author, other, "NO", "INTERESTS");
        assertThrows(IllegalArgumentException.class, () -> profiles.introduction(VIEWER, PRIOR));
        assertThrows(IllegalArgumentException.class, () -> discovery.decide(VIEWER, PRIOR, true));
    }

    @Test
    void legacyCardWeightsDoNotBreakAnInterestTie(@TempDir Path folder) throws IOException {
        final var data = new SqliteDataAccessBundle(folder.resolve("weights.db").toString());
        final String photo = samplePhoto();
        add(data, VIEWER, "gaming", TIME, photo);
        final var cards = new CardStore(data.socialTransactions());
        final var viewer = cards.read(VIEWER);
        cards.write(VIEWER, new ProfileForm(viewer.getGoals(), Set.of("gaming", "sports"), viewer.getFormats(),
                ProfileForm.MATCH, "", viewer.getPhotos(), viewer.getAvailability()));
        assertTrue(deck(data, START).enter(VIEWER).isEmpty());
        data.signupDataAccess().saveUser(new CommonUserFactory().create(PRIOR, PRIOR, "hash"));
        meetup(data, PRIOR);
        answer(data, VIEWER, PRIOR, "UNSURE", "NO_PREFERENCE");
        add(data, "alpha", "gaming", TIME, photo);
        add(data, "zoe", "sports", TIME, photo);
        data.socialTransactions().transact(true, rows -> {
            rows.put("weights", VIEWER, "sports", "800");
            return null;
        });
        assertEquals(List.of("alpha", "zoe"), deck(data, START.plus(DiscoveryInteractor.INTERVAL)).enter(VIEWER));
    }

    private static String samplePhoto() throws IOException {
        try (var stream = MeetupRankingTest.class.getResourceAsStream("/demo-profiles/coffee.jpg")) {
            return Base64.getEncoder().encodeToString(Objects.requireNonNull(stream).readAllBytes());
        }
    }

    private static void meetup(SqliteDataAccessBundle data, String peer) {
        data.createEventDataAccess().saveEvent(new Event(EVENT, "study", VIEWER, "Study", "", 3, START));
        for (String id : List.of(VIEWER, peer)) {
            data.joinEventDataAccess().joinAtomically(id, EVENT, START.minusSeconds(60));
        }
    }

    private static void addCandidates(SqliteDataAccessBundle data, String suffix, String time, String photo) {
        add(data, "available" + suffix, "sports", time, photo);
        add(data, "games" + suffix, "gaming", "", photo);
    }

    private static void add(SqliteDataAccessBundle data, String id, String interest, String time, String photo) {
        assertTrue(data.signupDataAccess().saveUser(new CommonUserFactory().create(id, id, "hash")));
        final var profiles = new ProfileInteractor(new CardStore(data.socialTransactions()));
        final var answers = new ProfileForm(Set.of("Study together"), Set.of(interest), Set.of("Small group"),
                ProfileForm.MATCH, "", List.of(photo), new Availability(time, ""));
        profiles.save(id, profiles.edit(id), answers);
    }

    private static void answer(SqliteDataAccessBundle data, String owner, String peer, String again, String focus) {
        final var model = new BuddyRatingViewModel();
        final var interactor = new RateBuddyInteractor(data.rateBuddyDataAccess(), new RateBuddyPresenter(model),
                Clock.fixed(START.plusSeconds(60), ZoneOffset.UTC));
        new RateBuddyController(interactor).execute(owner, peer, EVENT,
                new RateBuddyController.Answers(true, 4, again, focus, "", ""));
        assertEquals("", model.getState().getErrorMessage());
    }

    private static DiscoveryInteractor deck(SqliteDataAccessBundle data, Instant now) {
        return new DiscoveryInteractor(new DiscoveryStore(data.socialTransactions()), Clock.fixed(now, ZoneOffset.UTC));
    }
}
