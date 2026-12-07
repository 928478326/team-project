package view;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JPanel;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

import interface_adapter.community.CommunityEventsState.EventRow;

/** Two independent columns preserve feed order, with one column for narrower viewports. */
final class ActivityFeed extends JPanel implements Scrollable {
    private static final int TWO_COLUMN_WIDTH = 650;
    private static final int GAP = 16;
    private final Consumer<EventRow> open;
    private List<EventRow> rows = List.of();

    ActivityFeed(Consumer<EventRow> open) {
        super(null);
        this.open = open;
    }

    void display(List<EventRow> items) {
        rows = List.copyOf(items);
        removeAll();
        int index = 0;
        for (EventRow row : rows) {
            add(new ActivityTile(row, index % 2 == 1, () -> open.accept(row)));
            index++;
        }
        revalidate();
        repaint();
    }

    List<String> visibleIds() {
        final List<String> ids = new ArrayList<>();
        final Rectangle viewport = getVisibleRect();
        for (int index = 0; index < rows.size(); index++) {
            if (!rows.get(index).getRecommendationOwner().isEmpty() && viewport.intersects(
                    getComponent(index).getBounds())) {
                ids.add(rows.get(index).getEventId());
            }
        }
        return ids;
    }

    void focusActivity(String id) {
        for (int index = 0; index < rows.size(); index++) {
            if (rows.get(index).getEventId().equals(id)) {
                getComponent(index).requestFocusInWindow();
            }
        }
    }

    @Override
    public void doLayout() {
        measure(true);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(1, measure(false));
    }

    private int measure(boolean arrange) {
        int columns = 1;
        if (getWidth() >= TWO_COLUMN_WIDTH) {
            columns = 2;
        }
        final int width = Math.max(1, (getWidth() - GAP * (columns - 1)) / columns);
        final int[] heights = new int[columns];
        int bottom = 0;
        for (int index = 0; index < getComponentCount(); index++) {
            final Component card = getComponent(index);
            final int column = index % columns;
            final int height = card.getPreferredSize().height;
            if (arrange) {
                card.setBounds(column * (width + GAP), heights[column], width, height);
            }
            heights[column] += height + GAP;
            bottom = Math.max(bottom, heights[column]);
        }
        return bottom;
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int axis, int direction) {
        return GAP;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int axis, int direction) {
        int size = visible.height;
        if (axis == SwingConstants.HORIZONTAL) {
            size = visible.width;
        }
        return Math.max(GAP, size - GAP);
    }
}
