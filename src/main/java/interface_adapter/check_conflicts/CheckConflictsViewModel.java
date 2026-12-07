package interface_adapter.check_conflicts;

import interface_adapter.ViewModel;

/** Stores only the result of the current pre-join check. */
public final class CheckConflictsViewModel extends ViewModel<ConflictCheckState> {
    public CheckConflictsViewModel() {
        super("check_conflicts");
    }
}
