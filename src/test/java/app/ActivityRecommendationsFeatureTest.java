package app;

import static app.JoinTestWait.awaitControl;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.onEdt;

import java.awt.Component;
import java.awt.Container;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.FutureTask;
import java.util.function.Predicate;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import data_access.social.CardStore;
import entity.BuddyRating;
import entity.CommonUserFactory;
import entity.Event;
import entity.MeetupFeedback;
import entity.NotificationType;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import use_case.social_profile.Availability;
import use_case.social_profile.ProfileForm;
import view.MainShellView;

/** Opens the normal Community screen and uses its filter and Join button across two SQLite launches. */
class ActivityRecommendationsFeatureTest {
    private static final String ACTOR = "student";
    private static final String OBSERVER = "observer";
    private static final String GAMES = "Game night";
    private static final String STUDY = "Study hall";
    private static final String REGISTER = "Register for review";
    private static final String RECOMMENDED = "For you";
    private static final String NOTHING_JOINABLE = "No joinable activities right now.";
    private static final Instant NOW = Instant.parse("2026-12-01T15:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, AppBuilder.TORONTO_ZONE);

    @Test
    void joiningStudyChangesTheVisibleOrderAfterRestartAndOtherAccountsKeepTheirOwnOrder(@TempDir Path folder)
            throws Exception {
        final String file = folder.resolve("activity.db").toString();
        final var campus = accounts(file);
        seed(campus, "a", "gaming", GAMES);
        seed(campus, "b", "study", STUDY);
        seed(campus, "c", "study", REGISTER);
        joinThroughFeed(campus);
        final var reopened = new SqliteDataAccessBundle(file);
        final var screens = onEdt(() -> List.of(open(reopened, ACTOR), open(reopened, OBSERVER)));
        onEdt(() -> {
            assertEquals(STUDY, firstEvent(screens.get(0)));
            assertEquals(GAMES, firstEvent(screens.get(1)));
            return null;
        });
        awaitControl(() -> {
            return screens.stream().allMatch(screen -> {
                return find(screen, JButton.class, button -> "saveClassTimes".equals(button.getName())).isEnabled();
            });
        });
    }

    @Test
    void losingTheLastSeatShowsTheFailureOnTheActivityAndRefreshesRecommendationsOnReturn(@TempDir Path folder)
            throws Exception {
        final var campus = accounts(folder.resolve("last-seat.db").toString());
        campus.createEventDataAccess().saveEvent(new Event("last", "study", OBSERVER, STUDY, "", 1,
                NOW.plusSeconds(3600)));
        final var setup = new FutureTask<>(() -> List.of(open(campus, ACTOR), open(campus, OBSERVER)));
        SwingUtilities.invokeAndWait(setup);
        final var screens = setup.get();
        final var first = screens.get(0);
        final var second = screens.get(1);
        SwingUtilities.invokeAndWait(() -> tryLastSeat(first));
        awaitControl(() -> {
            return search(first, JLabel.class,
                    label -> label.isVisible() && label.getText().endsWith("You're going")) != null;
        });
        SwingUtilities.invokeAndWait(() -> tryLastSeat(second));
        awaitControl(() -> {
            return search(second, JLabel.class,
                    label -> label.getText().equals("This event is full (1/1 spots filled).")) != null;
        });
        SwingUtilities.invokeAndWait(() -> {
            find(second, JLabel.class, label -> label.isVisible() && "Event is full".equals(label.getText()));
            assertNull(search(second, JLabel.class, label -> label.getText().endsWith("You're going")));
            button(first, "Back to activities").doClick();
            button(second, "Back to activities").doClick();
            assertEquals(1, tileCount(first));
            assertEquals(1, tileCount(second));
            find(first, JLabel.class, label -> "You're going".equals(label.getText()));
            find(second, JLabel.class, label -> "Full".equals(label.getText()));
        });
    }

    @Test
    void cancellingMyPlaceInFullActivityReleasesOnlyMySeatAcrossLaunches(@TempDir Path folder) throws Exception {
        final String file = folder.resolve("withdraw.db").toString();
        final var campus = accounts(file);
        final String id = "table";
        campus.createEventDataAccess().saveEvent(new Event(id, "study", OBSERVER, STUDY, "", 2, NOW.plusSeconds(60)));
        campus.joinEventDataAccess().joinAtomically(OBSERVER, id, NOW);
        final var shell = onEdt(() -> {
            final var screen = open(campus, ACTOR);
            tryLastSeat(screen);
            return screen;
        });
        awaitControl(() -> button(shell, "Cancel RSVP").isEnabled());
        onEdt(() -> {
            button(shell, "Cancel RSVP").doClick();
            assertTrue(button(shell, "Join event").isVisible());
            assertFalse(button(shell, "Cancel RSVP").isVisible());
            find(shell, JLabel.class, label -> label.isVisible() && label.getText().contains("Your spot is open"));
            return null;
        });
        final var reopened = new SqliteDataAccessBundle(file);
        assertFalse(reopened.browseEventsDataAccess().hasUserJoined(ACTOR, id));
        assertTrue(reopened.browseEventsDataAccess().hasUserJoined(OBSERVER, id));
        assertEquals(1, reopened.browseEventsDataAccess().countParticipants(id));
        assertTrue(reopened.viewCalendarDataAccess().findJoinedEventsBetween(ACTOR, NOW, NOW.plusSeconds(120))
                .isEmpty());
        assertTrue(reopened.viewNotificationsDataAccess().findNotificationsByUser(OBSERVER).stream()
                .anyMatch(notice -> {
                    return notice.getType() == NotificationType.EVENT_LEFT && id.equals(notice.getTargetId());
                }));
        assertEquals(2, reopened.joinEventDataAccess().joinAtomically(ACTOR, id, NOW).getJoinedCount());
    }

    @Test
    void savedAvailabilitySurveyBreaksAnInterestTieAndExplainsOnlyVerifiedFacts(@TempDir Path folder) throws Exception {
        final var campus = accounts(folder.resolve("priority.db").toString());
        new CardStore(campus.socialTransactions()).write(ACTOR, new ProfileForm(Set.of(), Set.of("study"),
                Set.of(), ProfileForm.PRIVATE, "", List.of(), new Availability("TUE 11:00-12:00", "")));
        campus.createEventDataAccess().saveEvent(new Event("a", "study", OBSERVER, STUDY, "", 4,
                NOW.plusSeconds(7200)));
        seed(campus, "b", "gaming", GAMES);
        SwingUtilities.invokeAndWait(() -> assertEquals(STUDY, firstEvent(open(campus, ACTOR))));
        saveAvailabilitySurvey(campus);
        SwingUtilities.invokeAndWait(() -> {
            final var shell = open(campus, ACTOR);
            assertEquals(GAMES, firstEvent(shell));
            tile(shell, GAMES).doClick();
            final String text = eventExplanation(shell);
            assertTrue(text.contains("start fits your weekly free time"));
            assertTrue(text.contains("matches your survey priority"));
            assertFalse(text.contains("as an interest"));
            assertFalse(text.contains("private note"));
        });
    }

    private static String eventExplanation(MainShellView shell) {
        return find(shell, JTextArea.class, area -> area.getText().contains("Open event in")).getText();
    }

    @Test
    void failedPersonalizationKeepsCatalogAndRefreshRestoresPicks(@TempDir Path folder) throws Exception {
        final String file = folder.resolve("retry.db").toString();
        final var campus = accounts(file);
        seed(campus, "open", "study", STUDY);
        campus.createEventDataAccess().saveEvent(new Event("past", "gaming", OBSERVER, GAMES, "", 4,
                NOW.minusSeconds(3600)));
        final var setup = new FutureTask<>(() -> open(campus, ACTOR));
        SwingUtilities.invokeAndWait(setup);
        final MainShellView shell = setup.get();
        executeSql(file, "ALTER TABLE activity_views RENAME TO unavailable_views");
        SwingUtilities.invokeAndWait(() -> {
            button(shell, "Refresh").doClick();
            assertEquals(STUDY, firstEvent(shell));
            assertNull(search(shell, JLabel.class, label -> label.getText().endsWith("/   For you")));
            assertTrue(button(shell, RECOMMENDED).isSelected());
            find(shell, JLabel.class, label -> label.getText().contains("Could not load"));
            assertNull(search(shell, JLabel.class, label -> NOTHING_JOINABLE.equals(label.getText())));
        });
        executeSql(file, "ALTER TABLE unavailable_views RENAME TO activity_views");
        SwingUtilities.invokeAndWait(() -> {
            button(shell, "Refresh").doClick();
            assertTrue(button(shell, RECOMMENDED).isSelected());
            assertEquals(1, tileCount(shell));
            assertNull(search(shell, JLabel.class, item -> item.getText().contains("Could not load")));
            tile(shell, STUDY).doClick();
            find(shell, JTextArea.class, area -> area.getText().contains("Open event in Study"));
        });
    }

    @Test
    void pastActivitiesRemainDiscoverableWithoutAnyPersonalPicks(@TempDir Path folder) throws Exception {
        final var campus = accounts(folder.resolve("empty.db").toString());
        campus.createEventDataAccess().saveEvent(new Event("past", "gaming", OBSERVER, GAMES, "", 4,
                NOW.minusSeconds(3600)));
        SwingUtilities.invokeAndWait(() -> {
            final var shell = open(campus, ACTOR);
            assertEquals(0, tileCount(shell));
            button(shell, "Show all activities").doClick();
            assertEquals(1, tileCount(shell));
            assertEquals(GAMES, firstEvent(shell));
            assertNull(search(shell, JLabel.class, label -> NOTHING_JOINABLE.equals(label.getText())));
        });
    }

    @Test
    void leavingRecommendationsClearsPersonalRowsIfTheCatalogReadFails(@TempDir Path folder) throws Exception {
        final String file = folder.resolve("catalog.db").toString();
        final var campus = accounts(file);
        seed(campus, "open", "study", STUDY);
        final var setup = new FutureTask<>(() -> open(campus, ACTOR));
        SwingUtilities.invokeAndWait(setup);
        final var shell = setup.get();
        executeSql(file, "ALTER TABLE events RENAME TO unavailable_events");

        SwingUtilities.invokeAndWait(() -> {
            button(shell, "Study").doClick();
            assertNull(search(shell, JButton.class, ActivityRecommendationsFeatureTest::isTile));
            find(shell, JLabel.class, item -> item.getText().contains("Could not load events"));
        });
    }

    @Test
    void switchingBackToBrowsePreservesItsOwnFailureFeedbackAndRows(@TempDir Path folder) throws Exception {
        final String file = folder.resolve("browse.db").toString();
        final var campus = accounts(file);
        seed(campus, "open", "study", STUDY);
        final var setup = new FutureTask<>(() -> {
            final var shell = open(campus, ACTOR);
            button(shell, "Study").doClick();
            assertEquals(STUDY, firstEvent(shell));
            return shell;
        });
        SwingUtilities.invokeAndWait(setup);
        final var shell = setup.get();
        executeSql(file, "ALTER TABLE events RENAME TO unavailable_events");

        SwingUtilities.invokeAndWait(() -> {
            find(shell, JButton.class, button -> "Refresh".equals(button.getText())).doClick();
            assertEquals(1, tileCount(shell));
            assertEquals(STUDY, firstEvent(shell));
            find(shell, JLabel.class, label -> label.getText().contains("Could not load events"));
        });
    }

    @Test
    void switchingAccountsClearsThePreviousStudentsRecommendationDetails(@TempDir Path folder) throws Exception {
        final var campus = accounts(folder.resolve("switch.db").toString());
        seed(campus, "open", "study", STUDY);
        campus.joinEventDataAccess().joinAtomically(OBSERVER, "open", NOW);
        SwingUtilities.invokeAndWait(() -> verifyAccountSwitch(campus));
    }

    @Test
    void theNextAccountSeesItsOwnForYouListAfterTheOpenActivityCloses(@TempDir Path folder) throws Exception {
        final var campus = accounts(folder.resolve("next-account.db").toString());
        final String host = "host";
        assertTrue(campus.signupDataAccess().saveUser(new CommonUserFactory().create(host, host, "hash")));
        campus.createEventDataAccess().saveEvent(new Event("open", "study", host, STUDY, "", 4, NOW.plusSeconds(3600)));
        SwingUtilities.invokeAndWait(() -> verifyNextAccountList(campus));
    }

    private static void verifyNextAccountList(DataAccessBundle campus) {
        final var session = new SessionViewModel();
        session.setState(SessionState.loggedIn(ACTOR, ACTOR, ACTOR));
        final var shell = open(campus, session);
        tile(shell, STUDY).doClick();
        find(shell, JTextArea.class, area -> area.getText().contains("Open event in"));

        session.setState(SessionState.loggedIn(OBSERVER, OBSERVER, OBSERVER));
        session.firePropertyChanged();
        assertNull(search(shell, JTextArea.class, area -> area.getText().contains("Open event in")));
        assertTrue(button(shell, RECOMMENDED).isSelected());
        assertEquals(1, tileCount(shell));
        tile(shell, STUDY).doClick();
        find(shell, JTextArea.class, area -> area.getText().contains("Open event in Study"));
    }

    private static void tryLastSeat(MainShellView shell) {
        assertEquals(STUDY, firstEvent(shell));
        tile(shell, STUDY).doClick();
        find(shell, JButton.class, button -> "Join event".equals(button.getText())).doClick();
    }

    private static void verifyAccountSwitch(DataAccessBundle campus) {
        final var session = new SessionViewModel();
        session.setState(SessionState.loggedIn(ACTOR, ACTOR, ACTOR));
        final var shell = open(campus, session);
        tile(shell, STUDY).doClick();
        find(shell, JTextArea.class, area -> area.getText().contains("Open event in"));

        session.setState(SessionState.loggedIn(OBSERVER, OBSERVER, OBSERVER));
        session.firePropertyChanged();
        assertEquals(1, tileCount(shell));
        find(shell, JLabel.class, label -> "You're going".equals(label.getText()));
        assertNull(search(shell, JTextArea.class, area -> area.getText().contains("Open event in")));
    }

    private static void executeSql(String file, String sql) throws SQLException {
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + file);
                var statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    private static void saveAvailabilitySurvey(DataAccessBundle campus) {
        campus.createEventDataAccess().saveEvent(new Event("past", "food", OBSERVER, "Lunch", "", 4,
                NOW.minusSeconds(3600)));
        for (String id : List.of(ACTOR, OBSERVER)) {
            campus.joinEventDataAccess().joinAtomically(id, "past", NOW.minusSeconds(7200));
        }
        final var answer = MeetupFeedback.met(4, MeetupFeedback.MeetAgain.YES, MeetupFeedback.Focus.AVAILABILITY,
                "", "private note");
        assertTrue(campus.rateBuddyDataAccess().saveIfEligible(new BuddyRating(ACTOR, OBSERVER, "past", answer, NOW)));
    }

    static DataAccessBundle accounts(String file) {
        final var campus = new SqliteDataAccessBundle(file);
        for (String actor : List.of(ACTOR, OBSERVER)) {
            assertTrue(campus.signupDataAccess().saveUser(new CommonUserFactory().create(actor, actor, "hash")));
        }
        return campus;
    }

    private static void joinThroughFeed(DataAccessBundle campus) throws Exception {
        final var setup = new FutureTask<>(() -> {
            final var shell = open(campus, ACTOR);
            assertEquals(GAMES, firstEvent(shell));
            tile(shell, REGISTER).doClick();
            find(shell, JTextArea.class, area -> area.getText().contains("Open event in Study"));
            button(shell, "Join event").doClick();
            return shell;
        });
        SwingUtilities.invokeAndWait(setup);
        final var shell = setup.get();
        awaitControl(() -> search(shell, JLabel.class, label -> label.getText().endsWith("You're going")) != null);
        SwingUtilities.invokeAndWait(() -> {
            button(shell, "Back to activities").doClick();
            find(tile(shell, REGISTER), JLabel.class, label -> "You're going".equals(label.getText()));
            assertEquals(3, tileCount(shell));
            assertEquals(STUDY, firstEvent(shell));
            tile(shell, STUDY).doClick();
            find(shell, JTextArea.class, area -> area.getText().contains("fits topics you have explored"));
        });
    }

    static String firstEvent(MainShellView shell) {
        final var first = find(shell, JButton.class, ActivityRecommendationsFeatureTest::isTile);
        return accessibleName(first).substring(tileName("").length());
    }

    private static String accessibleName(JButton button) {
        return java.util.Objects.toString(button.getAccessibleContext().getAccessibleName(), "");
    }

    private static String tileName(String title) {
        return "View activity: " + title;
    }

    private static boolean isTile(JButton button) {
        return accessibleName(button).startsWith(tileName(""));
    }

    private static int tileCount(Container root) {
        int count = 0;
        for (Component child : root.getComponents()) {
            if (child instanceof JButton && isTile((JButton) child)) {
                count++;
            }
            else if (child instanceof Container) {
                count += tileCount((Container) child);
            }
        }
        return count;
    }

    private static JButton tile(MainShellView shell, String title) {
        return find(shell, JButton.class, value -> tileName(title).equals(accessibleName(value)));
    }

    static void seed(DataAccessBundle campus, String id, String topic, String title) {
        campus.createEventDataAccess().saveEvent(new Event(id, topic, OBSERVER, title, "", 4, NOW.plusSeconds(3600)));
    }

    static MainShellView open(DataAccessBundle campus, String actor) {
        final var session = new SessionViewModel();
        session.setState(SessionState.loggedIn(actor, actor, actor));
        return open(campus, session);
    }

    private static MainShellView open(DataAccessBundle campus, SessionViewModel session) {
        final var shell = new MainShellView(session);
        final var feature = new CommunityFeature(shell, session);
        feature.wire(campus, CLOCK, AppBuilder.TORONTO_ZONE, (parent, result) -> {
            assertTrue(result.getError().isEmpty(), result.getError());
            return true;
        });
        shell.showTab("community_events");
        return shell;
    }

    private static JButton button(MainShellView shell, String text) {
        return find(shell, JButton.class, value -> text.equals(value.getText()));
    }

    private static <T extends Component> T find(Container root, Class<T> type, Predicate<T> wanted) {
        final T result = search(root, type, wanted);
        if (result == null) {
            throw new AssertionError("Missing " + type.getSimpleName());
        }
        return result;
    }

    private static <T extends Component> T search(Container root, Class<T> type, Predicate<T> wanted) {
        T result = null;
        for (Component child : root.getComponents()) {
            if (type.isInstance(child) && wanted.test(type.cast(child))) {
                result = type.cast(child);
            }
            else if (child instanceof Container) {
                result = search((Container) child, type, wanted);
            }
            if (result != null) {
                break;
            }
        }
        return result;
    }
}
