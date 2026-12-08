package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import entity.Event;
import interface_adapter.community.CommunityEventsState.EventRow;
import use_case.browse_events.BrowseEventsOutputData.EventItem;

/** A cancelled activity is labelled as cancelled and is neither upcoming nor past. */
class CancelledActivityDisplayTest {
    private static final Instant START = Instant.parse("2026-12-07T15:30:00Z");
    private static final Event OPEN = new Event("event-open", "study", "host", "Review", "", 2, START);
    private static final int UPCOMING = 0;
    private static final int ANY_DATE = 1;
    private static final int PAST = 2;

    @Test
    void cancelledActivitiesAreListedOnlyUnderAnyDate() throws Exception {
        final List<EventRow> rows = List.of(row(OPEN, true), row(OPEN.cancel(), false), row(OPEN, false));

        assertEquals(List.of(true, false, false), shown(UPCOMING, rows));
        assertEquals(List.of(false, false, true), shown(PAST, rows));
        assertEquals(List.of(true, true, true), shown(ANY_DATE, rows));
    }

    @Test
    void aCancelledCardSaysCancelledEvenForSomeoneWhoJoined() throws Exception {
        final EventRow joined = new EventRow(new EventItem(OPEN.cancel(), "Study", "Host", 1, true, false), "Monday");
        final String description = SwingTestSupport.onEdt(() -> {
            return new ActivityTile(joined, false, () -> { }).getAccessibleContext().getAccessibleDescription();
        });
        assertEquals("Monday, Cancelled", description);
    }

    private static EventRow row(Event event, boolean open) {
        return new EventRow(new EventItem(event, "Study", "Host", 0, false, open), "Monday");
    }

    private static List<Boolean> shown(int dates, List<EventRow> rows) throws Exception {
        return SwingTestSupport.onEdt(() -> {
            final ActivityFilters filters = new ActivityFilters(() -> { }, () -> { }, () -> { });
            filters.reset(ActivityFilters.ALL, dates);
            return rows.stream().map(filters::includes).collect(Collectors.toList());
        });
    }
}
