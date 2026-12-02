package use_case.cancel_event;

import java.util.List;

import entity.Event;

/**
 * Tells participants that an event they joined was cancelled.
 *
 * <p>The notification feature implements this interface, so cancelling an event does not depend on
 * how notices are stored or shown.
 */
public interface CancelEventNotifier {

    /**
     * Notifies each participant that {@code event} was cancelled.
     *
     * @param event the cancelled event
     * @param participantIds students to notify; the organizer is never included
     */
    void eventCancelled(Event event, List<String> participantIds);
}
