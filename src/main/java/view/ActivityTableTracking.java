package view;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.CommunityFeedController;
import interface_adapter.recommendation_history.ActiveDwellController;
import interface_adapter.recommendation_history.VisibleImpressionController;

/** Binds event details and visible rows to the shared account-scoped measurement controllers. */
public final class ActivityTableTracking {
    private static final String EMPTY_HINT = " ";
    private final ActiveDwellController dwell;
    private final VisibleImpressionController impressions;
    private final Predicate<JComponent> inForeground;
    private RecommendationExposure exposure;
    private RecommendationTracking detail;

    public ActivityTableTracking(ActiveDwellController dwell, VisibleImpressionController impressions) {
        this(dwell, impressions, RecommendationRegion::inForeground);
    }

    ActivityTableTracking(ActiveDwellController dwell, VisibleImpressionController impressions,
            Predicate<JComponent> inForeground) {
        this.inForeground = inForeground;
        this.dwell = dwell;
        this.impressions = impressions;
    }

    /**
     * Observes completed renders of the existing event table. The table model signals when a delivery is replaced.
     * @param view Community screen displaying the results
     * @param model feed updates published by its existing presenters
     */
    public void install(CommunityEventsView view, CommunityEventsViewModel model) {
        final JTable table = view.eventTable();
        final var scroll = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, table);
        attach(table, scroll, view.eventDetails(), view.session(), view::displayedRows);
        view.addPropertyChangeListener(CommunityEventsView.EVENT_OPENED, event -> {
            final EventRow row = (EventRow) event.getNewValue();
            detail.openEvent(row.getEventId(), row.getCommunityId());
        });
        table.getModel().addTableModelListener(event -> {
            if (table.getRowCount() == 0) {
                clear();
            }
        });
        view.session().addPropertyChangeListener(event -> onEdt(() -> clearForeignDelivery(view)));
        model.addPropertyChangeListener(event -> onEdt(() -> afterRender(view, model, event.getPropertyName())));
    }

    private void afterRender(CommunityEventsView view, CommunityEventsViewModel model, String property) {
        final String owner = ownerOf(view.displayedRows());
        final boolean recommended = CommunityFeedController.RECOMMENDED.equals(view.selectedFilterId());
        if (!owner.isEmpty() && (!recommended || !owner.equals(view.session().getState().getUserId()))) {
            view.showEmptyRecommendations(EMPTY_HINT);
        }
        else if (recommended && CommunityEventsViewModel.STATE_PROPERTY.equals(property)) {
            if (view.displayedRows().isEmpty()) {
                String hint = EMPTY_HINT;
                if (!model.getState().hasRecommendationLoadError()) {
                    hint = "No joinable activities right now.";
                }
                view.showEmptyRecommendations(hint);
            }
            delivered(owner);
        }
    }

    private static void onEdt(Runnable update) {
        if (SwingUtilities.isEventDispatchThread()) {
            update.run();
        }
        else {
            SwingUtilities.invokeLater(update);
        }
    }

    void attach(JTable table, JScrollPane scroll, JTextArea details, SessionViewModel session,
            Supplier<List<EventRow>> rows) {
        detail = new RecommendationTracking(details, session, dwell, () -> inForeground.test(details));
        table.getSelectionModel().addListSelectionListener(event -> detail.clear());
        exposure = new RecommendationExposure(table, session, impressions,
                () -> visibleIds(table, rows.get(), table.getVisibleRect()), () -> inForeground.test(table));
        scroll.getViewport().addChangeListener(event -> exposure.refresh());
    }

    static List<String> visibleIds(JTable table, List<EventRow> items, Rectangle visible) {
        final List<String> ids = new ArrayList<>();
        if (!visible.isEmpty()) {
            final int first = table.rowAtPoint(visible.getLocation());
            for (int i = first; i >= 0 && i < table.getRowCount() && i < items.size()
                    && table.getCellRect(i, 0, true).y < visible.getMaxY(); i++) {
                ids.add(items.get(table.convertRowIndexToModel(i)).getEventId());
            }
        }
        return ids;
    }

    private static String ownerOf(List<EventRow> rows) {
        String owner = "";
        if (!rows.isEmpty()) {
            owner = rows.get(0).getRecommendationOwner();
        }
        return owner;
    }

    private static void clearForeignDelivery(CommunityEventsView view) {
        final String owner = ownerOf(view.displayedRows());
        if (!owner.isEmpty() && !owner.equals(view.session().getState().getUserId())) {
            view.showEmptyRecommendations(EMPTY_HINT);
        }
    }

    void delivered(String owner) {
        if (!owner.isEmpty()) {
            exposure.delivered(owner);
        }
    }

    void clear() {
        exposure.clear();
        detail.clear();
    }
}
