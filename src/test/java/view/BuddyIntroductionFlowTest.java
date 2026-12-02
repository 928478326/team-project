package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.Container;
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
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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
    private static final String PASSWORD = "campus-study-2026";

    @Test
    void savedSportsSignupChangesTheFirstCardAndRefusalClosesIt(@TempDir Path dir) throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final String file = dir.resolve("campus.db").toString();
        final var initial = new SqliteDataAccessBundle(file);
        final String photo = samplePhoto();
        add(initial, VIEWER, "study", photo);
        add(initial, "alice", "food", photo);
        add(initial, "zoe", "sports", photo);
        meetup(initial, List.of(VIEWER, "zoe"));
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
        meetup(campus, List.of(VIEWER, "zoe"));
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

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void eitherStudentsRefusalHidesTheReservedCardAndFullProfile(boolean viewerDeclines, @TempDir Path dir)
            throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final String file = dir.resolve("consent.db").toString();
        final var campus = new SqliteDataAccessBundle(file);
        final String photo = samplePhoto();
        final List<String> participants = List.of(VIEWER, "alice", "zoe");
        for (String id : participants) {
            add(campus, id, "food", photo);
        }
        meetup(campus, participants);
        final JFrame frame = signedIn(campus, VIEWER);
        try {
            final var other = new SqliteDataAccessBundle(file);
            assertEquals(Set.of("alice", "zoe"), other.socialTransactions().transact(false,
                    rows -> rows.entries("shown", VIEWER).keySet()));
            decline(other, "alice", viewerDeclines);
            final JDialog deck = showFirst(frame, "zoe");
            onEdt(() -> {
                decline(other, "zoe", viewerDeclines);
                SwingUtilities.invokeLater(() -> {
                    find(deck, JButton.class, button -> "View profile".equals(button.getText())).doClick();
                });
                return null;
            });
            awaitControl(() -> Arrays.stream(deck.getOwnedWindows()).anyMatch(Window::isShowing));
            onEdt(() -> {
                final Window details = Arrays.stream(deck.getOwnedWindows()).filter(Window::isShowing)
                        .findFirst().orElseThrow();
                final var pane = find(details, JOptionPane.class, item -> true);
                assertEquals("This introduction is no longer available.", pane.getMessage());
                details.dispose();
                return null;
            });
            awaitControl(() -> !deck.isShowing());
            assertEquals(1, new ImpressionStore(other.socialTransactions()).count(VIEWER, Surface.BUDDY));
        }
        finally {
            close(frame);
        }
    }

    private static void meetup(SqliteDataAccessBundle campus, List<String> participants) {
        campus.createEventDataAccess().saveEvent(new Event(EVENT, "sports", VIEWER, "Practice", "", 4,
                NOW.minusSeconds(60)));
        for (String id : participants) {
            campus.joinEventDataAccess().joinAtomically(id, EVENT, NOW.minusSeconds(3600));
        }
    }

    private static void decline(SqliteDataAccessBundle campus, String peer, boolean viewerDeclines) {
        final var answer = MeetupFeedback.met(5, MeetupFeedback.MeetAgain.NO, MeetupFeedback.Focus.INTERESTS, "", "");
        final BuddyRating rating;
        if (viewerDeclines) {
            rating = new BuddyRating(VIEWER, peer, EVENT, answer, NOW);
        }
        else {
            rating = new BuddyRating(peer, VIEWER, EVENT, answer, NOW);
        }
        assertTrue(campus.rateBuddyDataAccess().saveIfEligible(rating));
    }

    private static JFrame signedIn(SqliteDataAccessBundle campus, String actor) throws Exception {
        final JFrame frame = onEdt(() -> {
            final JFrame app = new AppBuilder(campus, CLOCK, AppBuilder.TORONTO_ZONE)
                    .addAccountAndShellViews().addProfileAndRecommendView().addAuthUseCases()
                    .addProfileAndRecommendUseCases().build();
            logIn(app, actor);
            return app;
        });
        awaitControl(() -> find(frame, MainShellView.class, shell -> true).isVisible());
        return frame;
    }

    private static void logIn(JFrame app, String actor) {
        final var tabs = find(app, JTabbedPane.class, item -> item.indexOfTab("Login") >= 0);
        final Container login = (Container) tabs.getSelectedComponent();
        find(login, JTextField.class, field -> !(field instanceof JPasswordField)).setText(actor);
        find(login, JPasswordField.class, field -> true).setText(PASSWORD);
        find(login, JButton.class, button -> "Log In".equals(button.getText())).doClick();
    }

    private static JDialog showFirst(JFrame frame, String expected) throws Exception {
        onEdt(() -> {
            frame.pack();
            frame.setVisible(true);
            return null;
        });
        awaitControl(() -> introWindow(frame) != null);
        final JDialog dialog = onEdt(() -> {
            final JDialog deck = introWindow(frame);
            deck.toFront();
            deck.requestFocus();
            return deck;
        });
        awaitControl(dialog::isFocused);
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

    private static JDialog introWindow(JFrame frame) {
        return Arrays.stream(frame.getOwnedWindows()).filter(JDialog.class::isInstance).map(JDialog.class::cast)
                .filter(dialog -> dialog.isShowing() && "CampusBuddy introductions".equals(dialog.getTitle()))
                .findFirst().orElse(null);
    }

    private static void add(SqliteDataAccessBundle bundle, String id, String topic, String photo) {
        final String hash = bundle.passwordHasher().hash(PASSWORD);
        bundle.signupDataAccess().saveUser(new CommonUserFactory().create(id, id, hash));
        new CardStore(bundle.socialTransactions()).write(id, new ProfileForm(Set.of("Study together"), Set.of(topic),
                Set.of("Small group"), ProfileForm.MATCH, "", List.of(photo), new Availability("", "private place")));
    }

    private static String samplePhoto() throws IOException {
        try (var stream = BuddyIntroductionFlowTest.class.getResourceAsStream("/demo-profiles/coffee.jpg")) {
            return Base64.getEncoder().encodeToString(Objects.requireNonNull(stream).readAllBytes());
        }
    }
}
