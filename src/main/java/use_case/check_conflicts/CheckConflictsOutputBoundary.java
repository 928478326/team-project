package use_case.check_conflicts;

/** Presents a read-only conflict check or a storage/validation failure. */
public interface CheckConflictsOutputBoundary {
    /**
     * Presents the result, including any uncertainty.
     * @param outputData conflict result for the selected event
     */
    void prepareSuccessView(CheckConflictsOutputData outputData);

    /**
     * Presents an unavailable check; no join should be attempted.
     * @param errorMessage explanatory message
     */
    void prepareFailView(String errorMessage);
}
