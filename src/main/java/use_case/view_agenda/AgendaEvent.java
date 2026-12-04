package use_case.view_agenda;

import entity.Event;
import entity.EventListing;

/** Participation and display details returned by the agenda query. */
public final class AgendaEvent extends EventListing {
    public AgendaEvent(Event event, String community, String organizer, int count, boolean joined) {
        super(event, community, organizer, count, joined, true);
    }
}
