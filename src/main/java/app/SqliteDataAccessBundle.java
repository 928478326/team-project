package app;

import data_access.social.SocialTransactions;
import data_access.sqlite.Pbkdf2PasswordHasher;
import data_access.sqlite.SqliteDatabase;
import data_access.sqlite.SqliteEventDataAccess;
import data_access.sqlite.SqliteNotificationDataAccess;
import data_access.sqlite.SqliteRatingDataAccess;
import data_access.sqlite.SqliteRecommendationDataAccess;
import data_access.sqlite.SqliteScheduleDataAccess;
import data_access.sqlite.SqliteSocialTables;
import data_access.sqlite.SqliteUserDataAccess;
import entity.PasswordHasher;
import use_case.edit_profile.EditProfileDataAccessInterface;
import use_case.edit_schedule.EditScheduleDataAccessInterface;
import use_case.login.LoginDataAccessInterface;
import use_case.mark_notification_read.MarkNotificationReadDataAccessInterface;
import use_case.match_course_buddies.MatchCourseBuddiesDataAccessInterface;
import use_case.rate_buddy.RateBuddyDataAccessInterface;
import use_case.recommend_buddies.RecommendBuddiesDataAccessInterface;
import use_case.remind_events.ReminderNotificationStore;
import use_case.signup.SignupDataAccessInterface;
import use_case.view_notifications.ViewNotificationsDataAccessInterface;
import use_case.view_rateable_buddies.ViewRateableBuddiesDataAccessInterface;

/**
 * SQLite wiring for the persistent account MVP. Feature DAOs share the database handle.
 */
public final class SqliteDataAccessBundle extends AbstractGatewayBundle {

    private final SocialTransactions social;
    private final PasswordHasher passwordHasher = new Pbkdf2PasswordHasher();
    private final SqliteUserDataAccess userDao;
    private final SqliteEventDataAccess eventDao;
    private final SqliteScheduleDataAccess scheduleDao;
    private final SqliteRatingDataAccess ratingDao;
    private final SqliteRecommendationDataAccess recommendationDao;
    private final SqliteNotificationDataAccess notificationDao;

    public SqliteDataAccessBundle(String dbFilePath) {
        this(new SqliteDatabase(dbFilePath));
    }

    private SqliteDataAccessBundle(SqliteDatabase database) {
        super(database);
        database.initializeSchema();
        social = new SqliteSocialTables(database);

        this.userDao = new SqliteUserDataAccess(database);
        this.eventDao = new SqliteEventDataAccess(database);
        this.scheduleDao = new SqliteScheduleDataAccess(database);
        this.ratingDao = new SqliteRatingDataAccess(database);
        this.recommendationDao = new SqliteRecommendationDataAccess(database);
        this.notificationDao = new SqliteNotificationDataAccess(database);
    }

    /**
     * Opens the desktop campus and installs any missing sample accounts.
     * @param dbFilePath path to the persistent campus database
     * @return the initialized campus
     */
    public static SqliteDataAccessBundle withSampleAccounts(String dbFilePath) {
        final SqliteDatabase database = new SqliteDatabase(dbFilePath);
        final SqliteDataAccessBundle campus = new SqliteDataAccessBundle(database);
        database.addSampleAccounts(campus.passwordHasher());
        return campus;
    }

    @Override
    public SocialTransactions socialTransactions() {
        return social;
    }

    @Override
    public PasswordHasher passwordHasher() {
        return passwordHasher;
    }

    @Override
    public SignupDataAccessInterface signupDataAccess() {
        return userDao;
    }

    @Override
    public LoginDataAccessInterface loginDataAccess() {
        return userDao;
    }

    @Override
    public EditScheduleDataAccessInterface editScheduleDataAccess() {
        return scheduleDao;
    }

    @Override
    public MatchCourseBuddiesDataAccessInterface matchCourseBuddiesDataAccess() {
        return scheduleDao;
    }

    @Override
    public ViewRateableBuddiesDataAccessInterface viewRateableBuddiesDataAccess() {
        return ratingDao;
    }

    @Override
    public RateBuddyDataAccessInterface rateBuddyDataAccess() {
        return ratingDao;
    }

    @Override
    public EditProfileDataAccessInterface editProfileDataAccess() {
        return userDao;
    }

    @Override
    public RecommendBuddiesDataAccessInterface recommendBuddiesDataAccess() {
        return recommendationDao;
    }

    @Override
    protected SqliteEventDataAccess eventDataAccess() {
        return eventDao;
    }

    @Override
    public ViewNotificationsDataAccessInterface viewNotificationsDataAccess() {
        return notificationDao;
    }

    @Override
    public MarkNotificationReadDataAccessInterface markNotificationReadDataAccess() {
        return notificationDao;
    }

    @Override
    public ReminderNotificationStore reminderNotificationStore() {
        return notificationDao;
    }
}
