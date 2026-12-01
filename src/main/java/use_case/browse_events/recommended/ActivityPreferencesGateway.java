package use_case.browse_events.recommended;

import java.time.Instant;

/** Reads the signed-in student's preferences once per recommended activity feed. */
public interface ActivityPreferencesGateway {
    /**
     * Reads declared topics, weekly availability and the student's most recent explicit survey focus.
     * @param actor signed-in student
     * @param asOf cutoff for survey answers
     * @return personal event matching criteria
     */
    ActivityPreferences read(String actor, Instant asOf);
}
