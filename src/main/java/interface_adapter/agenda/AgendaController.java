package interface_adapter.agenda;

import use_case.view_agenda.ViewAgendaInputBoundary;

/** Requests an agenda and converts its activity times for the dashboard. */
public final class AgendaController {
    private final ViewAgendaInputBoundary agenda;
    private final AgendaPresenter presenter;

    public AgendaController(ViewAgendaInputBoundary agenda, AgendaPresenter presenter) {
        this.agenda = agenda;
        this.presenter = presenter;
    }

    /**
     * Loads the requested dashboard.
     * @param owner signed-in account
     * @param today whether suggestions should be shown
     * @return dashboard display data
     */
    public AgendaSnapshot load(String owner, boolean today) {
        return presenter.present(agenda.load(owner, today));
    }

}
