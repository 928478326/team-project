package use_case.view_agenda;

/** Loads the booked agenda or the full Today dashboard. */
public interface ViewAgendaInputBoundary {
    /**
     * Loads one student's agenda.
     * @param owner signed-in account
     * @param today whether to include suggestions and feedback
     * @return the requested agenda
     */
    ViewAgendaOutputData load(String owner, boolean today);
}
