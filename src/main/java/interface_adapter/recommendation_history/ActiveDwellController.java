package interface_adapter.recommendation_history;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

import use_case.recommendation_history.QualifiedViewInputBoundary;

/**
 * Tracks one explicitly opened detail view on the UI event thread. A visit qualifies after ten accumulated
 * seconds of active foreground time. The opening gesture counts as activity while the person reads.
 * Send the effective foreground state of the visible detail screen and sample about once per second.
 */
public final class ActiveDwellController {
    private static final long REQUIRED_NANOS = TimeUnit.SECONDS.toNanos(10);
    private static final long MAX_SAMPLE_GAP_NANOS = TimeUnit.SECONDS.toNanos(2);
    private static final long IDLE_NANOS = TimeUnit.SECONDS.toNanos(30);

    private final QualifiedViewInputBoundary history;
    private final LongSupplier nanoTime;
    private final Deque<Runnable> retries = new ArrayDeque<>();
    private String actor;
    private Supplier<Runnable> pendingView;
    private boolean foreground;
    private boolean active;
    private long lastSample;
    private long lastActivity;
    private long accumulated;

    /**
     * Creates a tracker with the JVM's monotonic elapsed-time source.
     * @param history receiver for qualified visits
     */
    public ActiveDwellController(QualifiedViewInputBoundary history) {
        this(history, System::nanoTime);
    }

    /**
     * Creates a tracker with an injectable monotonic time source.
     * @param history receiver for qualified visits
     * @param nanoTime elapsed time in nanoseconds
     */
    public ActiveDwellController(QualifiedViewInputBoundary history, LongSupplier nanoTime) {
        this.history = Objects.requireNonNull(history);
        this.nanoTime = Objects.requireNonNull(nanoTime);
    }

    /**
     * Sets the signed-in account. Switching accounts or signing out discards the selection and outstanding retries.
     * @param account stable account ID, or null on logout
     */
    public void setActor(String account) {
        if (!Objects.equals(actor, account)) {
            retries.clear();
            pendingView = null;
            active = false;
            actor = account;
        }
    }

    /**
     * Updates window and screen visibility. After focus returns, real activity resumes the current visit.
     * @param focused true while the selected detail is visible in the active window
     */
    public void setForeground(boolean focused) {
        if (foreground && !focused) {
            sample(nanoTime.getAsLong());
            active = false;
        }
        foreground = focused;
    }

    /**
     * Starts an event visit from the person's deliberate selection of an event.
     * @param eventId selected event ID
     * @param communityId parent community ID
     */
    public void openEvent(String eventId, String communityId) {
        open(() -> history.eventVisit(actor, eventId, communityId));
    }

    /**
     * Starts a community visit from the person's deliberate selection of a community.
     * @param communityId selected community ID
     */
    public void openCommunity(String communityId) {
        open(() -> history.communityVisit(actor, communityId));
    }

    /**
     * Ends a visit when its detail closes or navigation replaces the selection.
     */
    public void closeSelection() {
        sample(nanoTime.getAsLong());
        pendingView = null;
        active = false;
    }

    /**
     * Signals genuine foreground input in the selected detail, such as a scroll, click or keystroke.
     */
    public void userActivity() {
        final long now = nanoTime.getAsLong();
        sample(now);
        if (pendingView != null && foreground) {
            lastActivity = now;
            active = true;
        }
    }

    /**
     * Samples elapsed time. Missed samples and idle periods pause the visit until the next user interaction.
     * Each heartbeat also retries at most one failed write for the current account. A second failure drops the visit.
     */
    public void heartbeat() {
        final Runnable retry = retries.pollFirst();
        sample(nanoTime.getAsLong());
        if (retry != null) {
            persist(() -> retry, false);
        }
    }

    private void open(Supplier<Runnable> writeVisit) {
        closeSelection();
        if (foreground && actor != null && !actor.isBlank()) {
            pendingView = writeVisit;
            accumulated = 0;
            userActivity();
        }
    }

    private void sample(long now) {
        final long step = now - lastSample;
        lastSample = now;
        if (active) {
            if (step < 0 || step > MAX_SAMPLE_GAP_NANOS || now - lastActivity > IDLE_NANOS) {
                active = false;
            }
            else {
                accumulated += step;
                if (accumulated >= REQUIRED_NANOS) {
                    final Supplier<Runnable> qualified = pendingView;
                    pendingView = null;
                    active = false;
                    persist(qualified, true);
                }
            }
        }
    }

    private void persist(Supplier<Runnable> qualified, boolean mayRetry) {
        Runnable command = null;
        try {
            command = qualified.get();
            command.run();
        }
        catch (IllegalArgumentException ex) {
            // A removed or invalid subject cannot supply recommendation evidence.
        }
        catch (IllegalStateException ex) {
            if (mayRetry && command != null) {
                // Reuse the stamped command even if the selection or calendar date has changed.
                retries.addLast(command);
            }
        }
    }
}
