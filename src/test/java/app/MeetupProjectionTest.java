package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import entity.BuddyRating;
import entity.CommonUserFactory;
import entity.Community;
import entity.CourseEnrollment;
import entity.Event;
import entity.MeetupFeedback;
import entity.MeetupFeedback.Focus;
import entity.MeetupFeedback.MeetAgain;
import entity.MeetupSignal;

class MeetupProjectionTest {
    private static final Instant STARTED = Instant.ofEpochMilli(40);
    private static final Instant ENDED = Instant.ofEpochMilli(100);
    private static final String ACTOR = "alice";
    private static final String PEER = "bruno";
    private static final String THIRD = "chloe";
    private static final String EVENT = "study-1";

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void signalsIncludeOnlyConfirmedMeetingsInvolvingTheActor(boolean persistent, @TempDir Path folder) {
        final DataAccessBundle bundle = bundle(persistent, folder);
        final var ratings = bundle.rateBuddyDataAccess();
        bundle.createEventDataAccess().saveEvent(new Event(EVENT, Community.STUDY_ID, ACTOR, "Study", "", 4, STARTED)
                .endingAt(ENDED));
        for (String id : List.of(ACTOR, PEER, THIRD)) {
            bundle.joinEventDataAccess().joinAtomically(id, EVENT, STARTED.minusSeconds(1));
        }
        final MeetupFeedback other = MeetupFeedback.met(5, MeetAgain.UNSURE, Focus.OTHER, "a private priority",
                "a private comment");
        assertTrue(ratings.saveIfEligible(new BuddyRating(ACTOR, PEER, EVENT, other, ENDED.plusNanos(123))));
        assertTrue(ratings.saveIfEligible(new BuddyRating(PEER, ACTOR, EVENT, 4, false, "legacy note", ENDED)));
        assertTrue(ratings.saveIfEligible(new BuddyRating(ACTOR, THIRD, EVENT, MeetupFeedback.notMet(), ENDED)));
        assertTrue(ratings.saveIfEligible(new BuddyRating(THIRD, PEER, EVENT, other, ENDED)));

        final var social = bundle.socialTransactions();
        final List<MeetupSignal> signals = social.transact(false, rows -> rows.meetupSignals(ACTOR));
        assertEquals(2, signals.size());
        final MeetupSignal outgoing = signals.stream().filter(signal -> ACTOR.equals(signal.getRaterId()))
                .findFirst().orElseThrow();
        assertEquals(PEER, outgoing.getPeerId());
        assertEquals(EVENT, outgoing.getEventId());
        assertEquals(ENDED, outgoing.getRatedAt());
        assertEquals(5, outgoing.getScore());
        assertEquals(MeetAgain.UNSURE, outgoing.getMeetAgain());
        assertEquals(Focus.OTHER, outgoing.getFocus());
        final MeetupSignal incoming = signals.stream().filter(signal -> PEER.equals(signal.getRaterId()))
                .findFirst().orElseThrow();
        assertEquals(ACTOR, incoming.getPeerId());
        assertEquals(MeetAgain.UNANSWERED, incoming.getMeetAgain());
        assertNull(incoming.getFocus());
        assertTrue(ratings.saveIfEligible(new BuddyRating(ACTOR, PEER, EVENT, MeetupFeedback.notMet(), ENDED)));
        final List<MeetupSignal> revised = social.transact(false, rows -> rows.meetupSignals(ACTOR));
        assertEquals(1, revised.size());
        assertEquals(PEER, revised.get(0).getRaterId());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void courseProjectionMatchesCurrentCanonicalSchedule(boolean persistent, @TempDir Path folder) {
        final DataAccessBundle bundle = bundle(persistent, folder);
        final var schedule = bundle.editScheduleDataAccess();
        schedule.saveEnrollment(new CourseEnrollment(ACTOR, " csc207h1f ", "LEC0101", null));
        schedule.saveEnrollment(new CourseEnrollment(PEER, "STA247H1F", "LEC0201", null));
        final var social = bundle.socialTransactions();
        assertEquals(Set.of("CSC207H1F"), social.transact(false, rows -> rows.courses(ACTOR)));
        assertEquals(Set.of(), social.transact(false, rows -> rows.courses(THIRD)));
        schedule.deleteEnrollment(ACTOR, "CSC207H1F");
        assertEquals(Set.of(), social.transact(false, rows -> rows.courses(ACTOR)));
    }

    private static DataAccessBundle bundle(boolean persistent, Path folder) {
        final DataAccessBundle bundle;
        if (persistent) {
            bundle = new SqliteDataAccessBundle(folder.resolve("campus.db").toString());
        }
        else {
            bundle = new InMemoryDataAccessBundle();
        }
        for (String id : List.of(ACTOR, PEER, THIRD)) {
            assertTrue(bundle.signupDataAccess().saveUser(new CommonUserFactory().create(id, id, "fixture")));
        }
        return bundle;
    }
}
