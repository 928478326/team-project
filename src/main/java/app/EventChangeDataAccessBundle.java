package app;

import use_case.cancel_event.CancelEventDataAccessInterface;
import use_case.edit_event.EditEventDataAccessInterface;
import use_case.leave_event.LeaveEventDataAccessInterface;

/** Groups the atomic stores that change an event after it is published: leave, edit and cancel. */
public interface EventChangeDataAccessBundle {

    /**
     * Releases a student's place at an upcoming event.
     * @return the atomic withdrawal store
     */
    LeaveEventDataAccessInterface leaveEventDataAccess();

    /**
     * Saves an organizer's changes to an event that has not started.
     * @return the atomic edit store
     */
    EditEventDataAccessInterface editEventDataAccess();

    /**
     * Cancels an event that has not started, keeping who joined it.
     * @return the atomic cancel store
     */
    CancelEventDataAccessInterface cancelEventDataAccess();
}
