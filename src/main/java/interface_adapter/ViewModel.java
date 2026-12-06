package interface_adapter;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Generic observable ViewModel base class implementing the Observer pattern via
 * {@link PropertyChangeSupport} (matching CSC207 Clean Architecture guidelines).
 *
 * @param <T> state object type held by this ViewModel
 */
public class ViewModel<T> {

    /** Default property name fired when state changes. */
    public static final String STATE_PROPERTY = "state";

    private final String viewName;
    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private final AtomicReference<T> state = new AtomicReference<>();

    public ViewModel(String viewName) {
        this.viewName = Objects.requireNonNull(viewName, "viewName must not be null");
    }

    public String getViewName() {
        return viewName;
    }

    public T getState() {
        return state.get();
    }

    /**
     * Publishes a replacement state for observers and background readers.
     * @param state new view state
     */
    public void setState(T state) {
        this.state.set(state);
    }

    /**
     * Notifies all registered observers that {@link #STATE_PROPERTY} has been updated.
     */
    public void firePropertyChanged() {
        this.support.firePropertyChange(STATE_PROPERTY, null, getState());
    }

    /**
     * Notifies all registered observers with a specific property name.
     *
     * @param propertyName custom property event name
     */
    public void firePropertyChanged(String propertyName) {
        this.support.firePropertyChange(propertyName, null, getState());
    }

    /**
     * Registers a view or listener to observe state changes.
     *
     * @param listener observer to notify
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        this.support.addPropertyChangeListener(listener);
    }

    /**
     * Releases an observer when its Swing component leaves the application.
     * @param listener previously registered observer
     */
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        this.support.removePropertyChangeListener(listener);
    }
}
