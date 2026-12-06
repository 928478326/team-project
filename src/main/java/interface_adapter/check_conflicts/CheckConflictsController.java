package interface_adapter.check_conflicts;

import java.util.Objects;

import use_case.check_conflicts.CheckConflictsInputBoundary;
import use_case.check_conflicts.CheckConflictsInputData;

/** Converts the selected activity and active account to a conflict-check request. */
public final class CheckConflictsController {
    private final CheckConflictsInputBoundary interactor;

    public CheckConflictsController(CheckConflictsInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor);
    }

    /**
     * Checks the current user's selected activity.
     * @param userId active account
     * @param eventId selected activity
     */
    public void execute(String userId, String eventId) {
        interactor.execute(new CheckConflictsInputData(userId, eventId));
    }
}
