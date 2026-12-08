package interface_adapter.agenda;

import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

import interface_adapter.community.BrowseEventsPresenter;
import interface_adapter.community.CommunityEventsState.EventRow;
import use_case.view_agenda.AgendaEvent;
import use_case.view_agenda.ViewAgendaOutputData;

/** Formats domain results for the personal dashboard. */
public final class AgendaPresenter {
    private final ZoneId zone;

    public AgendaPresenter(ZoneId zone) {
        this.zone = zone;
    }

    AgendaSnapshot present(ViewAgendaOutputData result) {
        return new AgendaSnapshot(rows(result.plans()), rows(result.suggestions()), rows(result.discoveries()),
                result.freeTime(), result.startsInWindow());
    }

    private List<EventRow> rows(List<AgendaEvent> events) {
        return events.stream().map(event -> {
            return new EventRow(event, BrowseEventsPresenter.formatTimeRange(event.getStartsAt(), event.getEndsAt(),
                    zone));
        }).collect(Collectors.toList());
    }
}
