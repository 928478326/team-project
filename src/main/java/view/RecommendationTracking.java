package view;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.function.BooleanSupplier;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import interface_adapter.SessionViewModel;
import interface_adapter.recommendation_history.ActiveDwellController;

/** Forwards deliberate detail selections and active reading time from Swing to the dwell controller. */
public final class RecommendationTracking {
    private static final int HEARTBEAT_MILLIS = 1000;
    private static final long INPUT_EVENTS = AWTEvent.KEY_EVENT_MASK | AWTEvent.MOUSE_EVENT_MASK
            | AWTEvent.MOUSE_WHEEL_EVENT_MASK;
    private final JComponent detail;
    private final SessionViewModel session;
    private final ActiveDwellController dwell;
    private final BooleanSupplier foreground;
    private final AWTEventListener input = this::inputReceived;
    private final Timer timer = new Timer(HEARTBEAT_MILLIS, event -> heartbeat());

    public RecommendationTracking(JComponent detail, SessionViewModel session, ActiveDwellController dwell) {
        this(detail, session, dwell, () -> RecommendationRegion.inForeground(detail));
    }

    RecommendationTracking(JComponent detail, SessionViewModel session, ActiveDwellController dwell,
            BooleanSupplier foreground) {
        this.detail = detail;
        this.session = session;
        this.dwell = dwell;
        this.foreground = foreground;
        new RecommendationRegion(detail, session, this::visibilityChanged);
    }

    /**
     * Begins timing an event deliberately opened by the student.
     * @param eventId selected event
     * @param communityId event's community
     */
    public void openEvent(String eventId, String communityId) {
        sync();
        dwell.openEvent(eventId, communityId);
    }

    /**
     * Begins timing a community deliberately opened by the student.
     * @param communityId selected community
     */
    public void openCommunity(String communityId) {
        sync();
        dwell.openCommunity(communityId);
    }

    /** Ends the selection when its details are closed or replaced. */
    public void clear() {
        dwell.closeSelection();
    }

    void heartbeat() {
        sync();
        dwell.heartbeat();
    }

    private void sync() {
        dwell.setActor(session.getState().getUserId());
        dwell.setForeground(foreground.getAsBoolean());
    }

    private void visibilityChanged() {
        sync();
        if (detail.isShowing() && !timer.isRunning()) {
            Toolkit.getDefaultToolkit().addAWTEventListener(input, INPUT_EVENTS);
            timer.start();
        }
        else if (!detail.isShowing()) {
            clear();
            if (timer.isRunning()) {
                Toolkit.getDefaultToolkit().removeAWTEventListener(input);
                timer.stop();
            }
        }
    }

    private void inputReceived(AWTEvent event) {
        final int id = event.getID();
        if ((id == MouseEvent.MOUSE_PRESSED || id == MouseEvent.MOUSE_WHEEL || id == KeyEvent.KEY_PRESSED)
                && event.getSource() instanceof Component
                && SwingUtilities.isDescendingFrom((Component) event.getSource(), detail)) {
            sync();
            dwell.userActivity();
        }
    }
}
