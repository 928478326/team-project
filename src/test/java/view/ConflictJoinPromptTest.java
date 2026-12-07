package view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.util.List;
import java.util.function.BiPredicate;

import javax.swing.JPanel;

import org.junit.jupiter.api.Test;

import interface_adapter.check_conflicts.CheckConflictsController;
import interface_adapter.check_conflicts.CheckConflictsPresenter;
import interface_adapter.check_conflicts.CheckConflictsViewModel;
import interface_adapter.check_conflicts.ConflictCheckState;
import use_case.check_conflicts.CheckConflictsOutputData;

class ConflictJoinPromptTest {
    private static final String OWNER = "u-herry";
    private static final String EVENT_ID = "event-1";
    private static final String WARNING = "Class: CSC207H1F TUT0201";

    @Test
    void noKnownConflictOrLimitationProceedsWithoutPrompt() {
        final ConflictJoinPrompt prompt = prompt(List.of(), List.of(), (parent, state) -> {
            throw new AssertionError("Unexpected confirmation dialog.");
        });
        assertTrue(prompt.confirm(new JPanel(), OWNER, EVENT_ID));
    }

    @Test
    void cancelPreventsJoin() {
        final ConflictJoinPrompt prompt = prompt(List.of(WARNING), List.of(), (parent, state) -> {
            assertTrue(ConflictJoinPrompt.messageFor(state).contains(WARNING));
            return false;
        });
        assertFalse(prompt.confirm(new JPanel(), OWNER, EVENT_ID));
    }

    @Test
    void explicitOverrideAllowsJoin() {
        final ConflictJoinPrompt prompt = prompt(List.of(WARNING), List.of(), (parent, state) -> {
            return true;
        });
        assertTrue(prompt.confirm(new JPanel(), OWNER, EVENT_ID));
    }

    @Test
    void unknownEndAloneDoesNotRequireConfirmation() {
        final ConflictJoinPrompt prompt = prompt(List.of(), List.of("End unknown"), (parent, state) -> {
            throw new AssertionError("Unexpected confirmation dialog.");
        });
        assertTrue(prompt.confirm(new JPanel(), OWNER, EVENT_ID));
    }

    @Test
    void missingCourseTimesStillRequireConfirmation() {
        final ConflictJoinPrompt prompt = prompt(List.of(), List.of("No course times", "End unknown"), true,
                (parent, state) -> {
                    assertTrue(ConflictJoinPrompt.messageFor(state).contains("End unknown"));
                    return false;
                });
        assertFalse(prompt.confirm(new JPanel(), OWNER, EVENT_ID));
    }

    @Test
    void failedCheckCannotBeOverridden() {
        final CheckConflictsViewModel model = new CheckConflictsViewModel();
        final CheckConflictsPresenter presenter = new CheckConflictsPresenter(model);
        final CheckConflictsController controller = new CheckConflictsController(inputData -> {
            presenter.prepareFailView("Database unavailable");
        });
        final ConflictJoinPrompt prompt = new ConflictJoinPrompt(controller, model, (parent, state) -> {
            return true;
        });
        assertFalse(prompt.confirm(new JPanel(), OWNER, EVENT_ID));
    }

    private static ConflictJoinPrompt prompt(List<String> conflicts, List<String> limitations,
            BiPredicate<Component, ConflictCheckState> decision) {
        return prompt(conflicts, limitations, false, decision);
    }

    private static ConflictJoinPrompt prompt(List<String> conflicts, List<String> limitations,
            boolean missingCourseTimes, BiPredicate<Component, ConflictCheckState> decision) {
        final CheckConflictsViewModel model = new CheckConflictsViewModel();
        final CheckConflictsPresenter presenter = new CheckConflictsPresenter(model);
        final CheckConflictsController controller = new CheckConflictsController(inputData -> {
            presenter.prepareSuccessView(new CheckConflictsOutputData(conflicts, limitations, missingCourseTimes));
        });
        return new ConflictJoinPrompt(controller, model, decision);
    }
}
