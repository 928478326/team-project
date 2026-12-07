package app;

import java.time.Clock;
import java.util.UUID;

import entity.NotificationType;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.JoinEventController;
import interface_adapter.community.JoinEventPresenter;
import interface_adapter.community.LeaveEventController;
import interface_adapter.community.LeaveEventPresenter;
import use_case.join_event.JoinEventInteractor;
import use_case.leave_event.LeaveEventInteractor;
import view.CommunityEventsView;

/** Connects the activity detail actions to the signed-in student's attendance. */
final class AttendanceFeature {
    private AttendanceFeature() {
    }

    static void install(CommunityEventsView view, CommunityEventsViewModel model, DataAccessBundle campus,
            Clock clock) {
        final var join = new JoinEventInteractor(campus.joinEventDataAccess(), new JoinEventPresenter(model), clock);
        view.setJoinEventController(new JoinEventController(join));
        final var notices = new NotificationDelivery(campus.reminderNotificationStore(), clock);
        final var leave = new LeaveEventInteractor(campus.leaveEventDataAccess(), new LeaveEventPresenter(model),
                (event, student) -> {
                    notices.eventChanged(UUID.randomUUID().toString(), event.getCreatorId(),
                            NotificationType.EVENT_LEFT, event.getEventId(), event.getTitle());
                }, clock);
        view.setLeaveEventController(new LeaveEventController(leave));
    }
}
