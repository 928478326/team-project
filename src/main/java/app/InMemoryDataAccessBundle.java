package app;

import java.time.Clock;

import data_access.in_memory.DemoDiscoveryProfiles;
import data_access.in_memory.InMemoryCampusBuddyStore;
import data_access.in_memory.InMemoryEventDataAccess;
import data_access.in_memory.InMemoryNotificationDataAccess;
import data_access.in_memory.InMemoryRatingDataAccess;
import data_access.in_memory.InMemoryRecommendationDataAccess;
import data_access.in_memory.InMemoryScheduleDataAccess;
import data_access.in_memory.InMemoryUserDataAccess;
import data_access.in_memory.Sha256PasswordHasher;
import data_access.social.MemorySocialTables;
import data_access.social.SocialTransactions;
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
 * Working in-memory {@link DataAccessBundle} backed by {@link InMemoryCampusBuddyStore}.
 * Enables every developer track to run and verify features independently from Day 1.
 */
public final class InMemoryDataAccessBundle extends AbstractGatewayBundle {

    private final SocialTransactions social;
    private final PasswordHasher passwordHasher = new Sha256PasswordHasher();
    private final InMemoryCampusBuddyStore store;
    private final InMemoryUserDataAccess userDao;
    private final InMemoryEventDataAccess eventDao;
    private final InMemoryScheduleDataAccess scheduleDao;
    private final InMemoryRatingDataAccess ratingDao;
    private final InMemoryRecommendationDataAccess recommendationDao;
    private final InMemoryNotificationDataAccess notificationDao = new InMemoryNotificationDataAccess();

    public InMemoryDataAccessBundle() {
        this(Clock.systemUTC());
    }

    /**
     * Creates the temporary campus for the launch date.
     * @param clock application clock
     */
    public InMemoryDataAccessBundle(Clock clock) {
        this.store = InMemoryCampusBuddyStore.createSeeded(passwordHasher, clock);
        social = new MemorySocialTables(store);
        DemoDiscoveryProfiles.seed(social, store.usersById());
        this.userDao = new InMemoryUserDataAccess(store);
        this.eventDao = new InMemoryEventDataAccess(store);
        this.scheduleDao = new InMemoryScheduleDataAccess(store);
        this.ratingDao = new InMemoryRatingDataAccess(store);
        this.recommendationDao = new InMemoryRecommendationDataAccess(store);
        seedNotifications();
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
    protected InMemoryEventDataAccess eventDataAccess() {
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

    private void seedNotifications() {
        NotificationDemoData.seed(userDao, notificationDao);
    }
}
