package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import data_access.demo.DemoActivities;
import data_access.demo.DemoStudent;
import data_access.social.MessageStore;
import use_case.leave_event.LeaveEventDataAccessInterface.Outcome;

/** Exercises an existing account database through two sample-activity upgrades. */
class SampleActivityUpgradeTest {
    @Test
    void normalLaunchAndSqliteReopenPreserveAccountsWithoutInstallingDemoData(@TempDir Path folder) {
        final String file = folder.resolve("campus.db").toString();
        final Clock clock = Clock.systemUTC();
        final var first = Main.openCampus(List.of(), file, clock);
        final var student = DemoStudent.HENRY;
        assertTrue(first.loginDataAccess().findByUsername(student.username()).isEmpty());
        final String original = first.passwordHasher().hash(DemoStudent.DEFAULT_PASSWORD);
        assertTrue(first.signupDataAccess().saveUser(student.account(original)));
        final var reopened = Main.openCampus(List.of("--sqlite"), file, clock);
        assertEquals(original, reopened.loginDataAccess().findByUsername(student.username())
                .orElseThrow().getPasswordHash());
        assertTrue(reopened.loginDataAccess().findByUsername(DemoStudent.GRACIE.username()).isEmpty());
        assertTrue(reopened.browseEventsDataAccess().findEventsByCommunity("ALL").isEmpty());
        assertTrue(new MessageStore(reopened.socialTransactions()).contacts(student.id()).isEmpty());
    }

    @Test
    void reopeningKeepsEditsAndOptOuts(@TempDir Path folder) throws Exception {
        final String file = folder.resolve("campus.db").toString();
        final var first = Main.openCampus(List.of("--seed-demo"), file, Clock.systemUTC());
        final var day = LocalDate.now(DemoActivities.TORONTO);
        final String table = DemoActivities.studyTable(day).getEventId();
        final var plans = first.viewCalendarDataAccess().findJoinedEventsBetween(DemoStudent.HENRY.id(),
                day.atStartOfDay(DemoActivities.TORONTO).toInstant(), day.plusDays(1)
                        .atStartOfDay(DemoActivities.TORONTO).toInstant());
        assertTrue(plans.stream().anyMatch(event -> event.getEventId().equals(table)));
        assertEquals(Outcome.LEFT, first.leaveEventDataAccess().leaveAtomically(DemoStudent.HENRY.id(), table,
                day.atStartOfDay(DemoActivities.TORONTO).toInstant()).getOutcome());
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + file);
                var edit = connection.createStatement()) {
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
