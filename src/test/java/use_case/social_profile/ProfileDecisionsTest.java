package use_case.social_profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import app.BuddyDiscoveryFeature;
import app.InMemoryDataAccessBundle;
import data_access.social.CardStore;
import data_access.social.MessageStore;
import entity.WeeklyTimes;
import use_case.direct_messages.MessageInteractor;
import use_case.discover_people.DiscoveryInteractor;
import use_case.import_timetable.TimetableInteractor;

/** Isolated domain and interactor cases using the seeded memory adapter and a fake timetable reader. */
class ProfileDecisionsTest {
    private static final String HENRY = "u-henry";
    private static final String SINGLE = "One on one";
    private static final String TIME = "MON 09:00-12:00";

    @Test
    void questionnaireValidatesEachAnswerAndOptionalFields() {
        final var campus = new InMemoryDataAccessBundle();
        final var storage = campus.socialTransactions();
        final var profiles = new ProfileInteractor(new CardStore(storage));
        final var form = profiles.edit(HENRY);
        assertEquals(HENRY, profiles.open(HENRY, HENRY).getId());
        assertEquals("Henry", profiles.open(HENRY, HENRY).getName());
        assertEquals(form.getGoals(), profiles.open(HENRY, HENRY).getGoals());
        assertEquals(form.getInterests(), profiles.open(HENRY, HENRY).getInterests());
        assertEquals(form.getFormats(), profiles.open(HENRY, HENRY).getFormats());
        assertTrue(form.isMatching());
        assertEquals("", form.getAvailability().getPlace());
        for (ProfileForm invalid : List.of(
                form(Set.of(), form.getInterests(), form.getFormats(), ProfileForm.MATCH),
                form(form.getGoals(), Set.of("unknown"), form.getFormats(), ProfileForm.PUBLIC),
                form(form.getGoals(), form.getInterests(), Set.of(), ProfileForm.PRIVATE),
                form(form.getGoals(), form.getInterests(), Set.of(SINGLE), null))) {
            assertThrows(IllegalArgumentException.class, () -> profiles.save(HENRY, profiles.edit(HENRY), invalid));
        }
        assertThrows(IllegalArgumentException.class, () -> new Availability("", "x".repeat(121)).validate());
        assertThrows(IllegalArgumentException.class, () -> WeeklyTimes.validate("x".repeat(2001)));
        assertThrows(IllegalArgumentException.class, () -> WeeklyTimes.validate("MON 12:00-12:00"));
        assertThrows(IllegalArgumentException.class, () -> {
            new ProfileForm(form.getGoals(), form.getInterests(),
                form.getFormats(), ProfileForm.PUBLIC, "", Collections.nCopies(6, "invalid"),
                form.getAvailability()).validate();
        });
        assertThrows(IllegalArgumentException.class, () -> {
            new ProfileForm(form.getGoals(), form.getInterests(),
                form.getFormats(), ProfileForm.PUBLIC, "", List.of("invalid"), form.getAvailability()).validate();
        });
        final var discovery = new DiscoveryInteractor(BuddyDiscoveryFeature.store(campus), Clock.systemUTC());
        final List<String> batch = discovery.enter(HENRY);
        assertEquals(3, batch.size());
        discovery.decide(HENRY, batch.get(0), false);
        final List<String> next = discovery.enter(HENRY);
        assertEquals(3, next.size());
        assertFalse(next.contains(batch.get(0)));
        final var inbox = new MessageInteractor(new MessageStore(storage), Clock.systemUTC());
        assertThrows(IllegalArgumentException.class, () -> inbox.send(HENRY, HENRY, "hi"));
        assertThrows(IllegalArgumentException.class, () -> inbox.send(HENRY, "u-gracie", " "));
    }

    @Test
    void timetableReturnsEditableValidatedFreeTime() {
        final byte[] pdf = "%PDF-1.7".getBytes(StandardCharsets.US_ASCII);
        final TimetableInteractor importer = new TimetableInteractor((mime, bytes) -> TIME);
        assertEquals(TIME, importer.preview("application/pdf", pdf));
        assertThrows(IllegalArgumentException.class, () -> importer.preview("text/html", new byte[] {1}));
        assertThrows(IllegalArgumentException.class, () -> importer.preview("image/jpeg", new byte[0]));
        final TimetableInteractor empty = new TimetableInteractor((mime, bytes) -> "");
        assertThrows(IllegalArgumentException.class, () -> empty.preview("application/pdf", pdf));
        final TimetableInteractor malformed = new TimetableInteractor((mime, bytes) -> "class begins at nine");
        assertThrows(IllegalArgumentException.class, () -> malformed.preview("application/pdf", pdf));
    }

    private static ProfileForm form(Set<String> goals, Set<String> interests, Set<String> formats, String visibility) {
        return new ProfileForm(goals, interests, formats, visibility, "", List.of(), new Availability("", ""));
    }
}
