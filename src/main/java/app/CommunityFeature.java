package app;

import java.time.Clock;
import java.time.ZoneId;

import interface_adapter.SessionViewModel;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.CreateEventController;
import interface_adapter.community.CreateEventPresenter;
import interface_adapter.community.JoinEventController;
import interface_adapter.community.JoinEventPresenter;
import interface_adapter.social.SocialController;
import use_case.create_event.CreateEventInteractor;
import use_case.join_event.JoinEventInteractor;
import view.CommunityEventsView;
import view.MainShellView;

/** Assembles the Community screen and its use cases. */
final class CommunityFeature {
    private final CommunityDirectoryFeature directory;
    private final CommunityEventsViewModel communityEventsViewModel;
    private final CommunityEventsView communityEventsView;

    CommunityFeature(MainShellView mainShellView, SessionViewModel sessionViewModel) {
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
        agenda.install(shell, session, id -> {
            shell.showTab(communityEventsView.getViewName());
            directory.openEvent(id);
        });
    }

    void enablePublicCards(SocialController social) {
        communityEventsView.enablePublicCards(social);
    }

    void wire(DataAccessBundle dataAccessBundle, Clock clock, ZoneId zoneId) {
        directory.wire(dataAccessBundle, clock);
        ActivityFeedFeature.install(communityEventsView, communityEventsViewModel, dataAccessBundle, clock, zoneId);
        final var createPresenter = new CreateEventPresenter(communityEventsViewModel);
        final var createInteractor = new CreateEventInteractor(
                dataAccessBundle.createEventDataAccess(), createPresenter, clock, zoneId);
        communityEventsView.setCreateEventController(new CreateEventController(createInteractor));
        final var joinPresenter = new JoinEventPresenter(communityEventsViewModel);
        final var joinInteractor = new JoinEventInteractor(
                dataAccessBundle.joinEventDataAccess(), joinPresenter, clock);
        communityEventsView.setJoinEventController(new JoinEventController(joinInteractor));
    }
}
