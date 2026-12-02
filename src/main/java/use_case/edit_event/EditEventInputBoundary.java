package use_case.edit_event;

/**
 * Input boundary for editing an event the student organized.
 */
public interface EditEventInputBoundary {

    /**
     * Saves new details for the event if the student organized it and it has not started.
     *
     * @param inputData organizer ID, target event ID and the edited form fields
     */
    void execute(EditEventInputData inputData);
}
