package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import data_access.demo.DemoActivities;
import data_access.demo.DemoStudent;

/** Exercises an existing account database through two sample-activity upgrades. */
class SampleActivityUpgradeTest {
    @Test
    void reopeningKeepsEditsAndOptOuts(@TempDir Path folder) throws Exception {
        final String file = folder.resolve("campus.db").toString();
        final var first = SqliteDataAccessBundle.withSampleAccounts(file);
        final var day = LocalDate.now(DemoActivities.TORONTO);
        final String table = DemoActivities.studyTable(day).getEventId();
        final var plans = first.viewCalendarDataAccess().findJoinedEventsBetween(DemoStudent.HENRY.id(),
                day.atStartOfDay(DemoActivities.TORONTO).toInstant(), day.plusDays(1)
                        .atStartOfDay(DemoActivities.TORONTO).toInstant());
        assertTrue(plans.stream().anyMatch(event -> event.getEventId().equals(table)));
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + file);
                var leave = connection.prepareStatement("DELETE FROM participations WHERE event_id=? AND user_id=?");
                var edit = connection.createStatement()) {
            leave.setString(1, table);
            leave.setString(2, DemoStudent.HENRY.id());
            assertEquals(1, leave.executeUpdate());
            assertEquals(1, edit.executeUpdate(
                    "UPDATE events SET title='New location' WHERE event_id='e-csc207-review'"));
        }
        final var reopened = SqliteDataAccessBundle.withSampleAccounts(file);
        final var upcoming = reopened.agendaEventsDataAccess().findUpcomingEvents(DemoStudent.HENRY.id(),
                day.atStartOfDay(DemoActivities.TORONTO).toInstant(), true);
        assertTrue(upcoming.stream().anyMatch(event -> event.getTitle().equals("New location")));
        assertTrue(upcoming.stream().anyMatch(event -> {
            return event.getEventId().equals(table) && !event.isJoinedByCurrentUser();
        }));
        assertEquals(1, upcoming.stream().filter(event -> event.getEventId().equals(table)).count());
    }
}
