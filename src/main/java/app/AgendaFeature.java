package app;

import java.time.Clock;
import java.time.ZoneId;
import java.util.concurrent.ForkJoinPool;
import java.util.function.Consumer;

import data_access.social.AgendaContextStore;
import interface_adapter.SessionViewModel;
import interface_adapter.agenda.AgendaController;
import interface_adapter.agenda.AgendaPresenter;
import interface_adapter.community.CommunityEventsViewModel;
import use_case.view_agenda.ViewAgendaInteractor;
import view.CampusAgendaView;
import view.MainShellView;

/** Loads the current campus day for Today. */
final class AgendaFeature {
    private final AgendaController controller;
    private final Clock clock;
    private final DataAccessBundle campus;

    AgendaFeature(DataAccessBundle data, Clock clock, ZoneId zone) {
        campus = data;
        this.clock = clock.withZone(zone);
        final var context = new AgendaContextStore(data.socialTransactions());
        controller = new AgendaController(new ViewAgendaInteractor(data.agendaEventsDataAccess(), context,
                this.clock), new AgendaPresenter(zone));
    }

    void install(MainShellView shell, SessionViewModel session, Consumer<String> openEvent, Runnable openForYou) {
        final var picks = new CommunityEventsViewModel();
        final var recommendations = ActivityFeedFeature.personalized(campus, clock, clock.getZone(), picks,
                actor -> actor.equals(session.getState().getUserId()), session);
        final var view = new CampusAgendaView(shell, session, clock,
                owner -> controller.load(owner, true), openEvent, picks, openForYou);
        shell.addFeatureTab(view.getViewName(), "Today", view, () -> {
            view.refreshData();
            recommendations.loadHomePicks(session.getState().getUserId(), ForkJoinPool.commonPool());
        });
    }
}
