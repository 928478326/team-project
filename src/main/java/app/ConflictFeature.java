package app;

import java.time.ZoneId;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;
import interface_adapter.check_conflicts.CheckConflictsController;
import interface_adapter.check_conflicts.CheckConflictsPresenter;
import interface_adapter.check_conflicts.CheckConflictsViewModel;
import interface_adapter.class_times.ClassTimesController;
import interface_adapter.class_times.ClassTimesPresenter;
import interface_adapter.class_times.ClassTimesViewModel;
import use_case.check_conflicts.CheckConflictsInteractor;
import use_case.edit_class_times.ClassTimesInteractor;
import view.ClassTimesPanel;
import view.CommunityEventsView;
import view.ConflictJoinPrompt;
import view.MainShellView;

/** Assembles the independent conflict and course-time editing use cases. */
final class ConflictFeature {
    private ConflictFeature() {
    }

    static void install(MainShellView shell, SessionViewModel session, CommunityEventsView community,
            DataAccessBundle bundle, ZoneId zone) {
        installEditor(shell, session, bundle);
        final CheckConflictsViewModel model = new CheckConflictsViewModel();
        final ConflictEventSources events = new ConflictEventSources(bundle.joinEventDataAccess(),
                bundle.viewCalendarDataAccess(), zone);
        final CheckConflictsInteractor interactor = new CheckConflictsInteractor(events,
                bundle.classTimesDataAccess()::load, new CheckConflictsPresenter(model), zone);
        community.setConflictJoinPrompt(new ConflictJoinPrompt(new CheckConflictsController(interactor), model));
    }

    private static void installEditor(MainShellView shell, SessionViewModel session, DataAccessBundle bundle) {
        final ClassTimesViewModel model = new ClassTimesViewModel();
        final ClassTimesInteractor interactor = new ClassTimesInteractor(bundle.classTimesDataAccess(),
                new ClassTimesPresenter(model, session, SwingUtilities::invokeLater));
        final Executor worker = Executors.newSingleThreadExecutor(task -> {
            final Thread thread = new Thread(task, "class-times-worker");
            thread.setDaemon(true);
            return thread;
        });
        final ClassTimesPanel panel = new ClassTimesPanel(model, session, new ClassTimesController(interactor), worker);
        shell.addFeatureTab(ClassTimesViewModel.VIEW_NAME, "Course Times", panel, panel::onActivated);
    }
}
