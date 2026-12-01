package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.GraphicsEnvironment;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import app.InMemoryDataAccessBundle;
import data_access.social.CardStore;
import data_access.social.DiscoveryStore;
import data_access.social.SocialTransactions;
import interface_adapter.social.SocialController;
import use_case.discover_people.DiscoveryInteractor;
import use_case.discover_people.IcebreakerInputBoundary;
import use_case.social_profile.ProfileForm;
import use_case.social_profile.ProfileInteractor;

/** Drives the modal introduction window with a controllable background opener request. */
class DiscoveryOpenerTest {
    @Test
    void suggestionsRequireInteractionAndDisappearWhenTheStudentMovesOn() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final var jobs = new LinkedBlockingQueue<Runnable>();
        final var calls = new AtomicInteger();
        final var tables = new InMemoryDataAccessBundle().socialTransactions();
        final var controller = controller(tables, reasons -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            return "Suggested question " + calls.incrementAndGet();
        });
        final DiscoveryDialog dialog = open(controller, controller.enter(), jobs);
        try {
            assertTrue(jobs.isEmpty());
            assertTrue(onEdt(() -> {
                return !find(dialog, JLabel.class, label -> "matchReason".equals(label.getName())).getText().isBlank();
            }));
            request(dialog);
            jobs.remove().run();
            assertEquals("Suggested question 1", displayed(dialog));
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

    @Test
    void withdrawnCardSkipsTheProviderAndAdvancesWithoutShowingAnError() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final var jobs = new LinkedBlockingQueue<Runnable>();
        final var calls = new AtomicInteger();
        final var tables = new InMemoryDataAccessBundle().socialTransactions();
        final var controller = controller(tables, reasons -> "Unexpected opener " + calls.incrementAndGet());
        final List<String> batch = controller.enter();
        final DiscoveryDialog dialog = open(controller, batch, jobs);
        try {
            request(dialog);
            final var cards = new CardStore(tables);
            final ProfileForm old = cards.read(batch.get(0));
            cards.write(batch.get(0), new ProfileForm(old.getGoals(), old.getInterests(), old.getFormats(),
                    ProfileForm.PRIVATE, old.getBio(), old.getPhotos(), old.getAvailability()));
            jobs.remove().run();
            assertTrue(onEdt(() -> {
                return find(dialog, JLabel.class, label -> "Introduction 2 of 3".equals(label.getText())).isShowing();
            }));
            assertEquals(0, calls.get());
            assertTrue(displayed(dialog).isBlank());
        }
        finally {
            close(dialog);
        }
    }

    private static SocialController controller(SocialTransactions tables, IcebreakerInputBoundary openers) {
        return new SocialController(() -> "u-henry", new ProfileInteractor(new CardStore(tables)),
                new DiscoveryInteractor(new DiscoveryStore(tables), Clock.systemUTC()), null, null, openers);
    }

    private static DiscoveryDialog open(SocialController controller, List<String> batch, BlockingQueue<Runnable> jobs)
            throws Exception {
        final DiscoveryDialog dialog = onEdt(() -> new DiscoveryDialog(null, controller, jobs::add));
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
        return onEdt(() -> find(dialog, JLabel.class, label -> "icebreaker".equals(label.getName())).getText());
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
