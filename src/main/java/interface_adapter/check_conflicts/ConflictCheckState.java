package interface_adapter.check_conflicts;

import java.util.List;

/** Read-only UI state for one synchronous pre-join check. */
public final class ConflictCheckState {
    private final List<String> conflicts;
    private final List<String> limitations;
    private final String error;
    private final boolean missingCourseTimes;

    public ConflictCheckState(List<String> conflicts, List<String> limitations, String error) {
        this(conflicts, limitations, error, false);
    }

    public ConflictCheckState(List<String> conflicts, List<String> limitations, String error,
            boolean missingCourseTimes) {
        this.conflicts = List.copyOf(conflicts);
        this.limitations = List.copyOf(limitations);
        this.error = error;
        this.missingCourseTimes = missingCourseTimes;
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
     * @return true if conflicts are confirmed or no course times are entered
     */
    public boolean needsConfirmation() {
        return !conflicts.isEmpty() || missingCourseTimes;
    }
}
