package data_access;

import use_case.browse_events.BrowseEventsDataAccessInterface;
import use_case.cancel_event.CancelEventDataAccessInterface;
import use_case.create_event.CreateEventDataAccessInterface;
import use_case.edit_event.EditEventDataAccessInterface;
import use_case.join_event.JoinEventDataAccessInterface;
import use_case.leave_event.LeaveEventDataAccessInterface;
import use_case.recommend_events.RecommendEventsDataAccessInterface;
import use_case.view_agenda.AgendaEventsDataAccessInterface;
import use_case.view_calendar.CalendarPeopleDataAccessInterface;
import use_case.view_calendar.ViewCalendarDataAccessInterface;

/** Ports supplied by each event repository to the application composition root. */
public interface EventDataAccess extends BrowseEventsDataAccessInterface,
        CreateEventDataAccessInterface,
        JoinEventDataAccessInterface,
        LeaveEventDataAccessInterface,
        EditEventDataAccessInterface,
        CancelEventDataAccessInterface,
        RecommendEventsDataAccessInterface,
        AgendaEventsDataAccessInterface,
        CalendarPeopleDataAccessInterface,
        ViewCalendarDataAccessInterface {
}
