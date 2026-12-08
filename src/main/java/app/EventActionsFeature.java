package app;

import java.time.Clock;
import java.time.ZoneId;

import interface_adapter.SessionViewModel;
import interface_adapter.community.CancelEventController;
import interface_adapter.community.CancelEventPresenter;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.EditEventController;
import interface_adapter.community.EditEventPresenter;
import use_case.cancel_event.CancelEventInteractor;
import use_case.edit_event.EditEventInteractor;
import view.CommunityEventsView;
import view.EventActionButtons;

/** Wires the organizer's edit and cancel actions into the activity details. */
final class EventActionsFeature {

    private EventActionsFeature() {
    }

    /**
     * Builds the edit and cancel use cases and puts their buttons on the activity details.
     *
     * @param view Community screen
     * @param viewModel Community screen state, which the presenters update
     * @param session signed-in student
     * @param bundle data access
     * @param clock app clock
     * @param zoneId zone used to read the edited start time
     */
    static void install(CommunityEventsView view, CommunityEventsViewModel viewModel, SessionViewModel session,
            DataAccessBundle bundle, Clock clock, ZoneId zoneId) {
        final EventChangeNotices notices = new EventChangeNotices(
                new NotificationDelivery(bundle.reminderNotificationStore(), clock), clock);
        final EditEventInteractor edit = new EditEventInteractor(
                bundle.editEventDataAccess(), new EditEventPresenter(viewModel), notices, clock, zoneId);
        final CancelEventInteractor cancel = new CancelEventInteractor(
                bundle.cancelEventDataAccess(), new CancelEventPresenter(viewModel), notices, clock);
        new EventActionButtons(viewModel, session, new EditEventController(edit), new CancelEventController(cancel))
                .attachTo(view);
    }
}
