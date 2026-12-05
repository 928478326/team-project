package interface_adapter.community;

import java.util.Objects;

import use_case.cancel_event.CancelEventInputBoundary;
import use_case.cancel_event.CancelEventInputData;

/**
 * Controller for cancelling an event the student organized.
 *
 * <p><b>Owner: James (events and communities)</b>
 */
public final class CancelEventController {

    private final CancelEventInputBoundary interactor;

    public CancelEventController(CancelEventInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor, "interactor must not be null");
    }

    /**
     * Asks to cancel {@code eventId} on behalf of {@code userId}.
     *
     * @param userId active user ID
     * @param eventId selected event ID
     */
    public void execute(String userId, String eventId) {
        interactor.execute(new CancelEventInputData(userId, eventId));
    }
}
