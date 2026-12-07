package app;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import javax.swing.SwingUtilities;

/** Polls asynchronous join results without blocking the Swing event thread. */
final class JoinTestWait {
    private static final int WAIT_SECONDS = 5;
    private static final int POLL_MILLIS = 10;

    private JoinTestWait() {
    }

    static void awaitControl(Callable<Boolean> condition) throws Exception {
        final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS);
        boolean ready = false;
        while (!ready) {
            final var task = new FutureTask<>(condition);
            SwingUtilities.invokeAndWait(task);
            ready = task.get();
            if (!ready) {
                assertTrue(System.nanoTime() < deadline, "Join did not finish");
                TimeUnit.MILLISECONDS.sleep(POLL_MILLIS);
            }
        }
    }
}
