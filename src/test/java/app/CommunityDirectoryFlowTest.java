package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import data_access.social.ImpressionStore;
import entity.ActivityEvidence.Kind;
import entity.CommonUserFactory;
import entity.Event;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;
import view.CommunityEventsView;
import view.CommunityReadingTime;
import view.MainShellView;

class CommunityDirectoryFlowTest {
    private static final String ACTOR = "student";
    private static final String FIND = "Find communities";
    private static final String BROWSE = "Browse events";
    private static final String FOOD = "Food";
    private static final String STUDY = "Study";
    private static final Instant NOW = Instant.parse("2026-12-01T15:00:00Z");

    @Test
    void signedInCommunityTabRanksAndOpensTheMatchingEventFeed(@TempDir Path directory) throws Exception {
        final var campus = new SqliteDataAccessBundle(directory.resolve("campus.db").toString());
        assertTrue(campus.signupDataAccess().saveUser(new CommonUserFactory().create(ACTOR, ACTOR, "hash")));
        campus.socialTransactions().transact(true, rows -> {
            rows.updateProfile(ACTOR, "", Set.of("study"));
            return null;
        });
        campus.createEventDataAccess().saveEvent(new Event("review", "study", ACTOR, "Exam review", "", 2,
                NOW.plusSeconds(3600)));
        SwingUtilities.invokeAndWait(() -> checkNavigation(campus));
    }

    @Test
    void signingUpAfterAnotherStudentLeavesTheDirectoryUsesNewlySavedInterests(@TempDir Path directory)
            throws Exception {
        final var campus = new SqliteDataAccessBundle(directory.resolve("registration.db").toString());
        final String second = "second";
        for (String id : List.of(ACTOR, second)) {
            assertTrue(campus.signupDataAccess().saveUser(new CommonUserFactory().create(id, id, "hash")));
        }
        SwingUtilities.invokeAndWait(() -> checkNewRegistration(campus, second));
    }

    private static void checkNewRegistration(SqliteDataAccessBundle campus, String second) {
        final var screen = new Screen(campus, NOW);
        SocialFeature.install(screen.shell, screen.session, campus, Clock.fixed(NOW, ZoneOffset.UTC));
        screen.directory();
        screen.session.setState(SessionState.loggedOut());
        screen.session.firePropertyChanged();
        screen.session.setState(SessionState.loggedIn(second, second, second));
        screen.session.firePropertyChanged();
        for (String answer : List.of("Meet new friends", "sports", "Small group")) {
            find(screen.shell, JCheckBox.class, box -> answer.equals(box.getText())).doClick();
        }
        final var visibility = find(screen.shell, JComboBox.class, box -> {
            return box.getItemCount() > 0 && "Public card + buddy matching".equals(box.getItemAt(0));
        });
        choose(visibility, "Private card");
        button(screen.shell, "Save matching profile").doClick();

        final var feed = find(screen.shell, CommunityEventsView.class, item -> true);
        assertTrue(feed.isVisible(), "Signing out must close the previous student's directory.");
        final var suggestions = screen.directory();
        assertEquals("Sports", suggestions.getValueAt(0, 0));
        assertEquals("Matches one of your selected interests.", suggestions.getValueAt(0, 1));
    }

    @Test
    void restoringAnEventSelectionStillCreditsTheDeliberatelyOpenedCommunity(@TempDir Path directory) throws Exception {
        final var campus = new SqliteDataAccessBundle(directory.resolve("selected.db").toString());
        assertTrue(campus.signupDataAccess().saveUser(new CommonUserFactory().create(ACTOR, ACTOR, "hash")));
        campus.createEventDataAccess().saveEvent(new Event("study-selection", "study", ACTOR, "Reading group", "", 2,
                NOW.plusSeconds(3600)));
        SwingUtilities.invokeAndWait(() -> {
            final var screen = new Screen(campus, NOW);
            final var feed = find(screen.shell, CommunityEventsView.class, Component::isVisible);
            final var events = find(feed, JTable.class, item -> true);
            events.setRowSelectionInterval(0, 0);
            screen.open(screen.directory(), STUDY);
            assertEquals(0, events.getSelectedRow());
            screen.reading.read();
        });
        final var visits = campus.socialTransactions().transact(false, rows -> rows.activityHistory(ACTOR, NOW));
        assertEquals(1, visits.size());
        assertEquals(Kind.COMMUNITY_VIEW, visits.get(0).getKind());
        assertEquals("study", visits.get(0).getSubjectId());
    }

    @Test
    void dropdownRefreshAndDirectoryReturnKeepCommunityVisitsDistinct(@TempDir Path directory) throws Exception {
        final var campus = new SqliteDataAccessBundle(directory.resolve("dropdown.db").toString());
        assertTrue(campus.signupDataAccess().saveUser(new CommonUserFactory().create(ACTOR, ACTOR, "hash")));
        SwingUtilities.invokeAndWait(() -> checkDropdown(campus));
        final var visits = campus.socialTransactions().transact(false, rows -> rows.activityHistory(ACTOR, NOW));
        assertEquals(1, visits.size());
        assertEquals("study", visits.get(0).getSubjectId());
    }

    private static void checkDropdown(SqliteDataAccessBundle campus) {
        final var screen = new Screen(campus, NOW);
        final var feed = find(screen.shell, CommunityEventsView.class, Component::isVisible);
        final var combo = find(feed, JComboBox.class,
                item -> "All communities".equals(String.valueOf(item.getSelectedItem())));
        final List<Object> shown = new ArrayList<>();
        feed.addPropertyChangeListener(CommunityEventsView.COMMUNITY_SHOWN, event -> shown.add(event.getNewValue()));
        choose(combo, FOOD);
        screen.directory();
        button(screen.shell, "Back to events").doClick();
        screen.reading.read();
        choose(combo, STUDY);
        screen.reading.read();
        assertEquals(List.of("food", "food", "study"), shown);
        choose(combo, "Recommended for you");
        screen.reading.read();
        choose(combo, "All communities");
        screen.reading.read();
    }

    private static void choose(JComboBox<?> combo, String name) {
        int index = 0;
        while (index < combo.getItemCount() && !name.equals(combo.getItemAt(index).toString())) {
            index++;
        }
        assertTrue(index < combo.getItemCount(), "Missing filter: " + name);
        combo.setSelectedIndex(index);
    }

    private static void checkNavigation(SqliteDataAccessBundle campus) {
        final var screen = new Screen(campus, NOW);
        final JTable table = screen.directory();
        assertEquals(STUDY, table.getValueAt(0, 0));
        assertEquals("Matches one of your selected interests.", table.getValueAt(0, 1));
        screen.open(table, STUDY);
        final var feed = find(screen.shell, CommunityEventsView.class, Component::isVisible);
        find(feed, JComboBox.class, item -> STUDY.equals(String.valueOf(item.getSelectedItem())));
        final JTable events = find(feed, JTable.class, item -> true);
        assertEquals(1, events.getRowCount());
        assertEquals("Exam review", events.getValueAt(0, 2));
        events.setRowSelectionInterval(0, 0);
        events.dispatchEvent(new MouseEvent(events, MouseEvent.MOUSE_RELEASED, 0, 0, 1, 1,
                1, false, MouseEvent.BUTTON1));
        screen.reading.read();
        final var visits = campus.socialTransactions().transact(false, rows -> rows.activityHistory(ACTOR, NOW));
        assertTrue(visits.isEmpty(), "Opening an event ends time spent browsing its community.");
        assertEquals(0, new ImpressionStore(campus.socialTransactions()).count(ACTOR, Surface.COMMUNITY));
    }

    @Test
    void twoDaysOfReadingMoveStudyAheadOfFoodWhileBackgroundTimeChangesNothing(@TempDir Path directory)
            throws Exception {
        final String file = directory.resolve("visits.db").toString();
        final var firstLaunch = new SqliteDataAccessBundle(file);
        assertTrue(firstLaunch.signupDataAccess().saveUser(new CommonUserFactory().create(ACTOR, ACTOR, "hash")));
        SwingUtilities.invokeAndWait(() -> firstDay(new Screen(firstLaunch, NOW)));
        final var secondLaunch = new SqliteDataAccessBundle(file);
        final Instant nextDay = NOW.plusSeconds(TimeUnit.DAYS.toSeconds(1));
        SwingUtilities.invokeAndWait(() -> secondDay(new Screen(secondLaunch, nextDay)));
        final var reloaded = new SqliteDataAccessBundle(file);
        final var visits = reloaded.socialTransactions().transact(false, rows -> rows.activityHistory(ACTOR, nextDay));
        assertEquals(3, visits.size());
        assertTrue(visits.stream().noneMatch(visit -> "sports".equals(visit.getSubjectId())));
        SwingUtilities.invokeAndWait(() -> {
            final var screen = new Screen(reloaded, nextDay);
            assertEquals(STUDY, screen.directory().getValueAt(0, 0));
        });
    }

    private static void firstDay(Screen screen) {
        final JTable cold = screen.directory();
        assertEquals("Chill", cold.getValueAt(0, 0));
        screen.open(cold, FOOD);
        screen.reading.read();
        screen.open(screen.directory(), STUDY);
        screen.reading.read();
        final JTable ranked = screen.directory();
        assertEquals(FOOD, ranked.getValueAt(0, 0));
        assertEquals("Fits topics you have explored.", ranked.getValueAt(0, 1));
    }

    private static void secondDay(Screen screen) {
        final JTable prior = screen.directory();
        assertEquals(FOOD, prior.getValueAt(0, 0));
        screen.open(prior, "Sports");
        screen.reading.setForeground(false);
        screen.reading.read();
        screen.reading.setForeground(true);
        final JTable unchanged = screen.directory();
        assertEquals(FOOD, unchanged.getValueAt(0, 0));
        screen.open(unchanged, STUDY);
        screen.reading.read();
        assertEquals(STUDY, screen.directory().getValueAt(0, 0));
    }

    private static JButton button(Container root, String text) {
        return find(root, JButton.class, item -> text.equals(item.getText()));
    }

    private static <T extends Component> T find(Container root, Class<T> type, Predicate<T> predicate) {
        final var queue = new ArrayDeque<Component>(List.of(root));
        while (!queue.isEmpty()) {
            final Component item = queue.remove();
            if (type.isInstance(item) && predicate.test(type.cast(item))) {
                return type.cast(item);
            }
            if (item instanceof Container) {
                queue.addAll(Arrays.asList(((Container) item).getComponents()));
            }
        }
        throw new AssertionError("Missing control: " + type.getSimpleName());
    }

    private static final class Screen {
        private final SessionViewModel session = new SessionViewModel();
        private final MainShellView shell = new MainShellView(session);
        private final CommunityReadingTime reading;

        private Screen(SqliteDataAccessBundle campus, Instant now) {
            final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
            final var feature = new CommunityFeature(shell, session);
            feature.wire(campus, clock, AppBuilder.TORONTO_ZONE);
            final var feed = find(shell, CommunityEventsView.class, item -> true);
            final var history = new RecommendationHistoryFeature(campus, clock);
            reading = new CommunityReadingTime(feed, session, history.views());
            new CommunityFeedVisits(feed, session, reading.getTracking());
            session.setState(SessionState.loggedIn(ACTOR, ACTOR, "Student"));
            session.firePropertyChanged();
        }

        private JTable directory() {
            button(shell, FIND).doClick();
            return find(shell, JTable.class, item -> "Community".equals(item.getColumnName(0)));
        }

        private void open(JTable table, String name) {
            int selected = -1;
            for (int index = 0; index < table.getRowCount(); index++) {
                if (name.equals(table.getValueAt(index, 0))) {
                    selected = index;
                }
            }
            assertTrue(selected >= 0);
            table.setRowSelectionInterval(selected, selected);
            button(shell, BROWSE).doClick();
        }
    }
}
