package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.GraphicsEnvironment;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import app.BuddyDiscoveryFeature;
import app.InMemoryDataAccessBundle;
import data_access.social.CardStore;
import entity.BuddyRating;
import entity.MeetupFeedback;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.recommendation_history.VisibleImpressionController;
import interface_adapter.social.IcebreakerController;
import interface_adapter.social.SocialController;
import use_case.discover_people.DiscoveryInteractor;
import use_case.discover_people.IcebreakerGateway;
import use_case.discover_people.IcebreakerInteractor;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;
import use_case.social_profile.ProfileForm;
import use_case.social_profile.ProfileInteractor;

/** Drives the modal introduction window with a controllable background opener request. */
class DiscoveryOpenerTest {
    @Test
    void suggestionsRequireInteractionAndDisappearWhenTheStudentMovesOn() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final var jobs = new LinkedBlockingQueue<Runnable>();
        final var calls = new AtomicInteger();
        final var campus = new InMemoryDataAccessBundle();
        final var controller = controller(campus);
        final var opener = openers(campus, reasons -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            calls.incrementAndGet();
            return Optional.empty();
        });
        final DiscoveryDialog dialog = open(controller, controller.enter(), jobs, opener);
        try {
            assertTrue(jobs.isEmpty());
            assertTrue(onEdt(() -> {
                return !find(dialog, JLabel.class, label -> "matchReason".equals(label.getName())).getText().isBlank();
            }));
            request(dialog);
            jobs.remove().run();
            assertTrue(displayed(dialog).endsWith("?"));
            pass(dialog);
            assertTrue(displayed(dialog).isBlank());
            request(dialog);
            finishAfterNavigation(jobs, dialog, () -> passButton(dialog).doClick());
            request(dialog);
            finishAfterNavigation(jobs, dialog, dialog::dispose);
            assertEquals(3, calls.get());
        }
        finally {
            close(dialog);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void withdrawalBeforeProcessingOrBeforeDisplayDropsTheCard(boolean providerFinished) throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final var jobs = new LinkedBlockingQueue<Runnable>();
        final var calls = new AtomicInteger();
        final var campus = new InMemoryDataAccessBundle();
        final var controller = controller(campus);
        final var opener = openers(campus, reasons -> {
            calls.incrementAndGet();
            return Optional.empty();
        });
        final List<String> batch = controller.enter();
        final DiscoveryDialog dialog = open(controller, batch, jobs, opener);
        try {
            request(dialog);
            onEdt(() -> {
                if (providerFinished) {
                    CompletableFuture.runAsync(jobs.remove()).join();
                }
                hideProfile(campus, batch.get(0));
                if (!providerFinished) {
                    CompletableFuture.runAsync(jobs.remove()).join();
                }
                return null;
            });
            assertTrue(onEdt(() -> {
                return find(dialog, JLabel.class, label -> "Introduction 2 of 3".equals(label.getText())).isShowing();
            }));
            if (providerFinished) {
                assertEquals(1, calls.get());
            }
            else {
                assertEquals(0, calls.get());
            }
            assertTrue(displayed(dialog).isBlank());
        }
        finally {
            close(dialog);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void aMeetAgainRefusalFromEitherStudentInvalidatesAnAlreadyGeneratedOpener(boolean viewerDeclines) {
        final var campus = new InMemoryDataAccessBundle();
        final String viewer = "u-henry";
        final String peer = "u-gracie";
        assertTrue(controller(campus).enter().contains(peer));
        final var prepared = openers(campus, choices -> Optional.empty()).prepare(viewer, peer);
        final var no = MeetupFeedback.met(4, MeetupFeedback.MeetAgain.NO, MeetupFeedback.Focus.INTERESTS, "", "");
        String rater = peer;
        String other = viewer;
        if (viewerDeclines) {
            rater = viewer;
            other = peer;
        }
        final var answer = new BuddyRating(rater, other, "e-midterm-hotpot", no, Instant.now());
        assertTrue(campus.rateBuddyDataAccess().saveIfEligible(answer));
        assertThrows(IllegalArgumentException.class, prepared::get);
    }

    @Test
    void signingOutOrSwitchingAccountsDropsTheOriginalStudentsQuestion() {
        final var actor = new AtomicReference<>("henry");
        final var controller = new IcebreakerController(actor::get, (viewer, peer) -> {
            return () -> "What would you like to do together on campus?";
        });
        final var prepared = controller.prepare("henry", "gracie");
        actor.set("");
        assertThrows(IllegalArgumentException.class, prepared::get);
        actor.set("alex");
        assertThrows(IllegalArgumentException.class, () -> controller.prepare("henry", "gracie"));
    }

    private static void hideProfile(InMemoryDataAccessBundle campus, String peer) {
        final var cards = new CardStore(campus.socialTransactions());
        final ProfileForm old = cards.read(peer);
        cards.write(peer, new ProfileForm(old.getGoals(), old.getInterests(), old.getFormats(),
                ProfileForm.PRIVATE, old.getBio(), old.getPhotos(), old.getAvailability()));
    }

    private static SocialController controller(InMemoryDataAccessBundle campus) {
        return new SocialController(() -> "u-henry", new ProfileInteractor(new CardStore(campus.socialTransactions())),
                new DiscoveryInteractor(BuddyDiscoveryFeature.store(campus), Clock.systemUTC()), null, null);
    }

    private static IcebreakerController openers(InMemoryDataAccessBundle campus, IcebreakerGateway gateway) {
        final var store = BuddyDiscoveryFeature.store(campus);
        return new IcebreakerController(() -> "u-henry", new IcebreakerInteractor(gateway,
                (viewer, peer) -> store.openerTopics(viewer, peer, Clock.systemUTC().instant())));
    }

    private static DiscoveryDialog open(SocialController controller, List<String> batch, BlockingQueue<Runnable> jobs,
            IcebreakerController opener) throws Exception {
        final var session = new SessionViewModel();
        session.setState(SessionState.loggedIn("u-henry", "henry", "Henry"));
        final var impressions = new VisibleImpressionController((actor, surface, delivery, peer) -> {
            return () -> { };
        }, Surface.BUDDY);
        final DiscoveryDialog dialog = onEdt(() -> {
            return new DiscoveryDialog(null, controller, session, impressions, opener, jobs::add);
        });
        SwingUtilities.invokeLater(() -> dialog.showBatch(batch));
        awaitControl(dialog::isShowing);
        return dialog;
    }

    private static void close(DiscoveryDialog dialog) throws Exception {
        onEdt(() -> {
            dialog.dispose();
            return null;
        });
    }

    private static void request(DiscoveryDialog dialog) throws Exception {
        onEdt(() -> {
            final JButton button = find(dialog, JButton.class, item -> "Suggest an opener".equals(item.getText()));
            button.doClick();
            assertFalse(button.isEnabled());
            return null;
        });
    }

    private static void pass(DiscoveryDialog dialog) throws Exception {
        onEdt(() -> {
            passButton(dialog).doClick();
            return null;
        });
    }

    private static JButton passButton(DiscoveryDialog dialog) {
        return find(dialog, JButton.class, item -> "Left / Pass".equals(item.getText()));
    }

    private static String displayed(DiscoveryDialog dialog) throws Exception {
        return onEdt(() -> {
            final var field = find(dialog, JTextField.class, item -> "icebreaker".equals(item.getName()));
            final int width = field.getFontMetrics(field.getFont()).stringWidth(field.getText());
            assertTrue(width <= field.getWidth() - field.getInsets().left - field.getInsets().right);
            return field.getText();
        });
    }

    private static void finishAfterNavigation(BlockingQueue<Runnable> jobs, DiscoveryDialog dialog, Runnable navigate)
            throws Exception {
        onEdt(() -> {
            // Hold the EDT until the provider has returned, then navigate before its queued UI callback runs.
            CompletableFuture.runAsync(jobs.remove()).join();
            navigate.run();
            return null;
        });
        assertTrue(displayed(dialog).isBlank());
    }
}
