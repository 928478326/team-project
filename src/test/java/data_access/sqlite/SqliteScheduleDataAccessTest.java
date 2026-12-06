package data_access.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import entity.CommonUserFactory;
import entity.CourseEnrollment;

class SqliteScheduleDataAccessTest {
    private static final String COURSE = "CSC207H1F";
    private static final String OTHER_COURSE = "STA247H1F";

    @Test
    void reopenedScheduleContainsTheLatestSectionsAndAcceptsRemoval(@TempDir Path folder) {
        final String file = folder.resolve("schedule.db").toString();
        final SqliteDatabase database = new SqliteDatabase(file);
        database.initializeSchema();
        addStudent(database, "gracie");
        final SqliteScheduleDataAccess writer = new SqliteScheduleDataAccess(database);
        writer.saveEnrollment(new CourseEnrollment("gracie", OTHER_COURSE, "LEC0101", "TUT0101"));
        writer.saveEnrollment(new CourseEnrollment("gracie", " csc207h1f ", "LEC0101", "TUT0101"));
        writer.saveEnrollment(new CourseEnrollment("gracie", COURSE, "LEC0201", null));

        final SqliteDatabase reopened = new SqliteDatabase(file);
        reopened.initializeSchema();
        final SqliteScheduleDataAccess reader = new SqliteScheduleDataAccess(reopened);
        final List<CourseEnrollment> enrollments = reader.findEnrollmentsByUser("gracie");
        assertEquals(2, enrollments.size());
        assertEquals(COURSE, enrollments.get(0).getCourseCode());
        assertEquals("LEC0201", enrollments.get(0).getLecSection());
        assertEquals("", enrollments.get(0).getTutSection());
        assertEquals(OTHER_COURSE, enrollments.get(1).getCourseCode());
        reader.deleteEnrollment("gracie", COURSE);
        assertEquals(1, writer.findEnrollmentsByUser("gracie").size());
        assertEquals(OTHER_COURSE, writer.findEnrollmentsByUser("gracie").get(0).getCourseCode());
    }

    @Test
    void classmateLookupUsesOnlyRequestedCoursesAndStudents(@TempDir Path folder) {
        final SqliteDatabase database = new SqliteDatabase(folder.resolve("schedule.db").toString());
        database.initializeSchema();
        addStudent(database, "gracie");
        addStudent(database, "henry");
        final SqliteScheduleDataAccess schedule = new SqliteScheduleDataAccess(database);
        schedule.saveEnrollment(new CourseEnrollment("gracie", COURSE, "LEC0101", null));
        schedule.saveEnrollment(new CourseEnrollment("henry", COURSE, "LEC0201", "TUT0201"));
        schedule.saveEnrollment(new CourseEnrollment("henry", OTHER_COURSE, "LEC0101", null));
        final List<CourseEnrollment> shared = schedule.findEnrollmentsByCourseCodes(Set.of(COURSE, "CSC148H1F"));
        assertEquals(2, shared.size());
        assertEquals(Set.of("gracie", "henry"), Set.of(shared.get(0).getUserId(), shared.get(1).getUserId()));
        assertTrue(shared.stream().allMatch(enrollment -> COURSE.equals(enrollment.getCourseCode())));
        assertEquals(Set.of("henry"), schedule.findUsersByIds(Set.of("henry", "missing")).keySet());
        assertEquals("henry", schedule.findUsersByIds(Set.of("henry")).get("henry").getDisplayName());
        assertTrue(schedule.findEnrollmentsByCourseCodes(Set.of()).isEmpty());
        assertTrue(schedule.findUsersByIds(Set.of()).isEmpty());
    }

    private static void addStudent(SqliteDatabase database, String id) {
        assertTrue(new SqliteUserDataAccess(database).saveUser(new CommonUserFactory().create(id, id, "fixture")));
    }
}
