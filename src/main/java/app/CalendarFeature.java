package app;

import java.time.ZoneId;

import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;
import interface_adapter.calendar.CalendarViewModel;
import interface_adapter.calendar.ViewCalendarController;
import interface_adapter.calendar.ViewCalendarPresenter;
import use_case.view_calendar.ViewCalendarInteractor;
import view.CalendarView;
import view.MainShellView;

/** Assembles the Calendar screen and its use cases. */
final class CalendarFeature {
    private final CalendarViewModel calendarViewModel;
    private final CalendarView calendarView;

    CalendarFeature(MainShellView mainShellView, SessionViewModel sessionViewModel) {
        calendarViewModel = new CalendarViewModel();
        calendarView = new CalendarView(calendarViewModel, sessionViewModel);
        mainShellView.addFeatureTab(
                calendarView.getViewName(),
                "Calendar",
                calendarView,
                calendarView::refreshData);
    }

    void wire(DataAccessBundle dataAccessBundle, ZoneId zoneId, SessionViewModel sessionViewModel) {
        final var calendarPresenter =
                new ViewCalendarPresenter(calendarViewModel, sessionViewModel, SwingUtilities::invokeLater);
        final var calendarInteractor = new ViewCalendarInteractor(
                dataAccessBundle.viewCalendarDataAccess(),
                dataAccessBundle.publicHolidayGateway(),
                dataAccessBundle.calendarExportGateway(),
                calendarPresenter,
                zoneId);
        calendarView.setViewCalendarController(new ViewCalendarController(calendarInteractor));
    }
}
