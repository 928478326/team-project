package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.class_times.ClassTimesController;
import interface_adapter.class_times.ClassTimesPresenter;
import interface_adapter.class_times.ClassTimesViewModel;
import use_case.edit_class_times.ClassTimesDataAccessInterface;
import use_case.edit_class_times.ClassTimesInteractor;

/** Exercises the actual timetable editor with controlled background operations. */
class ClassTimesPanelTest {
    private static final String OWNER = "user-one";
    private static final String OTHER = "user-two";
    private static final String SAVED = "CSC207H1F LEC0101 | MONDAY | 10:00 | 11:00 | 2026-09-01 | 2026-12-07";
    private static final String DRAFT = SAVED.replace("11:00", "12:00");
    private static final long TIMEOUT_SECONDS = 5L;

    @Test
    void failedReloadPreservesDraftAndDisablesSave() throws InterruptedException, InvocationTargetException {
        final Fixture fixture = new Fixture();
        fixture.completeNext();
        fixture.store.failLoad = true;
        SwingUtilities.invokeAndWait(() -> {
            fixture.editor.setText(DRAFT);
            fixture.reload.doClick(0);
        });
        fixture.completeNext();
        fixture.store.failLoad = false;
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(DRAFT, fixture.editor.getText());
            assertFalse(fixture.save.isEnabled());
            fixture.save.doClick(0);
            assertTrue(fixture.reload.isEnabled());
        });
        assertEquals(SAVED, fixture.store.saved);
        assertTrue(fixture.tasks.isEmpty());
        SwingUtilities.invokeAndWait(() -> {
            fixture.reload.doClick(0);
        });
        fixture.completeNext();
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(fixture.save.isEnabled());
            assertEquals(SAVED, fixture.editor.getText());
            fixture.editor.setText("");
            fixture.save.doClick(0);
        });
        fixture.completeNext();
        assertEquals("", fixture.store.saved);
    }

    @Test
    void successfulBlankLoadEnablesSaveButFailedInitialLoadDoesNot()
            throws InterruptedException, InvocationTargetException {
        final Fixture fixture = new Fixture();
        fixture.store.failLoad = true;
        fixture.completeNext();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("", fixture.editor.getText());
            assertFalse(fixture.save.isEnabled());
            assertTrue(fixture.reload.isEnabled());
        });
        fixture.store.failLoad = false;
        fixture.store.saved = "";
        SwingUtilities.invokeAndWait(() -> {
            fixture.reload.doClick(0);
        });
        fixture.completeNext();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("", fixture.editor.getText());
            assertTrue(fixture.save.isEnabled());
        });
    }

    @Test
    void blockedSaveLeavesEdtResponsiveAndIgnoresOldAccountResult()
            throws InterruptedException, InvocationTargetException {
        final Fixture fixture = new Fixture();
        fixture.completeNext();
        fixture.store.blockSave = true;
        SwingUtilities.invokeAndWait(() -> {
            fixture.editor.setText(DRAFT);
            fixture.save.doClick(0);
            assertFalse(fixture.save.isEnabled());
        });
        final Runnable saveTask = fixture.tasks.removeFirst();
        final CompletableFuture<Void> write = CompletableFuture.runAsync(saveTask);
        final CountDownLatch uiEvent = new CountDownLatch(1);
        try {
            assertTrue(fixture.store.writeStarted.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
            SwingUtilities.invokeLater(() -> {
                fixture.signIn(OTHER);
                uiEvent.countDown();
            });
            assertTrue(uiEvent.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
            assertFalse(write.isDone());
        }
        finally {
            fixture.store.releaseWrite.countDown();
        }
        write.join();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("", fixture.editor.getText());
            assertFalse(fixture.save.isEnabled());
        });
        fixture.completeNext();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("", fixture.editor.getText());
            assertTrue(fixture.save.isEnabled());
            assertTrue(fixture.updatesOnEdt.get());
        });
        assertFalse(fixture.store.writeOnEdt.get());
        assertEquals(OWNER, fixture.store.writtenOwner);
        assertEquals(DRAFT, fixture.store.saved);
    }

    @Test
    void addsAndRemovesWeeklyMeetingsUsingTheForm() throws Exception {
        final Fixture fixture = new Fixture();
        fixture.completeNext();
        SwingUtilities.invokeAndWait(() -> {
            replaceMeeting(fixture.editor);
            field(fixture.editor, "Course and section").setText("CSC207H1F LEC0101");
            field(fixture.editor, "From").setText("10:00");
            field(fixture.editor, "Until").setText("11:00");
            field(fixture.editor, "First date").setText("2026-09-01");
            field(fixture.editor, "Last date").setText("2026-12-07");
            SwingTestSupport.find(fixture.editor, JComboBox.class, box -> true).setSelectedItem("Friday");
            fixture.save.doClick();
        });
        fixture.completeNext();
        assertEquals(SAVED.replace("MONDAY", "FRIDAY"), fixture.store.saved);
    }

    private static void replaceMeeting(ClassTimesEditor editor) {
        SwingTestSupport.find(editor, JButton.class, button -> "Remove".equals(button.getText())).doClick();
        SwingTestSupport.find(editor, JButton.class, button -> "Add class".equals(button.getText())).doClick();
    }

    private static JTextField field(ClassTimesEditor editor, String label) {
        return SwingTestSupport.find(editor, JTextField.class,
                input -> label.equals(input.getAccessibleContext().getAccessibleName()));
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

    private static final class Fixture {
        private final SessionViewModel session = new SessionViewModel();
        private final ClassTimesViewModel model = new ClassTimesViewModel();
        private final Store store = new Store();
        private final Deque<Runnable> tasks = new ArrayDeque<>();
        private final AtomicBoolean updatesOnEdt = new AtomicBoolean(true);
        private ClassTimesEditor editor;
        private JButton save;
        private JButton reload;

        private Fixture() throws InterruptedException, InvocationTargetException {
            SwingUtilities.invokeAndWait(this::build);
        }

        private void build() {
            model.addPropertyChangeListener(event -> {
                if (!SwingUtilities.isEventDispatchThread()) {
                    updatesOnEdt.set(false);
                }
            });
            signIn(OWNER);
            final ClassTimesInteractor interactor = new ClassTimesInteractor(store,
                    new ClassTimesPresenter(model, session, SwingUtilities::invokeLater));
            final ClassTimesPanel panel = new ClassTimesPanel(model, session, new ClassTimesController(interactor),
                    tasks::addLast);
            editor = (ClassTimesEditor) find(panel, "classTimesEditor");
            save = (JButton) find(panel, "saveClassTimes");
            reload = (JButton) find(panel, "reloadClassTimes");
        }

        private void signIn(String userId) {
            session.setState(SessionState.loggedIn(userId, userId, userId));
            session.firePropertyChanged();
        }

        private void completeNext() throws InterruptedException, InvocationTargetException {
            tasks.removeFirst().run();
            SwingUtilities.invokeAndWait(this::verifyUpdatesOnEdt);
        }

        private void verifyUpdatesOnEdt() {
            assertTrue(updatesOnEdt.get());
        }
    }

    private static final class Store implements ClassTimesDataAccessInterface {
        private final CountDownLatch writeStarted = new CountDownLatch(1);
        private final CountDownLatch releaseWrite = new CountDownLatch(1);
        private final AtomicBoolean writeOnEdt = new AtomicBoolean(false);
        private String saved = SAVED;
        private String writtenOwner = "";
        private boolean failLoad;
        private boolean blockSave;

        @Override
        public String load(String userId) {
            if (failLoad) {
                throw new IllegalStateException("offline");
            }
            String text = "";
            if (OWNER.equals(userId)) {
                text = saved;
            }
            return text;
        }

        @Override
        public void save(String userId, String text) {
            writeOnEdt.set(SwingUtilities.isEventDispatchThread());
            if (blockSave) {
                writeStarted.countDown();
                awaitRelease();
            }
            writtenOwner = userId;
            saved = text;
        }

        private void awaitRelease() {
            try {
                if (!releaseWrite.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out waiting for test write release.");
                }
            }
            catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Test write interrupted.", exception);
            }
        }
    }
}
