package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.class_times.ClassTimesController;
import interface_adapter.class_times.ClassTimesState;
import interface_adapter.class_times.ClassTimesViewModel;

/** Editor for manually confirmed class meeting times, not inferred from section numbers. */
public final class ClassTimesPanel extends JPanel {
    private static final int PADDING = 12;
    private static final int TEXT_ROWS = 12;
    private static final int TEXT_COLUMNS = 64;
    private static final String INSTRUCTIONS = "<html>Enter one weekly class per line (Toronto local time).<br>"
            + "Course Section | DAY | HH:mm | HH:mm | first date | last date<br>"
            + "Example: CSC207H1F LEC0101 | MONDAY | 10:00 | 11:00 | 2026-09-01 | 2026-12-07<br>"
            + "Use actual times; split date ranges for breaks. This does not modify course enrollment."
            + "<br>Save a blank schedule to remove all entered times.</html>";
    private final ClassTimesViewModel viewModel;
    private final SessionViewModel session;
    private final ClassTimesController controller;
    private final JTextArea editor = new JTextArea(TEXT_ROWS, TEXT_COLUMNS);
    private final JButton saveButton = new JButton("Save class times");
    private final JButton loadButton = new JButton("Reload saved times");
    private final JLabel status = new JLabel(" ");
    private String owner = "";

    public ClassTimesPanel(ClassTimesViewModel viewModel, SessionViewModel session, ClassTimesController controller) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.session = Objects.requireNonNull(session);
        this.controller = Objects.requireNonNull(controller);
        buildLayout();
        bindActions();
        syncAccount();
    }

    private void buildLayout() {
        setLayout(new BorderLayout(PADDING, PADDING));
        setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));
        add(new JLabel(INSTRUCTIONS), BorderLayout.NORTH);
        editor.setName("classTimesEditor");
        add(new JScrollPane(editor), BorderLayout.CENTER);
        final JPanel footer = new JPanel(new BorderLayout());
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(loadButton);
        buttons.add(saveButton);
        footer.add(status, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
    }

    private void bindActions() {
        saveButton.addActionListener(event -> {
            if (!owner.isEmpty() && owner.equals(activeUser())) {
                controller.save(owner, editor.getText());
            }
        });
        loadButton.addActionListener(event -> refreshData());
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

    /** Reloads saved class times, discarding unsaved edits only on an explicit reload. */
    public void refreshData() {
        final String active = activeUser();
        if (!owner.equals(active)) {
            syncAccount();
        }
        else if (!active.isEmpty()) {
            controller.load(active);
        }
    }

    /** Keeps the active account synchronized when this tab is opened. */
    public void onActivated() {
        syncAccount();
    }

    private void syncAccount() {
        final String active = activeUser();
        if (!owner.equals(active)) {
            owner = active;
            editor.setText("");
            status.setText(" ");
            viewModel.setState(new ClassTimesState(owner, "", "", false));
            if (!owner.isEmpty()) {
                controller.load(owner);
            }
        }
        editor.setEnabled(!owner.isEmpty());
        saveButton.setEnabled(!owner.isEmpty());
        loadButton.setEnabled(!owner.isEmpty());
    }

    private String activeUser() {
        final SessionState state = session.getState();
        String userId = "";
        if (state.isLoggedIn()) {
            userId = state.getUserId();
        }
        return userId;
    }

    private void render() {
        final ClassTimesState state = viewModel.getState();
        if (owner.equals(state.getUserId()) && owner.equals(activeUser())) {
            if (!editor.getText().equals(state.getText())) {
                editor.setText(state.getText());
            }
            status.setText(state.getMessage());
        }
    }
}
