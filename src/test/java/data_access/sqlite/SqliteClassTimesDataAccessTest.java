package data_access.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import app.SqliteDataAccessBundle;
import entity.CommonUserFactory;
import entity.User;
import use_case.edit_class_times.ClassTimesDataAccessInterface;

class SqliteClassTimesDataAccessTest {
    private static final String OWNER = "u-herry";
    private static final String OTHER = "u-james";
    private static final String CLASS_TIME = "CSC207H1F LEC0101 | MONDAY | 10:00 | 11:00 | 2026-09-01 | 2026-12-07";

    @TempDir
    Path directory;

    @Test
    void savedTimesSurviveReopeningAndRemainOwnerScoped() {
        final SqliteDataAccessBundle first = new SqliteDataAccessBundle(dbPath());
        signUp(first, OWNER, "herry");
        signUp(first, OTHER, "james");
        first.classTimesDataAccess().save(OWNER, CLASS_TIME);
        final SqliteDataAccessBundle reopened = new SqliteDataAccessBundle(dbPath());
        assertEquals(CLASS_TIME, reopened.classTimesDataAccess().load(OWNER));
        assertEquals("", reopened.classTimesDataAccess().load(OTHER));
    }

    @Test
    void replacingOrClearingOneScheduleDoesNotAffectAnotherOwner() {
        final SqliteDataAccessBundle bundle = new SqliteDataAccessBundle(dbPath());
        signUp(bundle, OWNER, "herry");
        signUp(bundle, OTHER, "james");
        final ClassTimesDataAccessInterface store = bundle.classTimesDataAccess();
        store.save(OWNER, CLASS_TIME);
        store.save(OTHER, CLASS_TIME);
        store.save(OWNER, "");
        assertEquals("", store.load(OWNER));
        assertEquals(CLASS_TIME, store.load(OTHER));
    }

    private String dbPath() {
        return directory.resolve("campusbuddy.db").toString();
    }

    private static void signUp(SqliteDataAccessBundle bundle, String userId, String username) {
        final User user = new CommonUserFactory().create(userId, username, bundle.passwordHasher().hash("secret1"));
        assertTrue(bundle.signupDataAccess().saveUser(user));
    }
}
