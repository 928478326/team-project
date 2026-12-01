package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import entity.CommonUserFactory;
import entity.Event;
import use_case.browse_events.BrowseEventsOutputData.EventItem;

class AgendaEventsTest {
    private static final Instant NOW = Instant.parse("2036-12-01T12:00:00Z");
    private static final String VIEWER = "viewer";
    private static final String HOST = "host";
    private static final String BOOKED = "b-booked";
    private static final String OPEN = "a-open";

    @Test
    void sqliteReturnsBookingsAndJoinableSuggestions(@TempDir Path folder) {
        checkAgenda(new SqliteDataAccessBundle(folder.resolve("agenda.db").toString()));
    }

    @Test
    void demoReturnsTheSameBookingsAndSuggestions() {
        checkAgenda(new InMemoryDataAccessBundle());
    }

    private static void checkAgenda(DataAccessBundle campus) {
        final var users = new CommonUserFactory();
        campus.signupDataAccess().saveUser(users.create(VIEWER, VIEWER, "fixture"));
        campus.signupDataAccess().saveUser(users.create(HOST, HOST, "fixture"));
        addEvent(campus, BOOKED, NOW.plusSeconds(1), 1);
        addEvent(campus, OPEN, NOW.plusSeconds(1), 2);
        addEvent(campus, "full", NOW.plusSeconds(1), 1);
        addEvent(campus, "started", NOW, 2);
        addEvent(campus, "later", NOW.plusSeconds(2), 2);
        campus.joinEventDataAccess().joinAtomically(VIEWER, BOOKED, NOW.minusSeconds(1));
        campus.joinEventDataAccess().joinAtomically(VIEWER, "started", NOW.minusSeconds(1));
        campus.joinEventDataAccess().joinAtomically(HOST, "full", NOW.minusSeconds(1));
        campus.joinEventDataAccess().joinAtomically(HOST, OPEN, NOW.minusSeconds(1));

        final var agenda = campus.browseEventsDataAccess();
        final List<EventItem> rows = agenda.findUpcomingEvents(VIEWER, NOW, true);
        assertEquals(List.of(OPEN, BOOKED, "later"), ids(rows));
        assertEquals(1, rows.get(0).getJoinedCount());
        assertFalse(rows.get(0).isJoinedByCurrentUser());
        assertEquals(HOST, rows.get(0).getCreatorDisplayName());
        assertTrue(rows.get(1).isJoinedByCurrentUser());
        assertEquals(List.of(BOOKED), ids(agenda.findUpcomingEvents(VIEWER, NOW, false)));
        assertEquals(List.of(OPEN, "full"), ids(agenda.findUpcomingEvents(HOST, NOW, false)));
    }

    private static void addEvent(DataAccessBundle campus, String id, Instant time, int capacity) {
        campus.createEventDataAccess().saveEvent(new Event(id, "study", HOST, id, "", capacity, time));
    }

    private static List<String> ids(List<EventItem> rows) {
        return rows.stream().map(EventItem::getEventId).collect(Collectors.toList());
    }
}
