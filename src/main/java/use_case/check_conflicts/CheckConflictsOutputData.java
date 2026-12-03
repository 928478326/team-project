package use_case.check_conflicts;

import java.util.List;

/** Immutable confirmed conflicts and limitations of the available schedule data. */
public final class CheckConflictsOutputData {
    private final List<String> conflicts;
    private final List<String> limitations;

    public CheckConflictsOutputData(List<String> conflicts, List<String> limitations) {
        this.conflicts = List.copyOf(conflicts);
        this.limitations = List.copyOf(limitations);
    }

    public List<String> getConflicts() {
        return conflicts;
    }

    public List<String> getLimitations() {
        return limitations;
    }
}
