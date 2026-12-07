package use_case.check_conflicts;

/** Input boundary for the pre-join conflict check. */
public interface CheckConflictsInputBoundary {
    /**
     * Evaluates the selected event without changing participation.
     * @param inputData active account and selected event
     */
    void execute(CheckConflictsInputData inputData);
}
