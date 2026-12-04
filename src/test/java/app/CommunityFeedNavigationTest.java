package app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.community.BrowseEventsController;
import interface_adapter.community.CommunityEventsState.CommunityOption;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.CommunityFeedController;
import interface_adapter.community.RecommendEventsController;
import use_case.recommendation_history.RecordViewInteractor;
import view.CommunityEventsView;
import view.CommunityReadingTime;

class CommunityFeedNavigationTest {
    private static final String STUDY = "study";

    @Test
    void directoryChoiceLoadsOnceAndQualifiesOnlyAfterTheRequestedCommunityRenders() throws Exception {
        SwingUtilities.invokeAndWait(() -> new Feed().checkDeferredRender());
    }

    @Test
    void switchingAccountsDiscardsThePendingCommunityChoice() throws Exception {
        SwingUtilities.invokeAndWait(() -> new Feed().checkAccountSwitch());
    }

    private static final class Feed {
        private final SessionViewModel session = new SessionViewModel();
        private final CommunityEventsViewModel model = new CommunityEventsViewModel();
        private final CommunityEventsView view = new CommunityEventsView(model, session);
        private final List<String> loads = new ArrayList<>();
        private final List<String> visits = new ArrayList<>();
        private final List<Object> shown = new ArrayList<>();
        private final CommunityReadingTime reading;

        private Feed() {
            final var browse = new BrowseEventsController(input -> loads.add(input.getCommunityId()));
            view.setFeedController(new CommunityFeedController(browse, new RecommendEventsController(loads::add)));
            final var history = new RecordViewInteractor(
                    (actor, visit) -> visits.add(actor + "/" + visit.getSubjectId()), Clock.systemUTC());
            reading = new CommunityReadingTime(view, session, history);
            new CommunityFeedVisits(view, session, reading.getTracking());
            view.addPropertyChangeListener(CommunityEventsView.COMMUNITY_SHOWN,
                    event -> shown.add(event.getNewValue()));
            signIn("first");
        }

        private void signIn(String actor) {
            session.setState(SessionState.loggedIn(actor, actor, actor));
            session.firePropertyChanged();
        }

        private void render() {
            model.getState().setSelectedCommunityId(STUDY);
            model.getState().setCommunities(List.of(new CommunityOption(STUDY, "Study")));
            model.firePropertyChanged();
        }

        private void checkDeferredRender() {
            view.browseCommunity(STUDY);
            assertEquals(List.of(STUDY), loads);
            reading.read();
            assertEquals(List.of(), visits);
            render();
            assertEquals(List.of(STUDY), shown);
            reading.read();
            view.refreshData();
            render();
            reading.read();
            assertEquals(List.of("first/study"), visits);
        }

        private void checkAccountSwitch() {
            view.browseCommunity(STUDY);
            signIn("second");
            render();
            reading.read();
            assertEquals(List.of(), visits);
            view.browseCommunity(STUDY);
            render();
            reading.read();
            assertEquals(List.of("second/study"), visits);
        }
    }
}
