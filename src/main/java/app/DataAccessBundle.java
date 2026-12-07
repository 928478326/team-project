package app;

import data_access.social.SocialTransactions;
import entity.PasswordHasher;
import use_case.browse_events.BrowseEventsDataAccessInterface;
import use_case.create_event.CreateEventDataAccessInterface;
import use_case.edit_class_times.ClassTimesDataAccessInterface;
import use_case.edit_profile.EditProfileDataAccessInterface;
import use_case.edit_profile.LlmProfileEnrichmentGateway;
import use_case.edit_schedule.CourseCatalogGateway;
import use_case.edit_schedule.EditScheduleDataAccessInterface;
import use_case.join_event.JoinEventDataAccessInterface;
import use_case.leave_event.LeaveEventDataAccessInterface;
import use_case.login.LoginDataAccessInterface;
import use_case.match_course_buddies.MatchCourseBuddiesDataAccessInterface;
import use_case.rate_buddy.RateBuddyDataAccessInterface;
import use_case.recommend_buddies.LlmRecommendationGateway;
import use_case.recommend_buddies.RecommendBuddiesDataAccessInterface;
import use_case.recommend_events.RecommendEventsDataAccessInterface;
import use_case.signup.SignupDataAccessInterface;
import use_case.view_agenda.AgendaEventsDataAccessInterface;
import use_case.view_calendar.CalendarExportGateway;
import use_case.view_calendar.CalendarPeopleDataAccessInterface;
import use_case.view_calendar.PublicHolidayGateway;
import use_case.view_calendar.ViewCalendarDataAccessInterface;
import use_case.view_rateable_buddies.ViewRateableBuddiesDataAccessInterface;

/**
 * Abstract Factory interface supplying every Data Access Interface and External Gateway
 * needed by {@link AppBuilder}.
 *
 * <p>Allows the composition root to switch seamlessly between {@link InMemoryDataAccessBundle}
 * (Day-1 parallel development &amp; fast testing) and {@link SqliteDataAccessBundle} (production)
 * without modifying a single Interactor, Presenter, Controller, or View (DIP + Abstract Factory).
 */
public interface DataAccessBundle extends NotificationDataAccessBundle {

    /**
     * Provides password hashing for account creation and login.
     * @return the password hashing service used by signup and login
     */
    PasswordHasher passwordHasher();

    /**
     * Supplies storage shared by social features.
     * @return the social transaction provider
     */
    SocialTransactions socialTransactions();

    /**
     * Supports registering a new account.
     * @return the account registration store
     */
    SignupDataAccessInterface signupDataAccess();

    /**
     * Looks up accounts during login.
     * @return the account lookup used for authentication
     */
    LoginDataAccessInterface loginDataAccess();

    /**
     * Lists community events and participation.
     * @return the community event query port
     */
    BrowseEventsDataAccessInterface browseEventsDataAccess();

    /**
     * Provides event and participation reads for personalized activities.
     * @return recommendation data access
     */
    RecommendEventsDataAccessInterface recommendEventsDataAccess();

    /**
     * Publishes events with a capacity and start time.
     * @return the store used to publish community events
     */
    CreateEventDataAccessInterface createEventDataAccess();

    /**
     * Reserves a place at an event.
     * @return the atomic event participation store
     */
    JoinEventDataAccessInterface joinEventDataAccess();

    /**
     * Releases a student's place at an upcoming event.
     * @return the atomic withdrawal store
     */
    LeaveEventDataAccessInterface leaveEventDataAccess();

    /**
     * Loads events joined by a student.
     * @return the personal calendar query port
     */
    ViewCalendarDataAccessInterface viewCalendarDataAccess();

    /**
     * Supplies the organizer and registered participants of a calendar activity.
     * @return activity roster queries
     */
    CalendarPeopleDataAccessInterface calendarPeopleDataAccess();

    /**
     * Reads personal agenda rows.
     * @return upcoming events query
     */
    AgendaEventsDataAccessInterface agendaEventsDataAccess();

    /**
     * Looks up holidays for the calendar.
     * @return the Canadian holiday lookup
     */
    PublicHolidayGateway publicHolidayGateway();

    /**
     * Writes a calendar export.
     * @return the iCalendar file exporter
     */
    CalendarExportGateway calendarExportGateway();

    /**
     * Reads and changes course enrollments.
     * @return the enrollment store for schedule edits
     */
    EditScheduleDataAccessInterface editScheduleDataAccess();

    /**
     * Resolves course codes to titles.
     * @return the course title lookup
     */
    CourseCatalogGateway courseCatalogGateway();

    /**
     * Finds students with overlapping schedules.
     * @return the query port for matching course enrollments
     */
    MatchCourseBuddiesDataAccessInterface matchCourseBuddiesDataAccess();

    /**
     * Finds past meetups eligible for feedback.
     * @return the shared meetup and prior rating query port
     */
    ViewRateableBuddiesDataAccessInterface viewRateableBuddiesDataAccess();

    /**
     * Records feedback for a shared meetup.
     * @return the store for submitting and revising buddy ratings
     */
    RateBuddyDataAccessInterface rateBuddyDataAccess();

    /**
     * Reads and updates the signed-in profile.
     * @return the owner profile store
     */
    EditProfileDataAccessInterface editProfileDataAccess();

    /**
     * Supplies the gateway used to generate a hidden profile summary on save.
     * @return the profile enrichment service
     */
    LlmProfileEnrichmentGateway profileEnrichmentGateway();

    /**
     * Looks up candidate buddies and common activities.
     * @return the candidate and shared activity query port
     */
    RecommendBuddiesDataAccessInterface recommendBuddiesDataAccess();

    /**
     * Generates explanations for a recommendation.
     * @return the primary recommendation explanation service
     */
    LlmRecommendationGateway primaryLlmGateway();

    /**
     * Supplies explanations when the primary service is unavailable.
     * @return the offline recommendation explanation service
     */
    LlmRecommendationGateway fallbackLlmGateway();

    /**
     * Provides the student's confirmed course timetable store.
     * @return class times persistence port
     */
    ClassTimesDataAccessInterface classTimesDataAccess();
}
