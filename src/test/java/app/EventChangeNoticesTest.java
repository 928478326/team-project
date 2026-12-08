package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import data_access.in_memory.InMemoryNotificationDataAccess;
import entity.Community;
import entity.Event;
import entity.Notification;
import entity.NotificationType;

/** Join, leave, edit and cancel notices reach the right students, once per change. */
class EventChangeNoticesTest {
    private static final Instant NOW = Instant.parse("2026-11-24T17:00:00Z");
    private static final String HOST = "u-host";
    private static final String FIRST = "u-first";
    private static final String SECOND = "u-second";
    private static final Event EVENT = new Event("e-review", Community.STUDY_ID, HOST, "Review", "Notes", 4,
            Instant.parse("2026-12-03T19:00:00Z"));
    private final InMemoryNotificationDataAccess store = new InMemoryNotificationDataAccess();

    private EventChangeNotices noticesAt(Instant instant) {
        final Clock clock = Clock.fixed(instant, ZoneOffset.UTC);
        return new EventChangeNotices(new NotificationDelivery(store, clock), clock);
    }

    @Test
    void everyParticipantHearsAboutEachUpdate() {
        noticesAt(NOW).eventUpdated(EVENT, List.of(FIRST, SECOND));
        noticesAt(NOW).eventUpdated(EVENT, List.of(FIRST, SECOND));
        noticesAt(NOW.plusSeconds(60)).eventUpdated(EVENT, List.of(FIRST));

        assertEquals(2, store.findNotificationsByUser(FIRST).size());
        assertEquals(1, store.findNotificationsByUser(SECOND).size());
        assertEquals("Review was updated.", store.findNotificationsByUser(SECOND).get(0).getMessage());
        assertTrue(store.findNotificationsByUser(HOST).isEmpty());
    }

    @Test
    void eachJoinAndLeaveIsAnnouncedOnceToTheGivenStudents() {
        noticesAt(NOW).participantJoined(EVENT, FIRST, List.of(HOST, SECOND));
        noticesAt(NOW).participantJoined(EVENT, FIRST, List.of(HOST, SECOND));
        noticesAt(NOW.plusSeconds(60)).participantLeft(EVENT, FIRST, List.of(HOST, SECOND));
        noticesAt(NOW.plusSeconds(120)).participantJoined(EVENT, FIRST, List.of(HOST, SECOND));

        for (String student : List.of(HOST, SECOND)) {
            final List<String> messages = store.findNotificationsByUser(student).stream()
                    .map(Notification::getMessage).sorted().collect(Collectors.toList());
            assertEquals(List.of("Someone joined Review.", "Someone joined Review.", "Someone left Review."),
                    messages);
        }
        assertTrue(store.findNotificationsByUser(FIRST).isEmpty());
    }

    @Test
    void aCancellationIsAnnouncedOnlyOnce() {
        noticesAt(NOW).eventCancelled(EVENT, List.of(FIRST, SECOND));
        noticesAt(NOW.plusSeconds(60)).eventCancelled(EVENT, List.of(FIRST, SECOND));

        for (String student : List.of(FIRST, SECOND)) {
            final List<Notification> received = store.findNotificationsByUser(student);
            assertEquals(1, received.size());
            assertEquals(NotificationType.EVENT_CANCELLED, received.get(0).getType());
        }
    }
}
