package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import app.AppBuilder;
import app.SqliteDataAccessBundle;
import data_access.social.CardStore;
import data_access.social.ImpressionStore;
import entity.BuddyRating;
import entity.CommonUserFactory;
import entity.Event;
import entity.MeetupFeedback;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;
import use_case.social_profile.Availability;
import use_case.social_profile.ProfileForm;

/** Opens a real sign-in deck, checks what was actually visible and submits a stale decision. */
class BuddyIntroductionFlowTest {
    private static final Instant NOW = Instant.parse("2026-11-29T18:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final String VIEWER = "viewer";
    private static final String EVENT = "sports-meet";

    @Test
    void savedSportsSignupChangesTheFirstCardAndRefusalClosesIt(@TempDir Path dir) throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final String file = dir.resolve("campus.db").toString();
        final var initial = new SqliteDataAccessBundle(file);
        final String photo = samplePhoto();
        add(initial, VIEWER, "study", photo);
        add(initial, "alice", "food", photo);
        add(initial, "zoe", "sports", photo);
        initial.createEventDataAccess().saveEvent(new Event(EVENT, "sports", VIEWER, "Practice", "", 4,
                NOW.minusSeconds(60)));
        for (String id : List.of(VIEWER, "zoe")) {
            initial.joinEventDataAccess().joinAtomically(id, EVENT, NOW.minusSeconds(3600));
        }
        final var reopened = new SqliteDataAccessBundle(file);
        final var impressions = new ImpressionStore(reopened.socialTransactions());
        final JFrame frame = signedIn(reopened, VIEWER);
        try {
            assertEquals(0, impressions.count(VIEWER, Surface.BUDDY));
            final JDialog dialog = showFirst(frame, "zoe");
            assertTrue(onEdt(() -> {
                return find(dialog, JLabel.class, label -> label.getText().contains("Small group")).isShowing();
            }));
            assertEquals(1, impressions.count(VIEWER, Surface.BUDDY));
            final var decline = MeetupFeedback.met(5, MeetupFeedback.MeetAgain.NO, MeetupFeedback.Focus.INTERESTS,
                    "", "private note");
            final var refusal = new BuddyRating("zoe", VIEWER, EVENT, decline, NOW);
            assertTrue(reopened.rateBuddyDataAccess().saveIfEligible(refusal));
            onEdt(() -> {
                find(dialog, JButton.class, button -> "Right / Like".equals(button.getText())).doClick();
                return null;
            });
            assertFalse(reopened.socialTransactions().transact(false, rows -> rows.entries("likes", VIEWER))
                    .containsKey("zoe"));
            assertTrue(onEdt(() -> find(dialog, JLabel.class, label -> label.getText().contains("alice")).isShowing()));
            assertEquals(2, impressions.count(VIEWER, Surface.BUDDY));
        }
        finally {
            close(frame);
        }
    }

    @Test
    void onlyTheStudentWhoRatedTheMeetupGetsThePreference(@TempDir Path dir) throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final String file = dir.resolve("directional.db").toString();
        final var campus = new SqliteDataAccessBundle(file);
        final String photo = samplePhoto();
        for (String id : List.of(VIEWER, "alice", "zoe")) {
            add(campus, id, "food", photo);
        }
        campus.createEventDataAccess().saveEvent(new Event(EVENT, "sports", VIEWER, "Practice", "", 4,
                NOW.minusSeconds(60)));
        for (String id : List.of(VIEWER, "zoe")) {
            campus.joinEventDataAccess().joinAtomically(id, EVENT, NOW.minusSeconds(3600));
        }
        final var positive = MeetupFeedback.met(5, MeetupFeedback.MeetAgain.YES,
                MeetupFeedback.Focus.NO_PREFERENCE, "", "private praise");
        assertTrue(campus.rateBuddyDataAccess().saveIfEligible(new BuddyRating(VIEWER, "zoe", EVENT, positive, NOW)));
        final JFrame mine = signedIn(campus, VIEWER);
        try {
            showFirst(mine, "zoe");
        }
        finally {
            close(mine);
        }
        final var restarted = new SqliteDataAccessBundle(file);
        final JFrame theirs = signedIn(restarted, "zoe");
        try {
            showFirst(theirs, "alice");
        }
        finally {
            close(theirs);
        }
    }

    @Test
    void consentWithdrawnWhileTheDeckIsHiddenSkipsThatCard(@TempDir Path dir) throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final String file = dir.resolve("withdrawn.db").toString();
        final var campus = new SqliteDataAccessBundle(file);
        final String photo = samplePhoto();
        for (String id : List.of(VIEWER, "alice", "zoe")) {
            add(campus, id, "food", photo);
        }
        final JFrame hidden = signedIn(campus, VIEWER);
        try {
            final var reopened = new SqliteDataAccessBundle(file);
            final var cards = new CardStore(reopened.socialTransactions());
            final var original = cards.read("alice");
            cards.write("alice", new ProfileForm(original.getGoals(), original.getInterests(), original.getFormats(),
                    ProfileForm.PUBLIC, "", original.getPhotos(), original.getAvailability()));
            showFirst(hidden, "zoe");
            assertEquals(1, new ImpressionStore(reopened.socialTransactions()).count(VIEWER, Surface.BUDDY));
        }
        finally {
            close(hidden);
        }
    }

    private static JFrame signedIn(SqliteDataAccessBundle campus, String actor) throws Exception {
        return onEdt(() -> {
            return new AppBuilder(campus, CLOCK, AppBuilder.TORONTO_ZONE)
                    .addAccountAndShellViews().addProfileAndRecommendView().addAuthUseCases()
                    .addProfileAndRecommendUseCases().preAuthenticateDevUser(actor).build();
        });
    }

    private static JDialog showFirst(JFrame frame, String expected) throws Exception {
        onEdt(() -> {
            frame.pack();
            frame.setVisible(true);
            return null;
        });
        SwingTestSupport.awaitControl(() -> introWindow() != null && introWindow().isFocused());
        final JDialog dialog = onEdt(BuddyIntroductionFlowTest::introWindow);
        final JLabel card = onEdt(() -> find(dialog, JLabel.class, label -> label.getIcon() != null));
        assertTrue(onEdt(() -> card.isShowing() && card.getText().startsWith(expected + " / ")));
        return dialog;
    }

    private static void close(JFrame frame) throws Exception {
        onEdt(() -> {
            frame.dispose();
            return null;
        });
    }

    private static JDialog introWindow() {
        return Arrays.stream(Window.getWindows()).filter(JDialog.class::isInstance).map(JDialog.class::cast)
                .filter(dialog -> dialog.isShowing() && "CampusBuddy introductions".equals(dialog.getTitle()))
                .findFirst().orElse(null);
    }

    private static void add(SqliteDataAccessBundle bundle, String id, String topic, String photo) {
        bundle.signupDataAccess().saveUser(new CommonUserFactory().create(id, id, "hash"));
        new CardStore(bundle.socialTransactions()).write(id, new ProfileForm(Set.of("Study together"), Set.of(topic),
                Set.of("Small group"), ProfileForm.MATCH, "", List.of(photo), new Availability("", "private place")));
    }

    private static String samplePhoto() throws IOException {
        try (var stream = BuddyIntroductionFlowTest.class.getResourceAsStream("/demo-profiles/coffee.jpg")) {
            return Base64.getEncoder().encodeToString(Objects.requireNonNull(stream).readAllBytes());
        }
    }
}
