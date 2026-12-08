package view;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;

/** Places two columns side by side at a fixed proportion, each as tall as its own content. */
final class Split implements LayoutManager {
    private final double share;
    private final int gap;

    /**
     * Creates the two-column layout.
     * @param share fraction of the width given to the first column
     * @param gap space between the columns
     */
    Split(double share, int gap) {
        this.share = share;
        this.gap = gap;
    }

    @Override
    public void addLayoutComponent(String name, Component component) {
        // Columns are taken in the order they were added.
    }

    @Override
    public void removeLayoutComponent(Component component) {
        // Nothing is cached per column.
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        final Insets insets = parent.getInsets();
        int width = 0;
        int height = 0;
        for (Component column : parent.getComponents()) {
            final Dimension size = column.getPreferredSize();
            width += size.width;
            height = Math.max(height, size.height);
        }
        return new Dimension(width + gap + insets.left + insets.right, height + insets.top + insets.bottom);
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        final Insets insets = parent.getInsets();
        return new Dimension(insets.left + insets.right, insets.top + insets.bottom);
    }

    @Override
    public void layoutContainer(Container parent) {
        final Insets insets = parent.getInsets();
        final int width = parent.getWidth() - insets.left - insets.right - gap;
        final int first = (int) Math.round(width * share);
        int left = insets.left;
        for (int index = 0; index < parent.getComponentCount(); index++) {
            final Component column = parent.getComponent(index);
            int span = width - first;
            if (index == 0) {
                span = first;
            }
            column.setBounds(left, insets.top, span, column.getPreferredSize().height);
            left += span + gap;
        }
    }
}
