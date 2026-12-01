package app;

import java.time.Clock;
import java.time.ZoneId;

import data_access.social.DiscoveryStore;
import interface_adapter.SessionViewModel;
import interface_adapter.community.BrowseEventsController;
import interface_adapter.community.BrowseEventsPresenter;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.CreateEventController;
import interface_adapter.community.CreateEventPresenter;
import interface_adapter.community.JoinEventController;
import interface_adapter.community.JoinEventPresenter;
import interface_adapter.social.SocialController;
import use_case.browse_events.BrowseEventsInteractor;
import use_case.create_event.CreateEventInteractor;
import use_case.join_event.JoinEventInteractor;
import view.CommunityEventsView;
import view.MainShellView;

/** Assembles the Community screen and its use cases. */
final class CommunityFeature {
    private final CommunityEventsViewModel communityEventsViewModel;
    private final CommunityEventsView communityEventsView;

    CommunityFeature(MainShellView mainShellView, SessionViewModel sessionViewModel) {
        communityEventsViewModel = new CommunityEventsViewModel();
        communityEventsView = new CommunityEventsView(communityEventsViewModel, sessionViewModel);
        mainShellView.addFeatureTab(
                communityEventsView.getViewName(),
                "Community",
                communityEventsView,
                communityEventsView::openDirectory);
        mainShellView.addFeatureTab("create_event", "Publish an activity", communityEventsView.createPage(),
                communityEventsView::refreshData);
    }

    void installAgenda(MainShellView shell, SessionViewModel session, AgendaFeature agenda) {
        agenda.install(shell, session, communityEventsView);
    }

    void enablePublicCards(SocialController social) {
        communityEventsView.enablePublicCards(social);
    }

    void wire(DataAccessBundle dataAccessBundle, Clock clock, ZoneId zoneId) {
        final var browsePresenter = new BrowseEventsPresenter(communityEventsViewModel, zoneId);
        final var browseInteractor = new BrowseEventsInteractor(
                dataAccessBundle.browseEventsDataAccess(), browsePresenter, clock,
                new DiscoveryStore(dataAccessBundle.socialTransactions())::eventScorer);
        communityEventsView.setBrowseEventsController(new BrowseEventsController(browseInteractor));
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
