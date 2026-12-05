package use_case.leave_event;

import entity.Event;

/**
 * Tells an organizer that a student left their event.
 *
 * <p>The notification feature implements this interface, so leaving an event does not depend on
 * how notices are stored or shown.
 */
public interface LeaveEventNotifier {

    /**
     * Notifies the organizer of {@code event} that {@code participantId} left it.
     *
     * @param event the event the student left
     * @param participantId the student who left
     */
    void participantLeft(Event event, String participantId);
}
