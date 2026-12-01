package data_access.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.json.JSONArray;

import entity.CourseEnrollment;
import entity.User;
import use_case.edit_schedule.EditScheduleDataAccessInterface;
import use_case.match_course_buddies.MatchCourseBuddiesDataAccessInterface;

/** Stores course sections and looks up students enrolled in a requested set of courses. */
public final class SqliteScheduleDataAccess
        implements EditScheduleDataAccessInterface, MatchCourseBuddiesDataAccessInterface {
    private static final String ENROLLMENTS = "SELECT user_id, course_code, lec_section, tut_section "
            + "FROM course_enrollments WHERE ";
    private static final String IN_SET = " IN (SELECT value FROM json_each(?))";

    private final SqliteDatabase database;

    public SqliteScheduleDataAccess(SqliteDatabase database) {
        this.database = Objects.requireNonNull(database, "database must not be null");
    }

    @Override
    public List<CourseEnrollment> findEnrollmentsByUser(String userId) {
        return readEnrollments(ENROLLMENTS + "user_id = ? ORDER BY course_code", userId);
    }

    @Override
    public void saveEnrollment(CourseEnrollment enrollment) {
        update("INSERT INTO course_enrollments (user_id, course_code, lec_section, tut_section) VALUES (?,?,?,?) "
                        + "ON CONFLICT (user_id, course_code) DO UPDATE SET lec_section=excluded.lec_section, "
                        + "tut_section=excluded.tut_section",
                enrollment.getUserId(), enrollment.getCourseCode(), enrollment.getLecSection(),
                enrollment.getTutSection());
    }

    @Override
    public void deleteEnrollment(String userId, String courseCode) {
        update("DELETE FROM course_enrollments WHERE user_id=? AND course_code=?", userId, courseCode);
    }

    @Override
    public List<CourseEnrollment> findEnrollmentsByCourseCodes(Set<String> courseCodes) {
        return readEnrollments(ENROLLMENTS + "course_code" + IN_SET, jsonSet(courseCodes));
    }

    @Override
    public Map<String, User> findUsersByIds(Set<String> userIds) {
        final Map<String, User> result = new LinkedHashMap<>();
        try (Connection connection = database.openConnection();
                PreparedStatement sql = connection.prepareStatement("SELECT * FROM users WHERE user_id" + IN_SET)) {
            sql.setString(1, jsonSet(userIds));
            try (ResultSet rows = sql.executeQuery()) {
                while (rows.next()) {
                    final User user = SqliteUserDataAccess.readUser(rows);
                    result.put(user.getUserId(), user);
                }
            }
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Could not read course classmates.", ex);
        }
        return result;
    }

    private List<CourseEnrollment> readEnrollments(String query, String value) {
        final List<CourseEnrollment> result = new ArrayList<>();
        try (Connection connection = database.openConnection();
                PreparedStatement sql = connection.prepareStatement(query)) {
            sql.setString(1, value);
            try (ResultSet rows = sql.executeQuery()) {
                while (rows.next()) {
                    result.add(new CourseEnrollment(rows.getString("user_id"), rows.getString("course_code"),
                            rows.getString("lec_section"), rows.getString("tut_section")));
                }
            }
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Could not read course enrollments.", ex);
        }
        return result;
    }

    private void update(String query, String... values) {
        try (Connection connection = database.openConnection();
                PreparedStatement sql = connection.prepareStatement(query)) {
            for (int index = 0; index < values.length; index++) {
                sql.setString(index + 1, values[index]);
            }
            sql.executeUpdate();
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Could not save course enrollment.", ex);
        }
    }

    private static String jsonSet(Set<String> values) {
        return new JSONArray(Objects.requireNonNullElse(values, Set.of())).toString();
    }
}
