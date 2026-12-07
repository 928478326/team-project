package view;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import javax.swing.SwingUtilities;

/** Swing test operations that run assertions and read controls on the event thread. */
public final class SwingTestSupport {
    private static final int WAIT_SECONDS = 5;

    private SwingTestSupport() {
    }

    /**
     * Waits for an asynchronous update to reach Swing.
     * @param ready condition evaluated on the event thread
     * @throws Exception if the condition fails or waiting is interrupted
     */
    public static void awaitControl(Callable<Boolean> ready) throws Exception {
        final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS);
        while (!onEdt(ready)) {
            assertTrue(System.nanoTime() < deadline, "Profile request did not finish");
            TimeUnit.MILLISECONDS.sleep(10);
        }
    }

    /**
     * Locates a control in the component tree.
     * @param <T> requested component type
     * @param root search root
     * @param type requested class
     * @param match control selector
     * @return the first matching control
     * @throws AssertionError if the control is missing
     */
    public static <T extends Component> T find(Container root, Class<T> type, Predicate<T> match) {
        final T found = search(root, type, match);
        if (found == null) {
            throw new AssertionError("Missing " + type.getSimpleName());
        }
        return found;
    }

    static <T extends Component> T search(Container root, Class<T> type, Predicate<T> match) {
        final Deque<Component> todo = new ArrayDeque<>();
        todo.add(root);
        T found = null;
        while (found == null && !todo.isEmpty()) {
            final Component next = todo.remove();
            if (type.isInstance(next) && match.test(type.cast(next))) {
                found = type.cast(next);
            }
            else if (next instanceof Container) {
                todo.addAll(Arrays.asList(((Container) next).getComponents()));
            }
        }
        return found;
    }

    /**
     * Runs an operation on the Swing event thread.
     * @param <T> result type
     * @param call operation to run
     * @return operation result
     * @throws Exception if the operation or dispatch fails
     */
    public static <T> T onEdt(Callable<T> call) throws Exception {
        final FutureTask<T> task = new FutureTask<>(call);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }
}
