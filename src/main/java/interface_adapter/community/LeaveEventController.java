package interface_adapter.community;

import java.util.Objects;

import use_case.leave_event.LeaveEventInputBoundary;
import use_case.leave_event.LeaveEventInputData;

/**
 * Controller for leaving a community event.
 *
 * <p><b>Owner: James (events and communities)</b>
 */
public final class LeaveEventController {

    private final LeaveEventInputBoundary interactor;

    public LeaveEventController(LeaveEventInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor, "interactor must not be null");
    }

    /**
     * Asks to give up {@code userId}'s spot in {@code eventId}.
     *
     * @param userId active user ID
     * @param eventId selected event ID
     */
    public void execute(String userId, String eventId) {
        interactor.execute(new LeaveEventInputData(userId, eventId));
    }
}
