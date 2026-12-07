package use_case.check_conflicts;

import java.util.List;

/** Immutable confirmed conflicts and limitations of the available schedule data. */
public final class CheckConflictsOutputData {
    private final List<String> conflicts;
    private final List<String> limitations;
    private final boolean missingCourseTimes;

    public CheckConflictsOutputData(List<String> conflicts, List<String> limitations) {
        this(conflicts, limitations, false);
    }

    public CheckConflictsOutputData(List<String> conflicts, List<String> limitations, boolean missingCourseTimes) {
        this.conflicts = List.copyOf(conflicts);
        this.limitations = List.copyOf(limitations);
        this.missingCourseTimes = missingCourseTimes;
    }

    public List<String> getConflicts() {
        return conflicts;
    }

    public List<String> getLimitations() {
        return limitations;
    }

    public boolean isMissingCourseTimes() {
        return missingCourseTimes;
    }
}
