package view;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;

/** Lays children out top to bottom at full width and their preferred heights. */
final class Stack implements LayoutManager {
    private final int gap;

    Stack(int gap) {
        this.gap = gap;
    }

    @Override
    public void addLayoutComponent(String name, Component component) {
        // No per-component constraints.
    }

    @Override
    public void removeLayoutComponent(Component component) {
        // No per-component constraints.
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        return measure(parent, false);
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return measure(parent, true);
    }

    private Dimension measure(Container parent, boolean minimum) {
        final Insets insets = parent.getInsets();
        int width = 0;
        int height = 0;
        int shown = 0;
        for (Component child : parent.getComponents()) {
            if (child.isVisible()) {
                Dimension size = child.getPreferredSize();
                if (minimum) {
                    size = new Dimension(child.getMinimumSize().width, size.height);
                }
                width = Math.max(width, size.width);
                height += size.height;
                shown++;
            }
        }
        height += Math.max(0, shown - 1) * gap;
        return new Dimension(width + insets.left + insets.right, height + insets.top + insets.bottom);
    }

    @Override
    public void layoutContainer(Container parent) {
        final Insets insets = parent.getInsets();
        final int width = parent.getWidth() - insets.left - insets.right;
        int y = insets.top;
        for (Component child : parent.getComponents()) {
            if (child.isVisible()) {
                child.setSize(width, child.getHeight());
                final int height = child.getPreferredSize().height;
                child.setBounds(insets.left, y, width, height);
                y += height + gap;
            }
        }
    }
}
