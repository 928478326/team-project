package app;

import java.time.Clock;

import data_access.social.CardStore;
import entity.DefaultCourseMatchStrategy;
import interface_adapter.SessionViewModel;
import interface_adapter.course_match.CourseMatchViewModel;
import interface_adapter.course_match.EditScheduleController;
import interface_adapter.course_match.EditSchedulePresenter;
import interface_adapter.course_match.MatchCourseBuddiesController;
import interface_adapter.course_match.MatchCourseBuddiesPresenter;
import interface_adapter.social.SocialController;
import use_case.edit_schedule.EditScheduleInteractor;
import use_case.match_course_buddies.MatchCourseBuddiesInteractor;
import view.CourseMatchView;
import view.MainShellView;

/** Assembles the CourseMatch screen and its use cases. */
final class CourseMatchFeature {
    private final CourseMatchViewModel courseMatchViewModel;
    private final CourseMatchView courseMatchView;

    CourseMatchFeature(MainShellView mainShellView, SessionViewModel sessionViewModel) {
        courseMatchViewModel = new CourseMatchViewModel();
        courseMatchView = new CourseMatchView(courseMatchViewModel, sessionViewModel);
        mainShellView.addFeatureTab(
                courseMatchView.getViewName(),
                "Course Match",
                courseMatchView,
                courseMatchView::refreshMatches);
        mainShellView.addFeatureTab("schedule", "Courses & free time", courseMatchView.getSchedulePage(),
                courseMatchView::refreshSchedule);
    }

    void enableAvailability(SocialController social) {
        courseMatchView.enableAvailability(social);
    }

    void wire(DataAccessBundle dataAccessBundle, Clock clock) {
        final var schedulePresenter = new EditSchedulePresenter(courseMatchViewModel);
        final var scheduleInteractor = new EditScheduleInteractor(
                dataAccessBundle.editScheduleDataAccess(),
                dataAccessBundle.courseCatalogGateway(),
                schedulePresenter);
        courseMatchView.setEditScheduleController(new EditScheduleController(scheduleInteractor));
        final var matchPresenter = new MatchCourseBuddiesPresenter(courseMatchViewModel);
        final var matchInteractor = new MatchCourseBuddiesInteractor(
                dataAccessBundle.matchCourseBuddiesDataAccess(),
                new DefaultCourseMatchStrategy(),
                matchPresenter, new CardStore(dataAccessBundle.socialTransactions(), clock)::acceptsMatches);
        courseMatchView.setMatchCourseBuddiesController(
                new MatchCourseBuddiesController(matchInteractor));
    }
}
