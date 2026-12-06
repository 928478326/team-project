package use_case.edit_class_times;

/** Presents timetable content and the result of editing it. */
public interface ClassTimesOutputBoundary {
    /**
     * Publishes the outcome for the owner without discarding invalid edits.
     * @param userId account ID
     * @param text content to display, or null on load failure to preserve the existing editor text
     * @param message status or validation message
     * @param error whether the operation failed
     */
    void present(String userId, String text, String message, boolean error);
}
