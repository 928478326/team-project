package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.recommendation_history.ActiveDwellController;
import interface_adapter.recommendation_history.VisibleImpressionController;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;
import use_case.recommendation_history.QualifiedViewInputBoundary;

class RecommendationTrackingTest {
    private final List<String> records = new ArrayList<>();
    private final AtomicLong elapsed = new AtomicLong();
    private final AtomicBoolean foreground = new AtomicBoolean();
    private final SessionViewModel session = new SessionViewModel();

    @Test
    void backgroundAndAccountSwitchCannotCompleteAnotherStudentsVisit() throws Exception {
        SwingUtilities.invokeAndWait(this::switchAccountsDuringVisit);
    }

    private void switchAccountsDuringVisit() {
        signIn("a");
        final var tracking = new RecommendationTracking(new JPanel(), session, new ActiveDwellController(
                new VisitLog(), elapsed::get), foreground::get);
        tracking.openCommunity("games");
        tick(tracking, 10);
        foreground.set(true);
        tracking.openEvent("boardgame", "games");
        tick(tracking, 8);
        signIn("b");
        tick(tracking, 10);
        tracking.openCommunity("music");
        tick(tracking, 10);
        tracking.openEvent("choir", "music");
        tick(tracking, 10);
        assertEquals(List.of("b/music", "b/choir/music"), records);
    }

    @Test
    void onlyCurrentVisibleResultsCountAcrossRedrawAndSessionChange() throws Exception {
        SwingUtilities.invokeAndWait(this::redrawAndSwitchAccounts);
    }

    private void redrawAndSwitchAccounts() {
        signIn("a");
        final var recorder = new VisibleImpressionController((actor, surface, batch, candidate) -> {
            return () -> records.add(actor + "/" + candidate);
        }, Surface.COMMUNITY);
        final var visible = new ArrayList<>(List.of("music"));
        final var exposure = new RecommendationExposure(new JPanel(), session, recorder, () -> visible,
                foreground::get);
        exposure.delivered("a");
        assertEquals(List.of(), records);
        foreground.set(true);
        exposure.refresh();
        visible.add("study");
        exposure.refresh();
        signIn("b");
        exposure.refresh();
        signIn("a");
        visible.add("games");
        exposure.refresh();
        assertEquals(List.of("a/music", "a/study"), records);
    }

    private void signIn(String id) {
        session.setState(SessionState.loggedIn(id, id, id));
        session.firePropertyChanged();
    }

    private void tick(RecommendationTracking tracking, int seconds) {
        for (int i = 0; i < seconds; i++) {
            elapsed.addAndGet(TimeUnit.SECONDS.toNanos(1));
            tracking.heartbeat();
        }
    }

    private final class VisitLog implements QualifiedViewInputBoundary {
        @Override
        public Runnable eventVisit(String actor, String event, String community) {
            return () -> records.add(actor + "/" + event + "/" + community);
        }

        @Override
        public Runnable communityVisit(String actor, String community) {
            return () -> records.add(actor + "/" + community);
        }
    }
}
