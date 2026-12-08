package use_case.join_event;

import java.util.List;

import entity.Event;

/**
 * Tells the others in an event that a student joined it.
 *
 * <p>The notification feature implements this interface, so joining an event does not depend on
 * how notices are stored or shown.
 */
public interface JoinEventNotifier {

    /**
     * Notifies {@code recipientIds} that {@code participantId} joined {@code event}.
     *
     * @param event the event as stored when the student joined
     * @param participantId the student who joined
     * @param recipientIds the organizer and everyone else going, without the student who joined
     * @throws IllegalStateException if the notices cannot be saved
     */
    void participantJoined(Event event, String participantId, List<String> recipientIds);
}
