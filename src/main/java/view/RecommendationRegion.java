package view;

import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.awt.event.HierarchyEvent;
import java.beans.PropertyChangeListener;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;

/** Binds recommendation callbacks to the lifetime of their Swing component. */
final class RecommendationRegion {
    private static final String FOCUSED_WINDOW = "focusedWindow";
    private final JComponent region;
    private final SessionViewModel session;
    private final Runnable changed;
    private final PropertyChangeListener listener = event -> updateOnEdt();
    private boolean listening;

    RecommendationRegion(JComponent region, SessionViewModel session, Runnable changed) {
        this.region = region;
        this.session = session;
        this.changed = changed;
        region.addHierarchyListener(event -> {
            if ((event.getChangeFlags() & (HierarchyEvent.SHOWING_CHANGED | HierarchyEvent.DISPLAYABILITY_CHANGED))
                    != 0) {
                lifecycleChanged();
            }
        });
        lifecycleChanged();
    }

    static boolean inForeground(JComponent component) {
        final Window window = SwingUtilities.getWindowAncestor(component);
        return component.isShowing() && window != null && window.isFocused();
    }

    private void lifecycleChanged() {
        if (region.isDisplayable() != listening) {
            listening = region.isDisplayable();
            final KeyboardFocusManager manager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
            if (listening) {
                manager.addPropertyChangeListener(FOCUSED_WINDOW, listener);
                session.addPropertyChangeListener(listener);
            }
            else {
                manager.removePropertyChangeListener(FOCUSED_WINDOW, listener);
                session.removePropertyChangeListener(listener);
            }
        }
        updateOnEdt();
    }

    private void updateOnEdt() {
        if (SwingUtilities.isEventDispatchThread()) {
            changed.run();
        }
        else {
            SwingUtilities.invokeLater(changed);
        }
    }
}
