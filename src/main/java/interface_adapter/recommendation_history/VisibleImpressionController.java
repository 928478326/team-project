package interface_adapter.recommendation_history;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import use_case.recommendation_history.ImpressionInputBoundary;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;

/** Tracks the cards actually displayed from one delivery to the current account. */
public final class VisibleImpressionController {
    private final ImpressionInputBoundary impressions;
    private final Surface surface;
    private final Set<String> seen = new HashSet<>();
    private final Map<String, Runnable> retries = new HashMap<>();
    private String owner;
    private String deliveryId;

    public VisibleImpressionController(ImpressionInputBoundary impressions, Surface surface) {
        this.impressions = impressions;
        this.surface = surface;
    }

    /**
     * Starts a fresh delivery of results for the given student.
     * @param actor account that requested these results
     */
    public void delivered(String actor) {
        clear();
        owner = actor;
        deliveryId = UUID.randomUUID().toString();
    }

    /**
     * Records visible cards once. A later redraw can replay a failed write with the original timestamp.
     * @param actor current signed-in account
     * @param visibleIds candidates actually visible in this delivery
     */
    public void shown(String actor, List<String> visibleIds) {
        if (owner != null && owner.equals(actor) && !owner.isBlank()) {
            for (String id : visibleIds) {
                if (!seen.contains(id)) {
                    recordVisible(id);
                }
            }
        }
    }

    private void recordVisible(String id) {
        try {
            final Runnable command = retries.computeIfAbsent(id,
                    key -> impressions.prepareShown(owner, surface, deliveryId, key));
            command.run();
            seen.add(id);
            retries.remove(id);
        }
        catch (IllegalArgumentException ex) {
            seen.add(id);
            retries.remove(id);
        }
        catch (IllegalStateException ex) {
            // Keep this command for the next visible redraw of the same card.
        }
    }

    /** Drops the current delivery when the results are replaced or the student signs out. */
    public void clear() {
        owner = null;
        seen.clear();
        retries.clear();
    }
}
