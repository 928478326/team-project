package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import app.BuddyDiscoveryFeature;
import app.SqliteDataAccessBundle;
import data_access.demo.DemoStudent;
import data_access.social.CardStore;
import entity.CommonUserFactory;
import interface_adapter.social.IcebreakerController;
import use_case.discover_people.DiscoveryInteractor;
import use_case.discover_people.IcebreakerInteractor;

/** Exercises delivery of a prepared suggestion while a second SQLite connection holds a write lock. */
class SqliteOpenerDisplayTest {
    private static final String VIEWER = "u-henry";
    private static final String PEER = "u-gracie";

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void keepsSwingResponsiveAndReadsConsentAfterUnlock(boolean withdraw, @TempDir Path folder) throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final String file = folder.resolve("opener.db").toString();
        final var campus = seededCampus(file);
        final var store = BuddyDiscoveryFeature.store(campus);
        final Clock clock = Clock.systemUTC();
        assertEquals(List.of(PEER), new DiscoveryInteractor(store, clock).enter(VIEWER));

        final var calls = new AtomicInteger();
        final var firstDisplayRead = new CountDownLatch(1);
        final var openers = new IcebreakerController(() -> VIEWER, new IcebreakerInteractor(topics -> {
            calls.incrementAndGet();
            return Optional.empty();
        }, (actor, id) -> store.openerTopics(actor, id, clock.instant()), (actor, id) -> {
            firstDisplayRead.countDown();
            return store.openerTopicsForDisplay(actor, id, clock.instant());
        }));
        final var jobs = new LinkedBlockingQueue<Runnable>();
        final var invalid = new AtomicBoolean();
        final JFrame frame = onEdt(() -> {
            final var panel = new OpenerPanel(openers, VIEWER, () -> invalid.set(true), jobs::add);
            final var window = new JFrame();
            window.setContentPane(panel);
            window.pack();
            window.setVisible(true);
            panel.showFor(PEER);
            find(panel, JButton.class, button -> button.isEnabled()).doClick();
            return window;
        });
        try (var writer = DriverManager.getConnection("jdbc:sqlite:" + file); var sql = writer.createStatement()) {
            onEdt(() -> {
                // Queue the display callback, then acquire the lock before Swing can dispatch it.
                CompletableFuture.runAsync(jobs.remove()).join();
                sql.execute("BEGIN EXCLUSIVE");
                return null;
            });
            assertTrue(firstDisplayRead.await(2, TimeUnit.SECONDS));
            final var uiTurn = new CountDownLatch(1);
            SwingUtilities.invokeLater(uiTurn::countDown);
            assertTrue(uiTurn.await(2, TimeUnit.SECONDS), "Swing blocked behind the SQLite writer");
            assertTrue(onEdt(() -> question(frame).isEmpty()));
            if (withdraw) {
                assertEquals(1, sql.executeUpdate("UPDATE social_data SET value='false' "
                        + "WHERE bucket='roster' AND owner='' AND item='u-gracie'"));
            }
            sql.execute("COMMIT");
            awaitControl(() -> invalid.get() || !question(frame).isEmpty());
            assertEquals(withdraw, invalid.get());
            assertEquals(withdraw, onEdt(() -> question(frame).isEmpty()));
            assertEquals(1, calls.get());
        }
        finally {
            onEdt(() -> {
                frame.dispose();
                return null;
            });
        }
    }

    private static SqliteDataAccessBundle seededCampus(String file) {
        final var campus = new SqliteDataAccessBundle(file);
        final var factory = new CommonUserFactory();
        final var viewer = factory.create(VIEWER, "henry", "hash");
        final var peer = factory.create(PEER, "gracie", "hash");
        assertTrue(campus.signupDataAccess().saveUser(viewer));
        assertTrue(campus.signupDataAccess().saveUser(peer));
        final CardStore cards = new CardStore(campus.socialTransactions());
        cards.write(VIEWER, DemoStudent.HENRY.matchingCard());
        cards.write(PEER, DemoStudent.GRACIE.matchingCard());
        return campus;
    }

    private static String question(JFrame frame) {
        return find(frame, JTextField.class, field -> "icebreaker".equals(field.getName())).getText();
    }
}
