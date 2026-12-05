package app;

import java.time.Clock;
import java.time.ZoneId;

import interface_adapter.SessionViewModel;
import interface_adapter.community.BrowseEventsController;
import interface_adapter.community.BrowseEventsPresenter;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.CreateEventController;
import interface_adapter.community.CreateEventPresenter;
import interface_adapter.community.JoinEventController;
import interface_adapter.community.JoinEventPresenter;
import use_case.browse_events.BrowseEventsInteractor;
import use_case.create_event.CreateEventInteractor;
import use_case.join_event.JoinEventInteractor;
import view.CommunityEventsView;
import view.MainShellView;

/** Assembles the Community screen and its use cases. */
final class CommunityFeature {
    private final MainShellView shell;
    private final SessionViewModel session;
    private final CommunityEventsViewModel communityEventsViewModel;
    private final CommunityEventsView communityEventsView;

    CommunityFeature(MainShellView mainShellView, SessionViewModel sessionViewModel) {
        shell = mainShellView;
        session = sessionViewModel;
        communityEventsViewModel = new CommunityEventsViewModel();
        communityEventsView = new CommunityEventsView(communityEventsViewModel, sessionViewModel);
        mainShellView.addFeatureTab(
                communityEventsView.getViewName(),
                "Community",
                communityEventsView,
                communityEventsView::refreshData);
    }

    void wire(DataAccessBundle dataAccessBundle, Clock clock, ZoneId zoneId) {
        final var browsePresenter = new BrowseEventsPresenter(communityEventsViewModel, zoneId);
        final var browseInteractor = new BrowseEventsInteractor(
                dataAccessBundle.browseEventsDataAccess(), browsePresenter, clock);
        communityEventsView.setBrowseEventsController(new BrowseEventsController(browseInteractor));
        final var createPresenter = new CreateEventPresenter(communityEventsViewModel);
        final var createInteractor = new CreateEventInteractor(
                dataAccessBundle.createEventDataAccess(), createPresenter, clock, zoneId);
        communityEventsView.setCreateEventController(new CreateEventController(createInteractor));
        final var joinPresenter = new JoinEventPresenter(communityEventsViewModel);
        final var joinInteractor = new JoinEventInteractor(
                dataAccessBundle.joinEventDataAccess(), joinPresenter, clock);
        communityEventsView.setJoinEventController(new JoinEventController(joinInteractor));
        ConflictFeature.install(shell, session, communityEventsView, dataAccessBundle, zoneId);
    }
}
