package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.class_times.ClassTimesController;
import interface_adapter.class_times.ClassTimesState;
import interface_adapter.class_times.ClassTimesViewModel;

/** Editor for manually confirmed class meeting times, not inferred from section numbers. */
public final class ClassTimesPanel extends JPanel {
    private static final int PADDING = CampusStyle.PAD;
    private final ClassTimesViewModel viewModel;
    private final SessionViewModel session;
    private final ClassTimesController controller;
    private final Executor worker;
    private final ClassTimesEditor editor = new ClassTimesEditor();
    private final JButton saveButton = new JButton("Save class times");
    private final JButton loadButton = new JButton("Reload saved times");
    private final JLabel status = new JLabel(" ");
    private String owner = "";
    private boolean loaded;
    private Object pending;
    private Object revision = new Object();

    public ClassTimesPanel(ClassTimesViewModel viewModel, SessionViewModel session, ClassTimesController controller,
            Executor worker) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.session = Objects.requireNonNull(session);
        this.controller = Objects.requireNonNull(controller);
        this.worker = Objects.requireNonNull(worker);
        buildLayout();
        bindActions();
        syncAccount();
    }

    private void buildLayout() {
        setLayout(new BorderLayout(PADDING, PADDING));
        setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));
        final JPanel heading = CampusStyle.panel(CampusStyle.PAPER, 0);
        heading.add(CampusStyle.label("Course times", CampusStyle.LARGE, true), BorderLayout.NORTH);
        heading.add(AgendaCards.copy("Add your weekly classes to check for conflicts when joining activities."
                + " Use Toronto time (HH:mm) and dates in YYYY-MM-DD format.", CampusStyle.BODY, CampusStyle.MUTED));
        add(heading, BorderLayout.NORTH);
        editor.setName("classTimesEditor");
        add(editor, BorderLayout.CENTER);
        final JPanel footer = new JPanel(new BorderLayout());
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        loadButton.setName("reloadClassTimes");
        saveButton.setName("saveClassTimes");
        status.setName("classTimesStatus");
        status.setToolTipText("Class timetable status");
        CampusButtonStyle.install(loadButton);
        CampusButtonStyle.install(saveButton);
        buttons.add(loadButton);
        CampusStyle.select(saveButton, true);
        buttons.add(saveButton);
        footer.add(status, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
    }

    private void bindActions() {
        saveButton.addActionListener(event -> {
            saveDraft();
        });
        loadButton.addActionListener(event -> {
            refreshData();
        });
        session.addPropertyChangeListener(event -> {
            if (SwingUtilities.isEventDispatchThread()) {
                syncAccount();
            }
            else {
                SwingUtilities.invokeLater(this::syncAccount);
            }
        });
        viewModel.addPropertyChangeListener(event -> {
            render();
        });
    }

    private void saveDraft() {
        if (loaded && pending == null && hasActiveOwner()) {
            final String userId = owner;
            final String text = editor.getText();
            submit(() -> {
                controller.save(userId, text);
            });
        }
    }

    /** Reloads saved class times, discarding unsaved edits only after a successful explicit reload. */
    public void refreshData() {
        final String active = activeUser();
        if (!owner.equals(active)) {
            syncAccount();
        }
        else if (!active.isEmpty() && pending == null) {
            loadSaved(active);
        }
    }

    /** Keeps the active account synchronized when this tab is opened. */
    public void onActivated() {
        syncAccount();
    }

    private void syncAccount() {
        final String active = activeUser();
        if (!owner.equals(active)) {
            revision = new Object();
            owner = active;
            pending = null;
            loaded = false;
            editor.setText("");
            status.setText(" ");
            viewModel.setState(new ClassTimesState(owner, "", "", false));
            if (!owner.isEmpty()) {
                loadSaved(owner);
            }
        }
        updateActions();
    }

    private void loadSaved(String userId) {
        loaded = false;
        submit(() -> {
            controller.load(userId);
        });
    }

    private void submit(Runnable operation) {
        final Object request = new Object();
        revision = request;
        pending = request;
        updateActions();
        worker.execute(() -> {
            try {
                operation.run();
            }
            finally {
                SwingUtilities.invokeLater(() -> {
                    finish(request);
                });
            }
        });
    }

    private void finish(Object request) {
        if (pending == request) {
            pending = null;
            updateActions();
        }
    }

    /**
     * Queues a readiness check behind any pending editor operation. Called on the event thread.
     * @param userId signed-in student
     * @param ready receives a timetable revision or null if not ready
     */
    void afterPending(String userId, Consumer<Object> ready) {
        if (pending == null) {
            ready.accept(checkToken(userId));
        }
        else {
            final Object requested = revision;
            worker.execute(() -> {
                SwingUtilities.invokeLater(() -> {
                    Object token = null;
                    if (requested == revision) {
                        token = checkToken(userId);
                    }
                    ready.accept(token);
                });
            });
        }
    }

    /**
     * Returns a token only for a successfully loaded or saved current timetable.
     * @param userId signed-in student
     * @return current revision, or null when unavailable
     */
    Object checkToken(String userId) {
        Object token = null;
        if (hasActiveOwner() && owner.equals(userId) && pending == null && loaded
                && !viewModel.getState().isError()) {
            token = revision;
        }
        return token;
    }

    private String activeUser() {
        final SessionState state = session.getState();
        String userId = "";
        if (state.isLoggedIn()) {
            userId = state.getUserId();
        }
        return userId;
    }

    private boolean hasActiveOwner() {
        return !owner.isEmpty() && owner.equals(activeUser());
    }

    private void updateActions() {
        final boolean ready = hasActiveOwner() && pending == null;
        editor.setEnabled(ready);
        loadButton.setEnabled(ready);
        saveButton.setEnabled(ready && loaded);
    }

    private void render() {
        final ClassTimesState state = viewModel.getState();
        if (hasActiveOwner() && owner.equals(state.getUserId())) {
            loaded = state.getText() != null;
            if (loaded && !editor.getText().equals(state.getText())) {
                editor.setText(state.getText());
            }
            status.setForeground(CampusStyle.FOREST);
            if (state.isError()) {
                status.setForeground(CampusStyle.ERROR);
            }
            status.setText(state.getMessage());
            updateActions();
        }
    }
}
