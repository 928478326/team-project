package interface_adapter.check_conflicts;

import java.util.List;

/** Read-only UI state for one synchronous pre-join check. */
public final class ConflictCheckState {
    private final List<String> conflicts;
    private final List<String> limitations;
    private final String error;

    public ConflictCheckState(List<String> conflicts, List<String> limitations, String error) {
        this.conflicts = List.copyOf(conflicts);
        this.limitations = List.copyOf(limitations);
        this.error = error;
    }

    public List<String> getConflicts() {
        return conflicts;
    }

    public List<String> getLimitations() {
        return limitations;
    }

    public String getError() {
        return error;
    }

    /**
     * Determines whether the student needs to review this result before joining.
     * @return true if conflicts or uncertainty must be acknowledged
     */
    public boolean needsConfirmation() {
        return !conflicts.isEmpty() || !limitations.isEmpty();
    }
}
