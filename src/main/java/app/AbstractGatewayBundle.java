package app;

import data_access.EventDataAccess;
import data_access.gateway.HttpLlmProfileEnrichmentGateway;
import data_access.gateway.HttpLlmRecommendationGateway;
import data_access.gateway.IcsCalendarExporter;
import data_access.gateway.LocalUoftCourseCatalogGateway;
import data_access.gateway.NagerPublicHolidayGateway;
import data_access.gateway.RuleBasedExplanationFallback;
import data_access.in_memory.InMemoryClassTimesDataAccess;
import data_access.sqlite.SqliteClassTimesDataAccess;
import data_access.sqlite.SqliteDatabase;
import use_case.browse_events.BrowseEventsDataAccessInterface;
import use_case.create_event.CreateEventDataAccessInterface;
import use_case.edit_class_times.ClassTimesDataAccessInterface;
import use_case.edit_profile.LlmProfileEnrichmentGateway;
import use_case.edit_schedule.CourseCatalogGateway;
import use_case.join_event.JoinEventDataAccessInterface;
import use_case.leave_event.LeaveEventDataAccessInterface;
import use_case.recommend_buddies.LlmRecommendationGateway;
import use_case.recommend_events.RecommendEventsDataAccessInterface;
import use_case.view_agenda.AgendaEventsDataAccessInterface;
import use_case.view_calendar.CalendarExportGateway;
import use_case.view_calendar.CalendarPeopleDataAccessInterface;
import use_case.view_calendar.PublicHolidayGateway;
import use_case.view_calendar.ViewCalendarDataAccessInterface;

/** Supplies the external services shared by the SQLite and in-memory configurations. */
abstract class AbstractGatewayBundle implements DataAccessBundle {
    private final LlmProfileEnrichmentGateway profileGateway = new HttpLlmProfileEnrichmentGateway();
    private final PublicHolidayGateway holidayGateway = new NagerPublicHolidayGateway();
    private final CalendarExportGateway exportGateway = new IcsCalendarExporter();
    private final CourseCatalogGateway courseCatalogGateway = new LocalUoftCourseCatalogGateway();
    private final LlmRecommendationGateway primaryLlmGateway = new HttpLlmRecommendationGateway();
    private final LlmRecommendationGateway fallbackLlmGateway = new RuleBasedExplanationFallback();

    private final ClassTimesDataAccessInterface classTimesDao;

    AbstractGatewayBundle() {
        classTimesDao = new InMemoryClassTimesDataAccess();
    }

    AbstractGatewayBundle(SqliteDatabase database) {
        classTimesDao = new SqliteClassTimesDataAccess(database);
    }

    @Override
    public ClassTimesDataAccessInterface classTimesDataAccess() {
        return classTimesDao;
    }

    @Override
    public LlmProfileEnrichmentGateway profileEnrichmentGateway() {
        return profileGateway;
    }

    @Override
    public PublicHolidayGateway publicHolidayGateway() {
        return holidayGateway;
    }

    @Override
    public CalendarExportGateway calendarExportGateway() {
        return exportGateway;
    }

    @Override
    public CourseCatalogGateway courseCatalogGateway() {
        return courseCatalogGateway;
    }

    @Override
    public LlmRecommendationGateway primaryLlmGateway() {
        return primaryLlmGateway;
    }

    @Override
    public LlmRecommendationGateway fallbackLlmGateway() {
        return fallbackLlmGateway;
    }

    protected abstract EventDataAccess eventDataAccess();

    @Override
    public CalendarPeopleDataAccessInterface calendarPeopleDataAccess() {
        return eventDataAccess();
    }

    @Override
    public AgendaEventsDataAccessInterface agendaEventsDataAccess() {
        return eventDataAccess();
    }

    @Override
    public ViewCalendarDataAccessInterface viewCalendarDataAccess() {
        return eventDataAccess();
    }

    @Override
    public JoinEventDataAccessInterface joinEventDataAccess() {
        return eventDataAccess();
    }

    @Override
    public LeaveEventDataAccessInterface leaveEventDataAccess() {
        return eventDataAccess();
    }

    @Override
    public EventDataAccess editEventDataAccess() {
        return eventDataAccess();
    }

    @Override
    public EventDataAccess cancelEventDataAccess() {
        return eventDataAccess();
    }

    @Override
    public CreateEventDataAccessInterface createEventDataAccess() {
        return eventDataAccess();
    }

    @Override
    public RecommendEventsDataAccessInterface recommendEventsDataAccess() {
        return eventDataAccess();
    }

    @Override
    public BrowseEventsDataAccessInterface browseEventsDataAccess() {
        return eventDataAccess();
    }
}
