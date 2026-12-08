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
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import data_access.social.CardStore;
import data_access.social.IntroductionStore;
import entity.CommonUserFactory;
import entity.CourseEnrollment;
import entity.Event;
import interface_adapter.buddy_rating.BuddyRatingViewModel;
import interface_adapter.buddy_rating.RateBuddyController;
import interface_adapter.buddy_rating.RateBuddyPresenter;
import use_case.discover_people.DiscoveryInteractor;
import use_case.discover_people.RecommendedPerson;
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
    private static final Instant ENDS = START.plusSeconds(60);

    @Test
    void likedProfilesStayBrowsableUntilEitherStudentWithdraws(@TempDir Path folder) throws IOException {
        final var campus = new SqliteDataAccessBundle(folder.resolve("liked.db").toString());
        final String photo = samplePhoto();
        add(campus, VIEWER, "gaming", TIME, photo);
        add(campus, PRIOR, "gaming", TIME, photo);
        final var discovery = deck(campus, START);
        discovery.enter(VIEWER);
        discovery.decide(VIEWER, PRIOR, true);
        assertTrue(discovery.enter(VIEWER).isEmpty());
        assertEquals(PRIOR, discovery.recommendations(VIEWER).get(0).getId());
        final var cards = new CardStore(campus.socialTransactions(), Clock.fixed(START, ZoneOffset.UTC));
        assertEquals(PRIOR, cards.recommendedProfile(VIEWER, PRIOR).getId());
        discovery.enter(PRIOR);
        discovery.decide(PRIOR, VIEWER, false);
        assertTrue(discovery.recommendations(VIEWER).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> cards.recommendedProfile(VIEWER, PRIOR));
    }

    @Test
    void fullListUsesMatchOrderAndPreservesTheReservedRound(@TempDir Path folder) throws IOException {
        final var campus = new SqliteDataAccessBundle(folder.resolve("people.db").toString());
        final String photo = samplePhoto();
        add(campus, VIEWER, "gaming", TIME, photo);
        add(campus, "zoe", "gaming", TIME, photo);
        for (String id : List.of("amy", "ben", "cat")) {
            add(campus, id, "sports", "", photo);
        }
        final var discovery = deck(campus, START);
        final var profiles = new ProfileInteractor(new CardStore(campus.socialTransactions(),
                Clock.fixed(START, ZoneOffset.UTC)));
        final var ranked = discovery.recommendations(VIEWER);
        final List<String> ids = List.of("zoe", "amy", "ben", "cat");
        assertEquals(ids, ranked.stream().map(RecommendedPerson::getId).collect(Collectors.toList()));
        assertEquals("gaming", ranked.get(0).getSharedInterest());
        assertTrue(campus.socialTransactions().transact(false, rows -> rows.entries("round", VIEWER)).isEmpty());
        assertEquals(ids.subList(0, 3), discovery.enter(VIEWER));
        assertEquals("cat", profiles.recommendedProfile(VIEWER, "cat").getName());
        assertThrows(IllegalArgumentException.class, () -> discovery.decide(VIEWER, "cat", true));
        assertEquals(ids, discovery.recommendations(VIEWER).stream().map(RecommendedPerson::getId)
                .collect(Collectors.toList()));
        discovery.decide(VIEWER, "zoe", false);
        assertThrows(IllegalArgumentException.class, () -> profiles.recommendedProfile(VIEWER, "zoe"));
        assertEquals(List.of("amy", "ben", "cat"), discovery.recommendations(VIEWER).stream()
                .map(RecommendedPerson::getId).collect(Collectors.toList()));
        assertTrue(discovery.recommendations("zoe").stream().noneMatch(row -> VIEWER.equals(row.getId())));
    }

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
        final var firstRound = deck(first, START);
        final var offered = firstRound.enter(VIEWER);
        assertEquals(List.of("games1", "schedule1"), offered);
        offered.forEach(peer -> firstRound.decide(VIEWER, peer, true));
        meetup(first, PRIOR);
        answer(first, PRIOR, VIEWER, "UNSURE", focus);
        if (saveMySurvey) {
            answer(first, VIEWER, PRIOR, "UNSURE", focus);
        }
        final var reopened = new SqliteDataAccessBundle(file);
        if ("MAJOR_OR_COURSES".equals(focus)) {
            addCandidates(reopened, "2", "", photo);
            for (String id : List.of(VIEWER, "schedule2")) {
                reopened.editScheduleDataAccess().saveEnrollment(new CourseEnrollment(id, "CSC207H1F", "LEC0101", ""));
            }
        }
        else {
            addCandidates(reopened, "2", TIME, photo);
        }
        final var next = deck(reopened, START.plusSeconds(61)).enter(VIEWER);
        if (saveMySurvey) {
            assertEquals(List.of("schedule2", "games2"), next);
        }
        else {
            assertEquals(List.of("games2", "schedule2"), next);
        }
    }

    @Test
    void aFuturePositiveAnswerCannotChangeThePreviousDeck(@TempDir Path folder) throws IOException {
        final var data = new SqliteDataAccessBundle(folder.resolve("future.db").toString());
        final String photo = samplePhoto();
        for (String id : List.of(VIEWER, PRIOR, "alpha")) {
            add(data, id, "gaming", TIME, photo);
        }
        meetup(data, PRIOR);
        answer(data, VIEWER, PRIOR, "YES", "NO_PREFERENCE");
        assertEquals(List.of("alpha", PRIOR), deck(data, START).enter(VIEWER));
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
    void declinedPairsNeverReachTheRankerOrTheAlternateCourseList(@TempDir Path folder) throws IOException {
        final var data = new SqliteDataAccessBundle(folder.resolve("consent.db").toString());
        final String photo = samplePhoto();
        add(data, VIEWER, "gaming", TIME, photo);
        add(data, PRIOR, "gaming", TIME, photo);
        add(data, "eligible", "sports", "", photo);
        meetup(data, PRIOR);
        answer(data, VIEWER, PRIOR, "NO", "INTERESTS");
        final var checked = new IntroductionStore(data.socialTransactions(), (actor, now, history, candidates) -> {
            assertEquals(Set.of("eligible"), candidates.keySet());
            return BuddyDiscoveryFeature.ranker().order(actor, now, history, candidates);
        });
        final var deck = new DiscoveryInteractor(checked, Clock.fixed(START.plusSeconds(60), ZoneOffset.UTC));
        assertEquals(List.of("eligible"), deck.enter(VIEWER));
        final var profiles = new CardStore(data.socialTransactions());
        assertFalse(profiles.acceptsMatches(PRIOR, VIEWER));
        assertFalse(profiles.acceptsMatches(VIEWER, PRIOR));
        final var original = profiles.read(VIEWER);
        profiles.write(VIEWER, new ProfileForm(original.getGoals(), original.getInterests(), original.getFormats(),
                ProfileForm.PUBLIC, "", List.of(photo), original.getAvailability()));
        assertThrows(IllegalArgumentException.class, () -> profiles.introduction(VIEWER, "eligible"));
        assertThrows(IllegalArgumentException.class, () -> deck.decide(VIEWER, "eligible", true));
        assertTrue(deck.enter(VIEWER).isEmpty());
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
        assertEquals(List.of("alpha", "zoe"), deck(data, START.plusSeconds(61)).enter(VIEWER));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void decidingOnOneBuddyKeepsUnrelatedCandidatesTied(boolean like, @TempDir Path folder) throws IOException {
        final String file = folder.resolve("decisions.db").toString();
        final var data = new SqliteDataAccessBundle(file);
        final String photo = samplePhoto();
        add(data, VIEWER, "gaming", TIME, photo);
        final var cards = new CardStore(data.socialTransactions());
        final var viewer = cards.read(VIEWER);
        cards.write(VIEWER, new ProfileForm(viewer.getGoals(), Set.of("gaming", "sports"), viewer.getFormats(),
                ProfileForm.MATCH, "", viewer.getPhotos(), viewer.getAvailability()));
        String topic = "gaming";
        if (like) {
            topic = "sports";
        }
        add(data, PRIOR, topic, TIME, photo);
        final var first = deck(data, START);
        assertEquals(List.of(PRIOR), first.enter(VIEWER));
        first.decide(VIEWER, PRIOR, like);
        add(data, "alpha", "gaming", TIME, photo);
        add(data, "zoe", "sports", TIME, photo);
        final var reopened = new SqliteDataAccessBundle(file);
        assertEquals(List.of("alpha", "zoe"), deck(reopened, START.plusSeconds(61)).enter(VIEWER));
    }

    private static String samplePhoto() throws IOException {
        try (var stream = MeetupRankingTest.class.getResourceAsStream("/demo-profiles/coffee.jpg")) {
            return Base64.getEncoder().encodeToString(Objects.requireNonNull(stream).readAllBytes());
        }
    }

    private static void meetup(SqliteDataAccessBundle data, String peer) {
        data.createEventDataAccess().saveEvent(new Event(EVENT, "study", VIEWER, "Study", "", 3, START).endingAt(ENDS));
        for (String id : List.of(VIEWER, peer)) {
            data.joinEventDataAccess().joinAtomically(id, EVENT, START.minusSeconds(60));
        }
    }

    private static void addCandidates(SqliteDataAccessBundle data, String suffix, String time, String photo) {
        add(data, "schedule" + suffix, "sports", time, photo);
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
                Clock.fixed(ENDS, ZoneOffset.UTC));
        new RateBuddyController(interactor).execute(owner, peer, EVENT,
                new RateBuddyController.Answers(true, 4, again, focus, "", ""));
        assertEquals("", model.getState().getErrorMessage());
    }

    private static DiscoveryInteractor deck(SqliteDataAccessBundle data, Instant now) {
        final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        return new DiscoveryInteractor(BuddyDiscoveryFeature.store(data), clock);
    }
}
