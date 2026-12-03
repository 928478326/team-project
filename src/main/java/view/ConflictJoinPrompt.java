package view;

import java.awt.Component;
import java.util.Objects;
import java.util.function.BiPredicate;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import interface_adapter.check_conflicts.CheckConflictsController;
import interface_adapter.check_conflicts.CheckConflictsViewModel;
import interface_adapter.check_conflicts.ConflictCheckState;

/** View-level orchestration: check first, ask the student, and leave joining to the caller. */
public final class ConflictJoinPrompt {
    private static final int MESSAGE_ROWS = 10;
    private static final int MESSAGE_COLUMNS = 48;
    private final CheckConflictsController controller;
    private final CheckConflictsViewModel viewModel;
    private final BiPredicate<Component, ConflictCheckState> decide;

    public ConflictJoinPrompt(CheckConflictsController controller, CheckConflictsViewModel viewModel) {
        this(controller, viewModel, ConflictJoinPrompt::showDialog);
    }

    ConflictJoinPrompt(CheckConflictsController controller, CheckConflictsViewModel viewModel,
            BiPredicate<Component, ConflictCheckState> decide) {
        this.controller = Objects.requireNonNull(controller);
        this.viewModel = Objects.requireNonNull(viewModel);
        this.decide = Objects.requireNonNull(decide);
    }

    /**
     * Checks the selected event, and obtains explicit consent for conflicts or incomplete data.
     * @param parent parent Swing component
     * @param userId signed-in student
     * @param eventId selected event
     * @return true only when it is appropriate to invoke the original join controller
     */
    public boolean confirm(Component parent, String userId, String eventId) {
        viewModel.setState(null);
        controller.execute(userId, eventId);
        final ConflictCheckState result = viewModel.getState();
        boolean approved = false;
        if (result != null) {
            if (!result.getError().isEmpty()) {
                decide.test(parent, result);
            }
            else if (result.needsConfirmation()) {
                approved = decide.test(parent, result);
            }
            else {
                approved = true;
            }
        }
        return approved;
    }

    private static boolean showDialog(Component parent, ConflictCheckState result) {
        boolean approved = false;
        if (!result.getError().isEmpty()) {
            JOptionPane.showMessageDialog(parent, result.getError(), "Conflict check unavailable",
                    JOptionPane.ERROR_MESSAGE);
        }
        else {
            final JTextArea message = new JTextArea(messageFor(result), MESSAGE_ROWS, MESSAGE_COLUMNS);
            message.setEditable(false);
            message.setLineWrap(true);
            message.setWrapStyleWord(true);
            message.setCaretPosition(0);
            approved = JOptionPane.showConfirmDialog(parent, new JScrollPane(message), "Schedule check",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
        }
        return approved;
    }

    static String messageFor(ConflictCheckState result) {
        final StringBuilder message = new StringBuilder();
        if (result.getConflicts().isEmpty()) {
            message.append("No conflict confirmed from the available times.\n");
        }
        else {
            message.append("Confirmed schedule conflicts:\n");
            for (String conflict : result.getConflicts()) {
                message.append("- ").append(conflict).append('\n');
            }
        }
        for (String limitation : result.getLimitations()) {
            message.append("\nNote: ").append(limitation);
        }
        message.append("\n\nJoin this activity anyway?");
        return message.toString();
    }
}
