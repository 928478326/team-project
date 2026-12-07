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
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import data_access.social.CardStore;
import data_access.social.DiscoveryStore;
import data_access.social.MessageStore;
import entity.CommonUserFactory;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.social.SocialController;
import use_case.direct_messages.MessageInteractor;
import use_case.discover_people.DiscoveryInteractor;
import use_case.social_profile.Availability;
import use_case.social_profile.ProfileForm;
import use_case.social_profile.ProfileInteractor;

/** Runs the two-account discovery and inbox flow against a real, reopened SQLite file. */
class SocialPersistenceTest {
    private static final Instant NOW = Instant.parse("2026-11-30T15:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final String OWNER = "reader";
    private static final String PEER = "buddy";
    private static final String INTEREST = "gaming";

    @Test
    void photosMatchesPreferencesAndMessagesSurviveRestart(@TempDir Path folder) throws IOException {
        final String file = folder.resolve("campus.db").toString();
        final var first = new SqliteDataAccessBundle(file);
        final var profiles = new ProfileInteractor(new CardStore(first.socialTransactions()));
        final var discovery = BuddyDiscoveryFeature.store(first);
        final var rounds = new DiscoveryInteractor(discovery, CLOCK);
        final String photo = samplePhoto();
        for (String id : List.of(OWNER, PEER, "nopicture", "hidden", "public")) {
            first.signupDataAccess().saveUser(new CommonUserFactory().create(id, id, "demo hash"));
            profiles.save(id, profiles.edit(id), form(ProfileForm.MATCH, List.of(photo)));
        }
        profiles.save("nopicture", profiles.edit("nopicture"), form(ProfileForm.MATCH, List.of()));
        profiles.save("hidden", profiles.edit("hidden"), form(ProfileForm.PRIVATE, List.of(photo)));
        profiles.save("public", profiles.edit("public"), form(ProfileForm.PUBLIC, List.of(photo)));
        assertEquals(List.of(PEER), rounds.enter(OWNER));
        verifyVisibility(profiles, photo);
        final var events = new DiscoveryStore(first.socialTransactions());
        final int before = events.eventScorer(OWNER).applyAsInt(INTEREST, NOW);
        rounds.decide(OWNER, PEER, true);
        assertEquals(before, events.eventScorer(OWNER).applyAsInt(INTEREST, NOW));
        assertThrows(IllegalArgumentException.class, () -> rounds.decide(OWNER, PEER, false));

        final var inbox = new MessageInteractor(new MessageStore(first.socialTransactions()), CLOCK);
        assertTrue(inbox.inbox(OWNER).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> inbox.send(OWNER, PEER, "hello"));
        assertEquals(List.of(OWNER), rounds.enter(PEER));
        rounds.decide(PEER, OWNER, true);
        inbox.send(OWNER, PEER, " Hello! ");
        inbox.send(PEER, OWNER, "Meet at Robarts?");
        verifyReopenedConversation(file, photo);
    }

    private static void verifyVisibility(ProfileInteractor profiles, String photo) {
        assertEquals("About me", profiles.open(OWNER, "public").getBio());
        assertEquals(PEER, profiles.introduction(OWNER, PEER).getId());
        assertThrows(IllegalArgumentException.class, () -> profiles.introduction(OWNER, "public"));
        assertThrows(IllegalArgumentException.class, () -> profiles.introduction(OWNER, "nopicture"));
        assertThrows(IllegalArgumentException.class, () -> profiles.open(OWNER, "hidden"));
        assertEquals(List.of(photo), profiles.open("hidden", "hidden").getPhotos());
    }

    private static void verifyReopenedConversation(String file, String photo) {
        final var reopened = new SqliteDataAccessBundle(file);
        final var newInbox = new MessageInteractor(new MessageStore(reopened.socialTransactions()), CLOCK);
        assertEquals(List.of("You: Hello!", "buddy: Meet at Robarts?"), newInbox.thread(OWNER, PEER));
        assertEquals(List.of("reader: Hello!", "You: Meet at Robarts?"), newInbox.thread(PEER, OWNER));
        assertEquals(Set.of(PEER), newInbox.inbox(OWNER).keySet());
        assertEquals("Meet at Robarts?", newInbox.previews(OWNER).get(PEER));
        assertEquals("You: Meet at Robarts?", newInbox.previews(PEER).get(OWNER));
        assertTrue(newInbox.lines(OWNER, PEER).get(0).isOutgoing());
        assertFalse(newInbox.lines(PEER, OWNER).get(0).isOutgoing());
        assertEquals(NOW, newInbox.lines(OWNER, PEER).get(0).getTime());
        assertThrows(IllegalArgumentException.class, () -> newInbox.thread("hidden", PEER));
        final var newProfiles = new ProfileInteractor(new CardStore(reopened.socialTransactions()));
        assertEquals(List.of(photo), newProfiles.edit(PEER).getPhotos());
        assertTrue(new DiscoveryInteractor(BuddyDiscoveryFeature.store(reopened), CLOCK).enter(OWNER)
                .isEmpty());
        newProfiles.save(PEER, newProfiles.edit(PEER), form(ProfileForm.PRIVATE, List.of(photo)));
        assertThrows(IllegalArgumentException.class, () -> newInbox.send(OWNER, PEER, "later"));
    }

    @Test
    void concurrentSignInsRotateThreeCardsAndDecisionsSurviveLaterRounds(@TempDir Path folder) throws Exception {
        final String file = folder.resolve("campus.db").toString();
        final var first = new SqliteDataAccessBundle(file);
        final var profiles = new ProfileInteractor(new CardStore(first.socialTransactions()));
        for (String id : List.of(OWNER, "alpha", "bravo", "charlie", "delta", "echo", "foxtrot")) {
            first.signupDataAccess().saveUser(new CommonUserFactory().create(id, id, "demo hash"));
            profiles.save(id, profiles.edit(id), form(ProfileForm.MATCH, List.of(samplePhoto())));
        }
        final var second = new SqliteDataAccessBundle(file);
        final var store = BuddyDiscoveryFeature.store(first);
        final var other = BuddyDiscoveryFeature.store(second);
        final var pool = Executors.newFixedThreadPool(2);
        final List<String> seen = new ArrayList<>();
        try {
            final List<Callable<List<String>>> calls = List.of(() -> new DiscoveryInteractor(store, CLOCK).enter(OWNER),
                    () -> new DiscoveryInteractor(other, CLOCK).enter(OWNER));
            for (var task : pool.invokeAll(calls)) {
                seen.addAll(task.get());
            }
        }
        finally {
            pool.shutdownNow();
        }
        assertEquals(6, new HashSet<>(seen).size());
        assertEquals(6, seen.size());
        final List<String> next = new DiscoveryInteractor(other, CLOCK).enter(OWNER);
        assertEquals(3, new HashSet<>(next).size());
        final String peer = next.get(0);
        final String closed = seen.stream().filter(id -> !next.contains(id)).findFirst().orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> store.choose(OWNER, closed, true, NOW));
        final int prior = new DiscoveryStore(first.socialTransactions()).eventScorer(OWNER).applyAsInt(INTEREST, NOW);
        new DiscoveryInteractor(store, CLOCK).decide(OWNER, peer, false);
        assertEquals(prior, new DiscoveryStore(first.socialTransactions()).eventScorer(OWNER)
                .applyAsInt(INTEREST, NOW));
        final List<String> later = new DiscoveryInteractor(other, CLOCK).enter(OWNER);
        assertEquals(3, later.size());
        assertFalse(later.contains(peer));
    }

    @Test
    void reservedCardReadsFollowTheCurrentSession(@TempDir Path folder) throws IOException {
        final var campus = new SqliteDataAccessBundle(folder.resolve("sessions.db").toString());
        final var profiles = new ProfileInteractor(new CardStore(campus.socialTransactions(), CLOCK));
        final var answers = form(ProfileForm.MATCH, List.of(samplePhoto()));
        for (String id : List.of(OWNER, PEER, "other")) {
            campus.signupDataAccess().saveUser(new CommonUserFactory().create(id, id, "demo hash"));
            profiles.save(id, profiles.edit(id), answers);
        }
        final var session = new SessionViewModel();
        final var discovery = new DiscoveryInteractor(BuddyDiscoveryFeature.store(campus), CLOCK);
        final var social = new SocialController(() -> session.getState().getUserId(), profiles, discovery, null, null);
        session.setState(SessionState.loggedIn(OWNER, OWNER, OWNER));
        assertTrue(social.enter().contains(PEER));
        assertEquals(PEER, social.introduction(PEER).getId());
        session.setState(SessionState.loggedOut());
        assertThrows(IllegalStateException.class, () -> social.introduction(PEER));
        session.setState(SessionState.loggedIn("other", "other", "other"));
        assertThrows(IllegalArgumentException.class, () -> social.introduction(PEER));
        assertTrue(social.enter().contains(PEER));
        assertEquals(PEER, social.introduction(PEER).getId());
    }

    private static ProfileForm form(String visibility, List<String> photos) {
        return new ProfileForm(Set.of("Study together"), Set.of(INTEREST), Set.of("Small group"), visibility,
                "About me", photos, new Availability("MON 09:00-12:00", "St. George"));
    }

    private static String samplePhoto() throws IOException {
        try (var stream = SocialPersistenceTest.class.getResourceAsStream("/demo-profiles/coffee.jpg")) {
            return Base64.getEncoder().encodeToString(Objects.requireNonNull(stream).readAllBytes());
        }
    }
}
