package app;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;
import interface_adapter.calendar.CalendarRosterLoader;
import interface_adapter.calendar.CalendarRosterState;
import interface_adapter.calendar.CalendarViewModel;
import interface_adapter.calendar.ViewCalendarController;
import interface_adapter.calendar.ViewCalendarPresenter;
import interface_adapter.social.SocialController;
import use_case.view_calendar.EventRoster;
import use_case.view_calendar.ViewCalendarInteractor;
import view.CalendarView;
import view.MainShellView;

/** Assembles the Calendar screen and its use cases. */
final class CalendarFeature {
    private final MainShellView shell;
    private final CalendarViewModel calendarViewModel;
    private final CalendarView calendarView;

    CalendarFeature(MainShellView mainShellView, SessionViewModel sessionViewModel, Clock clock) {
        shell = mainShellView;
        calendarViewModel = new CalendarViewModel();
        calendarView = new CalendarView(calendarViewModel, sessionViewModel, clock);
        mainShellView.addFeatureTab(
                calendarView.getViewName(),
                "Calendar",
                calendarView,
                calendarView::refreshData);
    }

    /**
     * Opens who is going to an activity, for its organizer or a student who joined it.
     *
     * @param dataAccessBundle data access
     * @return loads an activity's organizer and participants
     */
    static CalendarRosterLoader rosterLoader(DataAccessBundle dataAccessBundle) {
        return (owner, event) -> {
            return new CalendarRosterState(EventRoster.load(dataAccessBundle.calendarPeopleDataAccess(), owner, event));
        };
    }

    void openActivityMonth(Instant start) {
        calendarView.prepareMonth(YearMonth.from(start.atZone(calendarViewModel.getState().getDisplayZone())));
        shell.showTab(calendarView.getViewName());
    }

    void enablePublicCards(SocialController social) {
        calendarView.enablePublicCards(social);
    }

    void setFeedbackAction(BiConsumer<String, String> feedback) {
        calendarView.setFeedbackAction(feedback);
    }

    void wire(DataAccessBundle dataAccessBundle, ZoneId zoneId, SessionViewModel sessionViewModel,
            Consumer<String> manage) {
        calendarView.setActivitySources(rosterLoader(dataAccessBundle), manage);
        final var calendarPresenter =
                new ViewCalendarPresenter(calendarViewModel, sessionViewModel, SwingUtilities::invokeLater);
        final var calendarInteractor = new ViewCalendarInteractor(
                dataAccessBundle.viewCalendarDataAccess(),
                dataAccessBundle.publicHolidayGateway(),
                dataAccessBundle.calendarExportGateway(),
                calendarPresenter,
                zoneId);
        calendarView.setViewCalendarController(new ViewCalendarController(calendarInteractor));
        calendarView.setAdjacentReader((owner, month) -> {
            final var model = new CalendarViewModel();
            final var presenter = new ViewCalendarPresenter(model, sessionViewModel);
            final var reader = new ViewCalendarInteractor(dataAccessBundle.viewCalendarDataAccess(),
                    dataAccessBundle.publicHolidayGateway(), dataAccessBundle.calendarExportGateway(), presenter,
                    zoneId);
            new ViewCalendarController(reader).loadMonth(owner, month.getYear(), month.getMonthValue());
            return model.getState();
        });
    }
}
