package interface_adapter.community;

import java.util.Objects;

import use_case.edit_event.EditEventInputBoundary;
import use_case.edit_event.EditEventInputData;

/**
 * Controller for editing an event the student organized.
 *
 * <p><b>Owner: James (events and communities)</b>
 */
public final class EditEventController {

    private final EditEventInputBoundary interactor;

    public EditEventController(EditEventInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor, "interactor must not be null");
    }

    /**
     * Submits the edit form for {@code eventId}. The fields use the same format as the publish form.
     *
     * @param userId active user ID
     * @param eventId selected event ID
     * @param title raw title text
     * @param description raw description text
     * @param capacityText raw capacity text
     * @param startsAtLocalText raw start time text in Toronto time
     * @param endsAtLocalText raw end time text in Toronto time
     */
    public void execute(
            String userId,
            String eventId,
            String title,
            String description,
            String capacityText,
            String startsAtLocalText,
            String endsAtLocalText) {
        interactor.execute(new EditEventInputData(
                userId, eventId, title, description, capacityText, startsAtLocalText, endsAtLocalText));
    }
}
