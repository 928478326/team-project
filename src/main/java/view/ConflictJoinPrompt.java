package view;

import java.awt.Component;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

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
    private final ClassTimesPanel timetable;
    private final Executor worker;

    public ConflictJoinPrompt(CheckConflictsController controller, CheckConflictsViewModel viewModel) {
        this(controller, viewModel, ConflictJoinPrompt::showDialog);
    }

    ConflictJoinPrompt(CheckConflictsController controller, CheckConflictsViewModel viewModel,
            BiPredicate<Component, ConflictCheckState> decide) {
        this(controller, viewModel, decide, null, null);
    }

    public ConflictJoinPrompt(CheckConflictsController controller, CheckConflictsViewModel viewModel,
            ClassTimesPanel timetable, Executor worker) {
        this(controller, viewModel, ConflictJoinPrompt::showDialog, timetable, worker);
    }

    public ConflictJoinPrompt(CheckConflictsController controller, CheckConflictsViewModel viewModel,
            BiPredicate<Component, ConflictCheckState> decide, ClassTimesPanel timetable, Executor worker) {
        this.controller = Objects.requireNonNull(controller);
        this.viewModel = Objects.requireNonNull(viewModel);
        this.decide = Objects.requireNonNull(decide);
        this.timetable = timetable;
        this.worker = worker;
    }

    /**
     * Checks the selected event, and obtains explicit consent for conflicts or incomplete data.
     * @param parent parent Swing component
     * @param userId signed-in student
     * @param eventId selected event
     * @return true only when it is appropriate to invoke the original join controller
     */
    public boolean confirm(Component parent, String userId, String eventId) {
        return approve(parent, check(userId, eventId));
    }

    /**
     * Waits for timetable persistence, checks on the worker, then asks for consent on the event thread.
     * @param parent dialog parent
     * @param userId signed-in student
     * @param eventId selected activity
     * @param current verifies that the original account and activity are still selected
     * @param finished receives approval or rejection on the event thread
     */
    public void confirmAsync(Component parent, String userId, String eventId, BooleanSupplier current,
            Consumer<Boolean> finished) {
        timetable.afterPending(userId, token -> {
            afterTimetable(parent, userId, eventId, current, finished, token);
        });
    }

    private void afterTimetable(Component parent, String userId, String eventId, BooleanSupplier current,
            Consumer<Boolean> finished, Object token) {
        if (!current.getAsBoolean()) {
            finished.accept(false);
        }
        else if (token == null) {
            rejectTimetable(parent, finished);
        }
        else {
            submitCheck(parent, userId, eventId, current, finished, token);
        }
    }

    private void submitCheck(Component parent, String userId, String eventId, BooleanSupplier current,
            Consumer<Boolean> finished, Object token) {
        worker.execute(() -> {
            final ConflictCheckState result = check(userId, eventId);
            SwingUtilities.invokeLater(() -> {
                finishCheck(parent, userId, current, finished, token, result);
            });
        });
    }

    private void finishCheck(Component parent, String userId, BooleanSupplier current, Consumer<Boolean> finished,
            Object token, ConflictCheckState result) {
        if (!current.getAsBoolean()) {
            finished.accept(false);
        }
        else if (token != timetable.checkToken(userId)) {
            rejectTimetable(parent, finished);
        }
        else {
            final boolean approved = approve(parent, result);
            finished.accept(approved && current.getAsBoolean() && token == timetable.checkToken(userId));
        }
    }

    private void rejectTimetable(Component parent, Consumer<Boolean> finished) {
        decide.test(parent, new ConflictCheckState(List.of(), List.of(),
                "Open My plans and check Course times, then try joining again."));
        finished.accept(false);
    }

    private ConflictCheckState check(String userId, String eventId) {
        viewModel.setState(null);
        controller.execute(userId, eventId);
        return viewModel.getState();
    }

    private boolean approve(Component parent, ConflictCheckState result) {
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
            message.setFont(CampusStyle.text(CampusStyle.BODY));
            message.setForeground(CampusStyle.INK);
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
