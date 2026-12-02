package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import data_access.social.CardStore;
import entity.BuddyRating;
import entity.CommonUserFactory;
import entity.Event;
import entity.MeetupFeedback;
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
    private static final String RECOMMENDED = "Recommended for you";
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
        SwingUtilities.invokeAndWait(() -> joinThroughFeed(campus));
        SwingUtilities.invokeAndWait(() -> {
            final var reopened = new SqliteDataAccessBundle(file);
            assertEquals(STUDY, firstEvent(open(reopened, ACTOR)));
            assertEquals(GAMES, firstEvent(open(reopened, OBSERVER)));
        });
    }

    @Test
    void losingTheLastSeatKeepsTheJoinErrorAfterTheRecommendedListRefreshes(@TempDir Path folder)
            throws Exception {
        final var campus = accounts(folder.resolve("last-seat.db").toString());
        campus.createEventDataAccess().saveEvent(new Event("last", "study", OBSERVER, STUDY, "", 1,
                NOW.plusSeconds(3600)));
        SwingUtilities.invokeAndWait(() -> {
            final var first = open(campus, ACTOR);
            final var second = open(campus, OBSERVER);
            tryLastSeat(first);
            tryLastSeat(second);
            find(first, JLabel.class, label -> label.getText().equals("You joined the event (1/1 spots filled)."));
            find(second, JLabel.class, label -> label.getText().equals("This event is full (1/1 spots filled)."));
        });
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
            find(shell, JTable.class, item -> true).setRowSelectionInterval(0, 0);
            final String text = find(shell, JTextArea.class, area -> area.getText().contains(GAMES)).getText();
            assertTrue(text.contains("start fits your weekly free time"));
            assertTrue(text.contains("matches your survey priority"));
            assertFalse(text.contains("as an interest"));
            assertFalse(text.contains("private note"));
        });
    }

    @Test
    void failedRecommendedRefreshClearsStaleRowsAndRetriesTheChosenFilter(@TempDir Path folder) throws Exception {
        final String file = folder.resolve("retry.db").toString();
        final var campus = accounts(file);
        seed(campus, "open", "study", STUDY);
        campus.createEventDataAccess().saveEvent(new Event("past", "gaming", OBSERVER, GAMES, "", 4,
                NOW.minusSeconds(3600)));
        final var setup = new FutureTask<>(() -> {
            final var shell = open(campus, ACTOR);
            filter(shell).setSelectedIndex(0);
            final var table = find(shell, JTable.class, item -> true);
            assertEquals(2, table.getRowCount());
            table.setRowSelectionInterval(0, 0);
            return shell;
        });
        SwingUtilities.invokeAndWait(setup);
        final var shell = setup.get();
        executeSql(file, "ALTER TABLE activity_views RENAME TO unavailable_views");
        SwingUtilities.invokeAndWait(() -> {
            assertFailedRefresh(shell);
            filter(shell).setSelectedIndex(0);
            assertEquals(2, find(shell, JTable.class, item -> true).getRowCount());
            assertEquals(GAMES, firstEvent(shell));
            assertFailedRefresh(shell);
        });
        executeSql(file, "ALTER TABLE unavailable_views RENAME TO activity_views");
        SwingUtilities.invokeAndWait(() -> {
            find(shell, JButton.class, item -> "Refresh".equals(item.getText())).doClick();
            assertEquals(1, find(shell, JTable.class, item -> true).getRowCount());
            assertEquals(STUDY, firstEvent(shell));
            assertEquals(RECOMMENDED, filter(shell).getSelectedItem().toString());
            assertNull(search(shell, JLabel.class, item -> item.getText().contains("Could not load")));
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
            filter(shell).setSelectedIndex(0);
            assertEquals(0, find(shell, JTable.class, item -> true).getRowCount());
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
            filter(shell).setSelectedIndex(0);
            assertEquals(STUDY, firstEvent(shell));
            return shell;
        });
        SwingUtilities.invokeAndWait(setup);
        final var shell = setup.get();
        executeSql(file, "ALTER TABLE events RENAME TO unavailable_events");

        SwingUtilities.invokeAndWait(() -> {
            find(shell, JButton.class, button -> "Refresh".equals(button.getText())).doClick();
            assertEquals(1, find(shell, JTable.class, item -> true).getRowCount());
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

    private static void tryLastSeat(MainShellView shell) {
        assertEquals(STUDY, firstEvent(shell));
        final var table = find(shell, JTable.class, item -> true);
        table.setRowSelectionInterval(0, 0);
        find(shell, JButton.class, button -> "Join event".equals(button.getText())).doClick();
        assertEquals(0, table.getRowCount());
    }

    private static void verifyAccountSwitch(DataAccessBundle campus) {
        final var session = new SessionViewModel();
        session.setState(SessionState.loggedIn(ACTOR, ACTOR, ACTOR));
        final var shell = open(campus, session);
        final var table = find(shell, JTable.class, item -> true);
        table.setRowSelectionInterval(0, 0);
        find(shell, JTextArea.class, area -> area.getText().contains("Why this event?"));

        session.setState(SessionState.loggedIn(OBSERVER, OBSERVER, OBSERVER));
        session.firePropertyChanged();
        assertEquals(0, table.getRowCount());
        assertNull(search(shell, JTextArea.class, area -> area.getText().contains("Why this event?")));
    }

    private static void executeSql(String file, String sql) throws SQLException {
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + file);
                var statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    private static void assertFailedRefresh(MainShellView shell) {
        filter(shell).setSelectedIndex(1);
        final var table = find(shell, JTable.class, item -> true);
        assertEquals(0, table.getRowCount(), "Do not leave the ordinary feed under the Recommended filter");
        assertEquals(-1, table.getSelectedRow());
        assertFalse(find(shell, JButton.class, item -> "Join event".equals(item.getText())).isEnabled());
        assertEquals(RECOMMENDED, filter(shell).getSelectedItem().toString());
        find(shell, JLabel.class, item -> item.getText().contains("Could not load"));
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

    private static void joinThroughFeed(DataAccessBundle campus) {
        final var shell = open(campus, ACTOR);
        final var table = find(shell, JTable.class, item -> true);
        assertEquals(GAMES, table.getValueAt(0, 2));
        table.setRowSelectionInterval(2, 2);
        assertTrue(find(shell, JTextArea.class, area -> area.getText().contains(REGISTER)).getText()
                .contains("Open event in Study"));
        find(shell, JButton.class, button -> "Join event".equals(button.getText())).doClick();
        assertEquals(2, table.getRowCount());
        assertEquals(STUDY, table.getValueAt(0, 2));
        table.setRowSelectionInterval(0, 0);
        assertTrue(find(shell, JTextArea.class, area -> area.getText().contains(STUDY)).getText()
                .contains("fits topics you have explored"));
    }

    static Object firstEvent(MainShellView shell) {
        return find(shell, JTable.class, item -> true).getValueAt(0, 2);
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
        feature.wire(campus, CLOCK, AppBuilder.TORONTO_ZONE);
        find(shell, JButton.class, button -> "Community".equals(button.getText())).doClick();
        filter(shell).setSelectedIndex(1);
        return shell;
    }

    private static JComboBox<?> filter(MainShellView shell) {
        return find(shell, JComboBox.class, box -> {
            return box.getItemCount() > 1 && RECOMMENDED.equals(box.getItemAt(1).toString());
        });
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
