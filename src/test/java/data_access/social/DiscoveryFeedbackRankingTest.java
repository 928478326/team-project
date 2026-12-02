package data_access.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import data_access.in_memory.InMemoryCampusBuddyStore;
import entity.BuddyRating;
import entity.CommonUserFactory;
import entity.CourseEnrollment;
import entity.MeetupFeedback;
import entity.MeetupFeedback.Focus;
import entity.MeetupFeedback.MeetAgain;
import use_case.social_profile.Availability;
import use_case.social_profile.ProfileForm;

/** Exercises feedback-driven discovery through real profiles, enrollments, ratings and card reservations. */
class DiscoveryFeedbackRankingTest {
    private static final String OWNER = "actor";
    private static final String FIRST = "alpha";
    private static final String LAST = "zulu";
    private static final String COURSE = "CSC207H1F";
    private static final String TIME = "MON 09:00-12:00";
    private static final Instant NOW = Instant.parse("2026-11-30T15:00:00Z");

    private final InMemoryCampusBuddyStore accounts = new InMemoryCampusBuddyStore();
    private final MemorySocialTables rows = new MemorySocialTables(accounts);
    private final CardStore cards = new CardStore(rows);
    private final DiscoveryStore discovery = new DiscoveryStore(rows);

    @Test
    void latestOwnSurveyPrioritizesCourseOverlapForNewPeople() {
        for (String id : List.of(OWNER, FIRST, LAST)) {
            profile(id);
        }
        course(OWNER);
        course(LAST);
        rating(OWNER, "past-buddy", "first-meetup", NOW, MeetAgain.UNSURE, Focus.MAJOR_OR_COURSES);
        final int eventScore = discovery.eventScorer(OWNER).applyAsInt("gaming", NOW);
        assertEquals(List.of(LAST, FIRST), claim());
        assertEquals("SHARED_COURSE", discovery.reasons(OWNER, LAST).get(0));
        assertEquals(eventScore, discovery.eventScorer(OWNER).applyAsInt("gaming", NOW));
    }

    @Test
    void incomingNoExcludesEvenAnOtherwisePreferredPeer() {
        for (String id : List.of(OWNER, FIRST, LAST)) {
            profile(id);
        }
        rating(OWNER, FIRST, "mine", NOW, MeetAgain.YES, Focus.INTERESTS);
        rating(FIRST, OWNER, "theirs", NOW, MeetAgain.NO, Focus.OTHER);
        assertEquals(List.of(LAST), claim());
    }

    @Test
    void ownPositiveExperienceWinsAnOtherwiseTiedScore() {
        for (String id : List.of(OWNER, FIRST, LAST)) {
            profile(id);
        }
        rating(FIRST, OWNER, "incoming", NOW, MeetAgain.YES, Focus.INTERESTS);
        rating(OWNER, LAST, "outgoing", NOW, MeetAgain.YES, Focus.NO_PREFERENCE);
        assertEquals(List.of(LAST, FIRST), claim());
    }

    @Test
    void ratingSubmittedAfterReservationPreventsChoosingThatCard() {
        profile(OWNER);
        profile(FIRST);
        assertEquals(List.of(FIRST), claim());
        rating(FIRST, OWNER, "after-entry", NOW, MeetAgain.NO, Focus.NO_PREFERENCE);
        assertThrows(IllegalArgumentException.class, () -> discovery.choose(OWNER, FIRST, true, NOW));
        assertTrue(rows.entries("likes", OWNER).isEmpty());
        assertFalse(rows.entries("weights", OWNER).containsKey("gaming"));
    }

    @Test
    void reasonsAreBoundToTheActiveOfferAndAreRecheckedAgainstChangedProfiles() {
        profile(OWNER);
        profile(FIRST);
        course(OWNER);
        course(FIRST);
        rating(OWNER, FIRST, "met", NOW, MeetAgain.YES, Focus.ACTIVITY_STYLE);
        assertFalse(discovery.canIntroduce(OWNER, FIRST));
        assertTrue(discovery.reasons(OWNER, FIRST).isEmpty());
        assertEquals(List.of(FIRST), claim());
        assertTrue(discovery.canIntroduce(OWNER, FIRST));
        assertEquals(List.of("SHARED_FORMAT", "SHARED_INTERESTS", "SHARED_COURSE", "OVERLAPPING_TIME",
                "POSITIVE_MEETUP"), discovery.reasons(OWNER, FIRST));
        cards.write(FIRST, new ProfileForm(Set.of("Meet new friends"), Set.of("food"), Set.of("Larger group"),
                ProfileForm.MATCH, "", List.of("/9j/"), new Availability("", "")));
        assertEquals(List.of("SHARED_COURSE", "POSITIVE_MEETUP"), discovery.reasons(OWNER, FIRST));
        assertFalse(discovery.canIntroduce(FIRST, OWNER));
        discovery.choose(OWNER, FIRST, false, NOW);
        assertFalse(discovery.canIntroduce(OWNER, FIRST));
        assertTrue(discovery.reasons(OWNER, FIRST).isEmpty());
    }

    @Test
    void oldReservedCardsRemainUsableAfterAnUpgradeAndDoNotGainNewReasons() {
        profile(OWNER);
        profile(FIRST);
        assertEquals(List.of(FIRST), claim());
        final var old = new JSONObject(rows.entries("shown", OWNER).get(FIRST));
        old.remove("reasons");
        rows.put("shown", OWNER, FIRST, old.toString());
        assertTrue(discovery.canIntroduce(OWNER, FIRST));
        assertEquals(List.of(), discovery.reasons(OWNER, FIRST));
        discovery.choose(OWNER, FIRST, true, NOW);
        assertFalse(discovery.canIntroduce(OWNER, FIRST));
    }

    @Test
    void legacyCardWeightsDoNotBreakAnInterestTie() {
        for (String id : List.of(OWNER, FIRST, LAST)) {
            profile(id);
        }
        setInterests(OWNER, Set.of("gaming", "sports"));
        setInterests(LAST, Set.of("sports"));
        rating(OWNER, "past-buddy", "latest", NOW, MeetAgain.UNSURE, Focus.NO_PREFERENCE);
        rows.put("weights", OWNER, "sports", "800");
        assertEquals(List.of(FIRST, LAST), claim());
    }

    private void setInterests(String id, Set<String> interests) {
        final var form = cards.read(id);
        cards.write(id, new ProfileForm(form.getGoals(), interests, form.getFormats(), form.getVisibility(),
                form.getBio(), form.getPhotos(), form.getAvailability()));
    }

    private void profile(String id) {
        accounts.putUser(new CommonUserFactory().create(id, id, "hash"));
        cards.write(id, new ProfileForm(Set.of("Meet new friends"), Set.of("gaming"), Set.of("Small group"),
                ProfileForm.MATCH, "", List.of("/9j/"), new Availability(TIME, "")));
    }

    private void course(String id) {
        accounts.putEnrollment(new CourseEnrollment(id, COURSE, "LEC0101", ""));
    }

    private void rating(String author, String peer, String event, Instant time, MeetAgain again, Focus focus) {
        accounts.putRating(new BuddyRating(author, peer, event, MeetupFeedback.met(5, again, focus, "private", ""),
                time));
    }

    private List<String> claim() {
        return discovery.claim(OWNER, NOW, NOW.minusSeconds(1), 3);
    }
}
