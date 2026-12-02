package use_case.edit_event;

import java.util.List;

import entity.Event;

/**
 * Tells participants that an event they joined changed.
 *
 * <p>The notification feature implements this interface, so editing an event does not depend on
 * how notices are stored or shown.
 */
public interface EditEventNotifier {

    /**
     * Notifies each participant that {@code event} has new details.
     *
     * @param event the event after editing
     * @param participantIds students to notify; the organizer is never included
     */
    void eventUpdated(Event event, List<String> participantIds);
}
