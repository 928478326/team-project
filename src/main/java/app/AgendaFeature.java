package app;

import java.time.Clock;
import java.time.ZoneId;
import java.util.List;

import data_access.social.AgendaContextStore;
import interface_adapter.SessionViewModel;
import interface_adapter.agenda.AgendaController;
import interface_adapter.agenda.AgendaPresenter;
import interface_adapter.community.CommunityEventsState.EventRow;
import use_case.view_agenda.ViewAgendaInteractor;
import view.CampusAgendaView;
import view.CommunityEventsView;
import view.MainShellView;

/** Wires the personal agenda into Today and My Plans. */
final class AgendaFeature {
    private final AgendaController controller;
    private final Clock clock;
    private final ZoneId zone;

    AgendaFeature(DataAccessBundle data, Clock clock, ZoneId zone) {
        this.zone = zone;
        this.clock = clock;
        final var context = new AgendaContextStore(data.socialTransactions(), data.viewRateableBuddiesDataAccess());
        controller = new AgendaController(new ViewAgendaInteractor(data.agendaEventsDataAccess(), context,
                clock.withZone(zone)), new AgendaPresenter(zone));
    }

    void install(MainShellView shell, SessionViewModel session, CommunityEventsView activities) {
        for (boolean today : new boolean[]{true, false}) {
            final var view = new CampusAgendaView(shell, session, clock.withZone(zone), today, controller::load, id -> {
                shell.showTab(activities.getViewName());
                activities.selectEvent(id);
            });
            shell.addFeatureTab(view.getViewName(), view.getViewName(), view, view::refreshData);
        }
    }

    List<EventRow> upcoming(String owner) {
        return controller.load(owner, false).plans();
    }
}
