package view;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import javax.swing.JComponent;

import interface_adapter.SessionViewModel;
import interface_adapter.recommendation_history.VisibleImpressionController;

/** Records visible results when a recommendation surface is in the focused window. */
public final class RecommendationExposure {
    private final SessionViewModel session;
    private final VisibleImpressionController recorder;
    private final Supplier<List<String>> visibleIds;
    private final BooleanSupplier foreground;
    private String owner;

    public RecommendationExposure(JComponent region, SessionViewModel session, VisibleImpressionController recorder,
            Supplier<List<String>> visibleIds) {
        this(region, session, recorder, visibleIds, () -> RecommendationRegion.inForeground(region));
    }

    RecommendationExposure(JComponent region, SessionViewModel session, VisibleImpressionController recorder,
            Supplier<List<String>> visibleIds, BooleanSupplier foreground) {
        this.session = session;
        this.recorder = recorder;
        this.visibleIds = visibleIds;
        this.foreground = foreground;
        new RecommendationRegion(region, session, this::refresh);
    }

    /**
     * Associates a new set of results with the account for which it was loaded.
     * @param actorId account owning the results
     */
    public void delivered(String actorId) {
        owner = actorId;
        recorder.delivered(actorId);
        refresh();
    }

    /** Records the currently visible portion of the delivery after layout, scroll or window activation. */
    public void refresh() {
        if (owner != null) {
            if (!owner.equals(session.getState().getUserId())) {
                clear();
            }
            else if (foreground.getAsBoolean()) {
                recorder.shown(owner, visibleIds.get());
            }
        }
    }

    /** Ends this delivery when a different screen or account replaces the results. */
    public void clear() {
        owner = null;
        recorder.clear();
    }
}
