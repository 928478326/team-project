package use_case.view_agenda;

import java.time.Instant;
import java.util.function.ToIntBiFunction;

/** Personal information needed only by the Today dashboard. */
public interface AgendaContextGateway {
    /**
     * Reads the student's weekly availability.
     * @param owner signed-in account
     * @return weekly intervals
     */
    String weeklyTimes(String owner);

    /**
     * Reads preferences once for this refresh.
     * @param owner signed-in account
     * @return activity relevance function
     */
    ToIntBiFunction<String, Instant> eventScorer(String owner);

    /**
     * Counts shared meetups awaiting a response.
     * @param owner signed-in account
     * @param now agenda request time
     * @return number of unanswered entries
     */
    long unanswered(String owner, Instant now);
}
