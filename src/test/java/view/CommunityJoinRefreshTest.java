package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import entity.Event;
import entity.TimeWindow;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.check_conflicts.CheckConflictsController;
import interface_adapter.check_conflicts.CheckConflictsPresenter;
import interface_adapter.check_conflicts.CheckConflictsViewModel;
import interface_adapter.class_times.ClassTimesController;
import interface_adapter.class_times.ClassTimesPresenter;
import interface_adapter.class_times.ClassTimesViewModel;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.JoinEventController;
import use_case.browse_events.BrowseEventsOutputData.EventItem;
import use_case.check_conflicts.CheckConflictsInteractor;
import use_case.check_conflicts.ConflictEvent;
import use_case.check_conflicts.ConflictEventSource;
import use_case.edit_class_times.ClassTimesDataAccessInterface;
import use_case.edit_class_times.ClassTimesInteractor;

class CommunityJoinRefreshTest {
    private static final String OWNER = "student-one";
    private static final String EVENT_ID = "event-one";
    private static final Instant START = Instant.parse("2026-12-07T15:30:00Z");
    private static final String MONDAY = "CSC207H1F LEC0101 | MONDAY | 10:00 | 11:00 | 2026-09-01 | 2026-12-07";
    private static final String TUESDAY = MONDAY.replace("MONDAY", "TUESDAY");
    private static final ZoneId ZONE = ZoneId.of("America/Toronto");
    private static final String CANCELED = "Join canceled because the account or selected activity changed.";

    @Test
    void refreshAndProfileUpdateDuringConfirmationStillAllowJoin() throws Exception {
        final Fixture fixture = new Fixture(MONDAY, false);
        fixture.clickJoin();
        assertEquals(1, fixture.dialogs.get());
        assertEquals(1, fixture.joins.get());
    }

    @Test
    void changedSelectionDuringConfirmationReportsCanceledJoin() throws Exception {
        final Fixture fixture = new Fixture(MONDAY, true);
        fixture.clickJoin();
        assertEquals(1, fixture.dialogs.get());
        assertEquals(0, fixture.joins.get());
        SwingUtilities.invokeAndWait(() -> {
            final JLabel feedback = SwingTestSupport.find(fixture.view, JLabel.class,
                    label -> CANCELED.equals(label.getText()));
            assertTrue(feedback.isVisible());
        });
    }

    @Test
    void savedNonConflictingTimetableWithUnknownEventEndJoinsWithoutDialog() throws Exception {
        final Fixture fixture = new Fixture(TUESDAY, false);
        fixture.clickJoin();
        assertEquals(0, fixture.dialogs.get());
        assertEquals(1, fixture.joins.get());
    }

    @Test
    void emptyTimetableStillShowsConfirmation() throws Exception {
        final Fixture fixture = new Fixture("", false);
        fixture.clickJoin();
        assertEquals(1, fixture.dialogs.get());
        assertEquals(1, fixture.joins.get());
    }

    private static final class Fixture {
        private final SessionViewModel session = new SessionViewModel();
        private final CommunityEventsViewModel model = new CommunityEventsViewModel();
        private final Deque<Runnable> tasks = new ArrayDeque<>();
        private final AtomicInteger dialogs = new AtomicInteger();
        private final AtomicInteger joins = new AtomicInteger();
        private CommunityEventsView view;

        private Fixture(String schedule, boolean changeSelection) throws Exception {
            SwingUtilities.invokeAndWait(() -> {
                build(schedule, changeSelection);
            });
            completeNext();
        }

        private void build(String schedule, boolean changeSelection) {
            session.setState(SessionState.loggedIn(OWNER, OWNER, OWNER));
            view = new CommunityEventsView(model, session);
            view.setConflictJoinPrompt(PromptFactory.create(schedule, session, tasks::addLast,
                    () -> approve(changeSelection)));
            view.setJoinEventController(new JoinEventController(input -> joins.incrementAndGet()));
            view.selectEvent(EVENT_ID);
            render();
        }

        private boolean approve(boolean changeSelection) {
            dialogs.incrementAndGet();
            if (changeSelection) {
                view.openDirectory();
            }
            else {
                session.setState(session.getState().withDisplayName("Updated name"));
                session.firePropertyChanged();
                render();
            }
            return true;
        }

        private void render() {
            final Event event = new Event(EVENT_ID, "study", "host", "Reading group", "", 2, START);
            final EventRow row = new EventRow(new EventItem(event, "Study", "Host", 0, false, true), "Monday");
            model.getState().setEvents(List.of(row));
            model.firePropertyChanged();
        }

        private void clickJoin() throws Exception {
            SwingUtilities.invokeAndWait(() -> {
                final JButton button = SwingTestSupport.find(view, JButton.class,
                        item -> "Join event".equals(item.getText()));
                assertTrue(button.isEnabled());
                button.doClick(0);
            });
            completeNext();
        }

        private void completeNext() throws Exception {
            tasks.removeFirst().run();
            SwingUtilities.invokeAndWait(() -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
            });
        }
    }

    private static final class PromptFactory {
        private PromptFactory() {
        }

        private static ConflictJoinPrompt create(String schedule, SessionViewModel session, Executor worker,
                BooleanSupplier decision) {
            final ClassTimesViewModel timetable = new ClassTimesViewModel();
            final ClassTimesInteractor editor = new ClassTimesInteractor(new Timetable(schedule),
                    new ClassTimesPresenter(timetable, session, SwingUtilities::invokeLater));
            final ClassTimesPanel panel = new ClassTimesPanel(timetable, session,
                    new ClassTimesController(editor), worker);
            final CheckConflictsViewModel result = new CheckConflictsViewModel();
            final CheckConflictsInteractor checker = new CheckConflictsInteractor(new Events(), userId -> schedule,
                    new CheckConflictsPresenter(result::setState), ZONE);
            return new ConflictJoinPrompt(new CheckConflictsController(checker), result,
                    (parent, state) -> decision.getAsBoolean(), panel, worker);
        }
    }

    private static final class Timetable implements ClassTimesDataAccessInterface {
        private final String schedule;

        private Timetable(String schedule) {
            this.schedule = schedule;
        }

        @Override
        public String load(String userId) {
            return schedule;
        }

        @Override
        public void save(String userId, String text) {
            throw new UnsupportedOperationException("No writes expected.");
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
