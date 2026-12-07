package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import app.SqliteDataAccessBundle;
import entity.CommonUserFactory;
import entity.TimeWindow;
import entity.User;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.check_conflicts.CheckConflictsController;
import interface_adapter.check_conflicts.CheckConflictsPresenter;
import interface_adapter.check_conflicts.CheckConflictsViewModel;
import interface_adapter.class_times.ClassTimesController;
import interface_adapter.class_times.ClassTimesPresenter;
import interface_adapter.class_times.ClassTimesViewModel;
import use_case.check_conflicts.CheckConflictsInteractor;
import use_case.check_conflicts.ConflictEvent;
import use_case.check_conflicts.ConflictEventSource;
import use_case.edit_class_times.ClassTimesDataAccessInterface;
import use_case.edit_class_times.ClassTimesInteractor;

/** Exercises save followed immediately by Join using persistent class times and a controlled worker. */
class ConflictJoinOrderingTest {
    private static final String OWNER = "student-one";
    private static final String EVENT_ID = "event-one";
    private static final String MONDAY = "CSC207H1F LEC0101 | MONDAY | 10:00 | 11:00 | 2026-09-01 | 2026-12-07";
    private static final String TUESDAY = MONDAY.replace("MONDAY", "TUESDAY");
    private static final ZoneId ZONE = ZoneId.of("America/Toronto");
    private static final Instant START = Instant.parse("2026-12-07T15:30:00Z");

    @TempDir
    Path directory;

    @Test
    void immediateJoinWaitsForSaveAndChecksUpdatedSqliteTimetable()
            throws InterruptedException, InvocationTargetException {
        final Fixture fixture = new Fixture(directory);
        fixture.completeNext();
        fixture.saveAndCheck(MONDAY);
        assertEquals(TUESDAY, fixture.store.load(OWNER));
        assertEquals(0, fixture.reads.get());
        assertEquals(0, fixture.finished.get());
        fixture.completeNext();
        assertEquals(MONDAY, fixture.store.load(OWNER));
        fixture.completeNext();
        fixture.completeNext();
        assertEquals(1, fixture.reads.get());
        assertTrue(fixture.sawConflict.get());
        assertTrue(fixture.dialogOnEventThread.get());
        assertFalse(fixture.readOnEventThread.get());
        assertEquals(1, fixture.finished.get());
        assertFalse(fixture.approved.get());
    }

    @Test
    void failedSaveDoesNotReadOldTimetableOrAllowJoin() throws InterruptedException, InvocationTargetException {
        final Fixture fixture = new Fixture(directory);
        fixture.completeNext();
        fixture.saveAndCheck("invalid timetable");
        fixture.completeNext();
        fixture.completeNext();
        assertEquals(TUESDAY, fixture.store.load(OWNER));
        assertEquals(0, fixture.reads.get());
        assertTrue(fixture.sawError.get());
        assertEquals(1, fixture.finished.get());
        assertFalse(fixture.approved.get());
        assertTrue(fixture.tasks.isEmpty());
    }

    @Test
    void staleSelectionCannotOpenDialogOrJoin() throws InterruptedException, InvocationTargetException {
        final Fixture fixture = new Fixture(directory);
        fixture.completeNext();
        SwingUtilities.invokeAndWait(fixture::check);
        SwingUtilities.invokeAndWait(() -> {
            fixture.current.set(false);
        });
        fixture.completeNext();
        assertEquals(1, fixture.finished.get());
        assertFalse(fixture.approved.get());
        assertEquals(0, fixture.dialogs.get());
    }

    @Test
    void failedSqliteWriteBlocksJoinEvenAfterStorageRecovers() throws Exception {
        final Fixture fixture = new Fixture(directory);
        fixture.completeNext();
        executeSql(directory, "ALTER TABLE class_times RENAME TO unavailable_times");
        fixture.saveAndCheck(MONDAY);
        fixture.completeNext();
        executeSql(directory, "ALTER TABLE unavailable_times RENAME TO class_times");
        fixture.completeNext();
        assertEquals(TUESDAY, fixture.store.load(OWNER));
        assertEquals(0, fixture.reads.get());
        assertTrue(fixture.sawError.get());
        assertEquals(1, fixture.finished.get());
        assertFalse(fixture.approved.get());
    }

    @Test
    void logoutWhileCheckIsPendingSuppressesOldAccountResult()
            throws InterruptedException, InvocationTargetException {
        final Fixture fixture = new Fixture(directory);
        fixture.completeNext();
        SwingUtilities.invokeAndWait(fixture::check);
        SwingUtilities.invokeAndWait(() -> {
            fixture.session.setState(SessionState.loggedOut());
            fixture.session.firePropertyChanged();
        });
        fixture.completeNext();
        assertEquals(1, fixture.finished.get());
        assertFalse(fixture.approved.get());
        assertEquals(0, fixture.dialogs.get());
    }

    private static void executeSql(Path directory, String sql) throws SQLException {
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + directory.resolve("ordering.db"));
                var statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    private static Component find(Component component, String name) {
        Component found = null;
        if (name.equals(component.getName())) {
            found = component;
        }
        else if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                if (found == null) {
                    found = find(child, name);
                }
            }
        }
        return found;
    }

    private static ClassTimesDataAccessInterface createStore(Path folder) {
        final SqliteDataAccessBundle bundle = new SqliteDataAccessBundle(folder.resolve("ordering.db").toString());
        final User user = new CommonUserFactory().create(OWNER, "student", bundle.passwordHasher().hash("secret1"));
        assertTrue(bundle.signupDataAccess().saveUser(user));
        final ClassTimesDataAccessInterface store = bundle.classTimesDataAccess();
        store.save(OWNER, TUESDAY);
        return store;
    }

    private static final class Fixture {
        private final SessionViewModel session = new SessionViewModel();
        private final ClassTimesDataAccessInterface store;
        private final Deque<Runnable> tasks = new ArrayDeque<>();
        private final AtomicBoolean current = new AtomicBoolean(true);
        private final AtomicBoolean sawConflict = new AtomicBoolean();
        private final AtomicBoolean sawError = new AtomicBoolean();
        private final AtomicBoolean approved = new AtomicBoolean();
        private final AtomicBoolean readOnEventThread = new AtomicBoolean();
        private final AtomicBoolean dialogOnEventThread = new AtomicBoolean();
        private final AtomicInteger reads = new AtomicInteger();
        private final AtomicInteger finished = new AtomicInteger();
        private final AtomicInteger dialogs = new AtomicInteger();
        private ClassTimesPanel panel;
        private ConflictJoinPrompt prompt;

        private Fixture(Path directory) throws InterruptedException, InvocationTargetException {
            store = createStore(directory);
            SwingUtilities.invokeAndWait(this::build);
        }

        private void build() {
            session.setState(SessionState.loggedIn(OWNER, "student", "Student"));
            final ClassTimesViewModel timetable = new ClassTimesViewModel();
            final ClassTimesInteractor editor = new ClassTimesInteractor(store,
                    new ClassTimesPresenter(timetable, session, SwingUtilities::invokeLater));
            panel = new ClassTimesPanel(timetable, session, new ClassTimesController(editor), tasks::addLast);
            final CheckConflictsViewModel result = new CheckConflictsViewModel();
            final CheckConflictsInteractor checker = new CheckConflictsInteractor(new Events(), userId -> {
                reads.incrementAndGet();
                readOnEventThread.set(SwingUtilities.isEventDispatchThread());
                return store.load(userId);
            }, new CheckConflictsPresenter(result::setState), ZONE);
            prompt = new ConflictJoinPrompt(new CheckConflictsController(checker), result, (parent, state) -> {
                dialogs.incrementAndGet();
                dialogOnEventThread.set(SwingUtilities.isEventDispatchThread());
                sawConflict.set(!state.getConflicts().isEmpty());
                sawError.set(!state.getError().isEmpty());
                return false;
            }, panel, tasks::addLast);
        }

        private void saveAndCheck(String draft) throws InterruptedException, InvocationTargetException {
            SwingUtilities.invokeAndWait(() -> {
                ((JTextArea) find(panel, "classTimesEditor")).setText(draft);
                ((JButton) find(panel, "saveClassTimes")).doClick(0);
                check();
            });
        }

        private void check() {
            final SessionState expected = session.getState();
            prompt.confirmAsync(panel, OWNER, EVENT_ID, () -> current.get() && session.getState() == expected,
                    answer -> {
                        assertTrue(SwingUtilities.isEventDispatchThread());
                        approved.set(answer);
                        finished.incrementAndGet();
                    });
        }

        private void completeNext() throws InterruptedException, InvocationTargetException {
            tasks.removeFirst().run();
            SwingUtilities.invokeAndWait(() -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
            });
        }
    }

    private static final class Events implements ConflictEventSource {
        @Override
        public Optional<ConflictEvent> findTarget(String eventId) {
            return Optional.of(new ConflictEvent(eventId, "Study", new TimeWindow(START, null)));
        }

        @Override
        public List<ConflictEvent> findJoinedCandidates(String userId, ConflictEvent target) {
            return List.of();
        }
    }
}
