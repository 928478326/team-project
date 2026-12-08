package app;

import java.awt.Component;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

import interface_adapter.SessionViewModel;
import interface_adapter.check_conflicts.ConflictCheckState;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.CreateEventController;
import interface_adapter.community.CreateEventPresenter;
import interface_adapter.social.SocialController;
import use_case.create_event.CreateEventInteractor;
import view.ActivityPeopleButton;
import view.CommunityEventsView;
import view.MainShellView;

/** Assembles the Community screen and its use cases. */
final class CommunityFeature {
    private final MainShellView mainShell;
    private final SessionViewModel activeSession;
    private final CommunityDirectoryFeature directory;
    private final CommunityEventsViewModel communityEventsViewModel;
    private final CommunityEventsView communityEventsView;
    private ActivityPeopleButton people;

    CommunityFeature(MainShellView mainShellView, SessionViewModel sessionViewModel) {
        mainShell = mainShellView;
        activeSession = sessionViewModel;
        communityEventsViewModel = new CommunityEventsViewModel();
        communityEventsView = new CommunityEventsView(communityEventsViewModel, sessionViewModel);
        directory = new CommunityDirectoryFeature(communityEventsView, sessionViewModel);
        mainShellView.addFeatureTab(
                communityEventsView.getViewName(),
                "Community",
                directory.panel(),
                directory::refresh);
        mainShellView.addFeatureTab("create_event", "Publish an activity", communityEventsView.createPage(),
                communityEventsView::refreshData);
    }

    void installAgenda(MainShellView shell, SessionViewModel session, AgendaFeature agenda) {
        agenda.install(shell, session, this::openActivity, () -> {
            directory.prepareForYou();
            shell.showTab(communityEventsView.getViewName());
        });
    }

    void openActivity(String id) {
        mainShell.showTab(communityEventsView.getViewName());
        directory.openEvent(id);
    }

    void enablePublicCards(SocialController social) {
        communityEventsView.enablePublicCards(social);
        if (people != null) {
            people.enableProfiles(social);
        }
    }

    void enablePlans(Consumer<Instant> openMonth) {
        communityEventsView.enablePlans(row -> openMonth.accept(row.getStartsAt()));
    }

    void wire(DataAccessBundle dataAccessBundle, Clock clock, ZoneId zoneId) {
        wire(dataAccessBundle, clock, zoneId, null);
    }

    void wire(DataAccessBundle dataAccessBundle, Clock clock, ZoneId zoneId,
            BiPredicate<Component, ConflictCheckState> decision) {
        directory.wire(dataAccessBundle, clock);
        ActivityFeedFeature.install(communityEventsView, communityEventsViewModel, dataAccessBundle, clock, zoneId,
                activeSession);
        final var createPresenter = new CreateEventPresenter(communityEventsViewModel);
        final var createInteractor = new CreateEventInteractor(
                dataAccessBundle.createEventDataAccess(), createPresenter, clock, zoneId);
        communityEventsView.setCreateEventController(new CreateEventController(createInteractor));
        AttendanceFeature.install(communityEventsView, communityEventsViewModel, dataAccessBundle, clock);
        people = new ActivityPeopleButton(activeSession, CalendarFeature.rosterLoader(dataAccessBundle));
        communityEventsView.setEventActions(people::display, people);
        EventActionsFeature.install(communityEventsView, communityEventsViewModel, activeSession, dataAccessBundle,
                clock, zoneId);
        ConflictFeature.install(mainShell, activeSession, communityEventsView, dataAccessBundle, zoneId, decision);
    }
}
