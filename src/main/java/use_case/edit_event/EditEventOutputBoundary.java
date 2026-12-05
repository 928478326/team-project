package use_case.edit_event;

/**
 * Output boundary for editing an event.
 */
public interface EditEventOutputBoundary {

    /**
     * Presents saved changes, or a note that nothing changed.
     *
     * @param outputData the event's details after editing and how many participants are notified
     */
    void prepareSuccessView(EditEventOutputData outputData);

    /**
     * Presents a failure such as an invalid field or a student who is not the organizer.
     *
     * @param errorMessage user-facing error message
     */
    void prepareFailView(String errorMessage);
}
