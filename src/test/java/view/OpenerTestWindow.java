package view;

import static view.SwingTestSupport.onEdt;

import java.util.List;
import java.util.concurrent.BlockingQueue;

import javax.swing.JFrame;
import javax.swing.JPanel;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.recommendation_history.VisibleImpressionController;
import interface_adapter.social.IcebreakerController;
import interface_adapter.social.SocialController;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;

/** Opens the in-window deck with a controllable worker so tests can change consent before display. */
final class OpenerTestWindow {
    private OpenerTestWindow() {
    }

    static DiscoveryDeck open(SocialController controller, List<String> batch, BlockingQueue<Runnable> jobs,
            IcebreakerController opener) throws Exception {
        final var session = new SessionViewModel();
        session.setState(SessionState.loggedIn("u-henry", "henry", "Henry"));
        final var impressions = new VisibleImpressionController((actor, surface, delivery, peer) -> {
            return () -> { };
        }, Surface.BUDDY);
        return onEdt(() -> showDeck(controller, batch, jobs, opener, session, impressions));
    }

    private static DiscoveryDeck showDeck(SocialController controller, List<String> batch, BlockingQueue<Runnable> jobs,
            IcebreakerController opener, SessionViewModel session, VisibleImpressionController impressions) {
        final var shell = new MainShellView(session);
        shell.addFeatureTab(CampusRoute.INTRO.key(), "Introductions", new JPanel(), null);
        final var frame = new JFrame();
        frame.setContentPane(shell);
        final var deck = new DiscoveryDeck(controller, batch, () -> { }, session, impressions, opener, jobs::add);
        shell.showDetail(deck, "Back");
        frame.setSize(1000, 720);
        frame.setVisible(true);
        deck.render();
        return deck;
    }
}
