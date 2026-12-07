package app;

import java.time.Clock;
import java.time.ZoneId;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Predicate;

import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;
import interface_adapter.notifications.MarkNotificationReadController;
import interface_adapter.notifications.MarkNotificationReadPresenter;
import interface_adapter.notifications.NotificationViewModel;
import interface_adapter.notifications.RemindEventsController;
import interface_adapter.notifications.RemindEventsPresenter;
import interface_adapter.notifications.ViewNotificationsController;
import interface_adapter.notifications.ViewNotificationsPresenter;
import use_case.mark_notification_read.MarkNotificationReadInteractor;
import use_case.remind_events.RemindEventsInteractor;
import use_case.view_notifications.ViewNotificationsInteractor;
import view.MainShellView;
import view.NotificationBell;
import view.NotificationPanel;

/** Composition root for the notification center. */
final class NotificationFeature {
    private NotificationFeature() {
    }

    static void install(MainShellView shell, SessionViewModel session, DataAccessBundle bundle,
            ZoneId zoneId, Clock clock, Predicate<String> feedback) {
        final NotificationViewModel model = new NotificationViewModel(session, NotificationFeature::runOnEdt);
        final Executor worker = Executors.newSingleThreadExecutor(task -> {
            final Thread thread = new Thread(task, "notification-worker");
            thread.setDaemon(true);
            return thread;
        });
        final ViewNotificationsController viewController = new ViewNotificationsController(
                new ViewNotificationsInteractor(bundle.viewNotificationsDataAccess(),
                        new ViewNotificationsPresenter(model, zoneId)));
        final MarkNotificationReadController readController = new MarkNotificationReadController(
                new MarkNotificationReadInteractor(bundle.markNotificationReadDataAccess(),
                        new MarkNotificationReadPresenter(model)));
        final NotificationPanel panel = new NotificationPanel(model, viewController, readController, worker);
        configureReminders(panel, model, viewController, bundle, clock);
        panel.setOpenAction(new NotificationRoutes(shell, feedback)::open);
        shell.addFeatureTab(NotificationViewModel.VIEW_NAME, "Notifications", panel, panel::refreshData);
        final NotificationBell bell = new NotificationBell(model,
                () -> {
                    shell.showTab(NotificationViewModel.VIEW_NAME);
                });
        shell.addHeaderAction(NotificationViewModel.VIEW_NAME, bell);
        session.addPropertyChangeListener(event -> {
            if (SessionViewModel.STATE_PROPERTY.equals(event.getPropertyName())) {
                panel.refreshData();
            }
        });
        panel.refreshData();
    }

    private static void configureReminders(NotificationPanel panel, NotificationViewModel model,
            ViewNotificationsController viewController, DataAccessBundle bundle, Clock clock) {
        final NotificationReminderSources sources = new NotificationReminderSources(
                bundle.viewCalendarDataAccess(), bundle.viewRateableBuddiesDataAccess());
        final RemindEventsPresenter presenter = new RemindEventsPresenter(model, viewController::execute);
        final RemindEventsController controller = new RemindEventsController(new RemindEventsInteractor(
                sources, sources, bundle.reminderNotificationStore(), presenter, clock));
        panel.setRefreshAction(controller::execute);
    }

    private static void runOnEdt(Runnable task) {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        }
        else {
            SwingUtilities.invokeLater(task);
        }
    }
}
