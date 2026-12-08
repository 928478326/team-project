package interface_adapter.community;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import use_case.cancel_event.CancelEventInputData;
import use_case.cancel_event.CancelEventOutputData;
import use_case.edit_event.EditEventInputData;
import use_case.edit_event.EditEventOutputData;
import use_case.leave_event.LeaveEventInputData;
import use_case.leave_event.LeaveEventOutputData;

class EventActionAdaptersTest {

    private static final String EVENT_ID = "e-1";
    private static final String USER_ID = "u-james";

    private final CommunityEventsViewModel viewModel = new CommunityEventsViewModel();
    private final List<String> firedProperties = new ArrayList<>();

    EventActionAdaptersTest() {
        viewModel.addPropertyChangeListener(evt -> firedProperties.add(evt.getPropertyName()));
    }

    @Test
    void controllersPassTrimmedIdsToTheirUseCases() {
        final List<LeaveEventInputData> leaves = new ArrayList<>();
        final List<CancelEventInputData> cancels = new ArrayList<>();
        final List<EditEventInputData> edits = new ArrayList<>();

        new LeaveEventController(leaves::add).execute(" u-james ", " e-1 ");
        new CancelEventController(cancels::add).execute(USER_ID, EVENT_ID);
        new EditEventController(edits::add).execute(USER_ID, EVENT_ID, "Review", "Notes", "6", "2026-12-04 15:00",
                "2026-12-04 17:00");

        assertEquals(USER_ID, leaves.get(0).getUserId());
        assertEquals(EVENT_ID, leaves.get(0).getEventId());
        assertEquals(USER_ID, cancels.get(0).getUserId());
        assertEquals(EVENT_ID, cancels.get(0).getEventId());
        final EditEventInputData edit = edits.get(0);
        assertEquals(USER_ID, edit.getUserId());
        assertEquals(EVENT_ID, edit.getEventId());
        assertEquals("Review", edit.getTitle());
        assertEquals("Notes", edit.getDescription());
        assertEquals("6", edit.getCapacityText());
        assertEquals("2026-12-04 15:00", edit.getStartsAtLocalText());
        assertEquals("2026-12-04 17:00", edit.getEndsAtLocalText());
    }

    @Test
    void successfulActionsShowConfirmationAndClearError() {
        viewModel.getState().setErrorMessage("Earlier problem");

        new LeaveEventPresenter(viewModel).prepareSuccessView(new LeaveEventOutputData(EVENT_ID, "Review", "Left."));
        assertFeedback("Left.", "");
        new CancelEventPresenter(viewModel).prepareSuccessView(
                new CancelEventOutputData(EVENT_ID, "Review", 0, "Cancelled."));
        assertFeedback("Cancelled.", "");
        new EditEventPresenter(viewModel).prepareSuccessView(
                new EditEventOutputData(EVENT_ID, "Review", 6, Instant.parse("2026-12-04T20:00:00Z"), 0, "Saved."));
        assertFeedback("Saved.", "");
    }

    @Test
    void failedActionsShowTheErrorAndClearTheConfirmation() {
        viewModel.getState().setStatusMessage("Earlier confirmation");

        new LeaveEventPresenter(viewModel).prepareFailView("Cannot leave.");
        assertFeedback("", "Cannot leave.");
        new CancelEventPresenter(viewModel).prepareFailView("Cannot cancel.");
        assertFeedback("", "Cannot cancel.");
        new EditEventPresenter(viewModel).prepareFailView("Cannot edit.");
        assertFeedback("", "Cannot edit.");
    }

    private void assertFeedback(String status, String error) {
        final CommunityEventsState state = viewModel.getState();
        assertEquals(status, state.getStatusMessage());
        assertEquals(error, state.getErrorMessage());
        assertEquals(CommunityEventsViewModel.FEEDBACK_PROPERTY, firedProperties.get(firedProperties.size() - 1));
    }
}
