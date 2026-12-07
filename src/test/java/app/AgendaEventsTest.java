package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import data_access.social.AgendaContextStore;
import entity.CommonUserFactory;
import entity.Event;
import interface_adapter.agenda.AgendaController;
import interface_adapter.agenda.AgendaPresenter;
import use_case.leave_event.LeaveEventDataAccessInterface.Outcome;
import use_case.view_agenda.AgendaEvent;
import use_case.view_agenda.ViewAgendaInteractor;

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

        final var agenda = campus.agendaEventsDataAccess();
        final List<AgendaEvent> rows = agenda.findUpcomingEvents(VIEWER, NOW, true);
        assertEquals(List.of(OPEN, BOOKED, "later"), ids(rows));
        assertEquals(1, rows.get(0).getJoinedCount());
        assertFalse(rows.get(0).isJoinedByCurrentUser());
        assertEquals(HOST, rows.get(0).getCreatorDisplayName());
        assertTrue(rows.get(1).isJoinedByCurrentUser());
        assertEquals(List.of(BOOKED), ids(agenda.findUpcomingEvents(VIEWER, NOW, false)));
        assertEquals(List.of(OPEN, "full"), ids(agenda.findUpcomingEvents(HOST, NOW, false)));
        checkDashboard(campus);
        checkWithdrawal(campus);
    }

    private static void checkWithdrawal(DataAccessBundle campus) {
        final var leave = campus.leaveEventDataAccess();
        assertEquals(Outcome.EVENT_NOT_FOUND, leave.leaveAtomically(VIEWER, "missing", NOW).getOutcome());
        assertEquals(Outcome.ALREADY_STARTED, leave.leaveAtomically(VIEWER, "started", NOW).getOutcome());
        assertTrue(campus.browseEventsDataAccess().hasUserJoined(VIEWER, "started"));
        final Event cancelled = new Event("cancelled", "study", HOST, "Cancelled meetup", "", 1, NOW.plusSeconds(1));
        campus.createEventDataAccess().saveEvent(cancelled.cancel());
        assertEquals(Outcome.CANCELLED, leave.leaveAtomically(VIEWER, cancelled.getEventId(), NOW).getOutcome());
        assertEquals(Outcome.LEFT, leave.leaveAtomically(VIEWER, BOOKED, NOW).getOutcome());
        assertEquals(Outcome.NOT_JOINED, leave.leaveAtomically(VIEWER, BOOKED, NOW).getOutcome());
        assertTrue(campus.agendaEventsDataAccess().findUpcomingEvents(VIEWER, NOW, false).isEmpty());
    }

    private static void checkDashboard(DataAccessBundle campus) {
        final var dashboard = new AgendaController(
                new ViewAgendaInteractor(campus.agendaEventsDataAccess(), new AgendaContextStore(
                        campus.socialTransactions()),
                        Clock.fixed(NOW, ZoneOffset.UTC)), new AgendaPresenter(ZoneOffset.UTC));
        assertEquals(1, dashboard.load(VIEWER, false).plans().size());
        final var today = dashboard.load(VIEWER, true);
        assertEquals(2, today.suggestions().size());
        assertFalse(today.startsInWindow());
        assertEquals("", today.freeTime());
        addEvent(campus, "tomorrow", NOW.plusSeconds(86400), 2);
        final var refreshed = dashboard.load(VIEWER, true);
        assertEquals(2, refreshed.suggestions().size());
        assertEquals("tomorrow", refreshed.discoveries().get(0).getEventId());
        assertEquals("started", refreshed.plans().get(0).getEventId());
    }

    private static void addEvent(DataAccessBundle campus, String id, Instant time, int capacity) {
        campus.createEventDataAccess().saveEvent(new Event(id, "study", HOST, id, "", capacity, time));
    }

    private static List<String> ids(List<AgendaEvent> rows) {
        return rows.stream().map(AgendaEvent::getEventId).collect(Collectors.toList());
    }
}
