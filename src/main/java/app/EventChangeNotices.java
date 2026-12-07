package app;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

import entity.Event;
import entity.NotificationType;
import use_case.cancel_event.CancelEventNotifier;
import use_case.edit_event.EditEventNotifier;

/**
 * Sends edit and cancel notices to the Notifications tab through {@link NotificationDelivery}.
 *
 * <p>Each notice has a change ID, so a repeated call for the same change does not add a second
 * notice. An event can be cancelled only once, so its change ID is the event ID; edits can repeat,
 * so their change IDs include the time of the edit.
 */
final class EventChangeNotices implements EditEventNotifier, CancelEventNotifier {
    private static final String SEPARATOR = ":";
    private final NotificationDelivery delivery;
    private final Clock clock;

    EventChangeNotices(NotificationDelivery delivery, Clock clock) {
        this.delivery = Objects.requireNonNull(delivery);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void eventUpdated(Event event, List<String> participantIds) {
        tellAll("updated" + SEPARATOR + event.getEventId() + SEPARATOR + clock.millis(),
                NotificationType.EVENT_UPDATED, event, participantIds);
    }

    @Override
    public void eventCancelled(Event event, List<String> participantIds) {
        tellAll("cancelled" + SEPARATOR + event.getEventId(), NotificationType.EVENT_CANCELLED, event,
                participantIds);
    }

    private void tellAll(String changeId, NotificationType type, Event event, List<String> participantIds) {
        for (String participantId : participantIds) {
            delivery.eventChanged(changeId, participantId, type, event.getEventId(), event.getTitle());
        }
    }
}
