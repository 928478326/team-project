package use_case.leave_event;

import java.util.List;

import entity.Event;

/**
 * Tells the others in an event that a student left it.
 *
 * <p>The notification feature implements this interface, so leaving an event does not depend on
 * how notices are stored or shown.
 */
public interface LeaveEventNotifier {

    /**
     * Notifies {@code recipientIds} that {@code participantId} left {@code event}.
     *
     * @param event the event as stored when the student left
     * @param participantId the student who left
     * @param recipientIds the organizer and everyone still going, without the student who left
     * @throws IllegalStateException if the notices cannot be saved
     */
    void participantLeft(Event event, String participantId, List<String> recipientIds);
}
