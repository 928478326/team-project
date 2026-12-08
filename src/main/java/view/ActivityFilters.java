package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;

import interface_adapter.community.CommunityEventsState.CommunityOption;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.community.CommunityFeedController;

/** Community shortcuts and date range shared by the discovery and return-to-feed flow. */
final class ActivityFilters extends JPanel {
    static final String ALL = "ALL";
    private static final int SPACE = 8;
    private final JPanel topics = new Chips();
    private final JComboBox<String> dates = new JComboBox<>(new String[]{"Upcoming", "Any date", "Past"});
    private final Map<String, JButton> buttons = new LinkedHashMap<>();
    private final Runnable changed;
    private String selected = CommunityFeedController.RECOMMENDED;

    ActivityFilters(Runnable changed, Runnable dateChanged, Runnable refresh) {
        super(new BorderLayout(CampusStyle.GAP, 0));
        this.changed = changed;
        setOpaque(false);
        add(topics, BorderLayout.CENTER);
        dates.getAccessibleContext().setAccessibleName("Activity date range");
        dates.addActionListener(event -> dateChanged.run());
        final JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, SPACE, 0));
        tools.setOpaque(false);
        tools.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, -SPACE));
        tools.add(dates);
        final JButton reload = CampusStyle.button("Refresh", refresh, false);
        reload.setIcon(new CampusIcon(CampusIcon.Shape.REFRESH, CampusStyle.BODY));
        tools.add(reload);
        add(tools, BorderLayout.EAST);
        setTopics(List.of());
    }

    void setTopics(List<CommunityOption> options) {
        topics.removeAll();
        buttons.clear();
        addTopic(CommunityFeedController.RECOMMENDED, "For you");
        addTopic(ALL, "All activities");
        options.forEach(option -> addTopic(option.getCommunityId(), option.getName()));
        highlight();
        topics.revalidate();
        topics.repaint();
    }

    private void addTopic(String id, String name) {
        final JButton button = CampusStyle.button(name, () -> {
            selected = id;
            highlight();
            if (CommunityFeedController.RECOMMENDED.equals(id) && "Past".equals(dates.getSelectedItem())) {
                dates.setSelectedIndex(0);
            }
            changed.run();
        }, false);
        CampusStyle.chip(button);
        if ("recommended".equals(id)) {
            button.setIcon(new CampusIcon(CampusIcon.Shape.SPARK, CampusStyle.SMALL));
        }
        buttons.put(id, button);
        topics.add(button);
    }

    private void highlight() {
        buttons.forEach((id, button) -> {
            final boolean active = id.equalsIgnoreCase(selected);
            CampusStyle.select(button, active);
            button.getModel().setSelected(active);
        });
    }

    void select(String id) {
        selected = id;
        highlight();
    }

    String selected() {
        return selected;
    }

    /**
     * Tells whether the selected dates include an activity. A cancelled activity appears only under any date.
     *
     * @param row activity to check
     * @return {@code true} if the activity belongs in the current list
     */
    boolean includes(EventRow row) {
        return dates.getSelectedIndex() == 1
                || !row.isCancelled() && row.isOpenForJoin() == (dates.getSelectedIndex() == 0);
    }

    void reset(String id, int dateIndex) {
        select(id);
        dates.setSelectedIndex(dateIndex);
    }

    /** A row of chips that continues on the next line when the window is too narrow for one. */
    private static final class Chips extends JPanel {
        private int measured;

        Chips() {
            super(new FlowLayout(FlowLayout.LEFT, SPACE, SPACE));
            setOpaque(false);
            // FlowLayout pads every edge with its gap; the border takes that back so the chips line up with the page.
            setBorder(BorderFactory.createEmptyBorder(-SPACE, -SPACE, -SPACE, 0));
            addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent event) {
                    if (getWidth() != measured) {
                        measured = getWidth();
                        revalidate();
                    }
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            final Dimension size = super.getPreferredSize();
            if (getWidth() > 0) {
                size.height = wrappedHeight(getWidth() - SPACE);
            }
            return size;
        }

        /**
         * Measures the rows FlowLayout will use, since it only ever asks for the height of one.
         * @param limit widest a row may be
         * @return the height of all rows
         */
        private int wrappedHeight(int limit) {
            int used = 0;
            int above = 0;
            int row = 0;
            for (Component chip : getComponents()) {
                final Dimension chipSize = chip.getPreferredSize();
                if (used == 0 || used + chipSize.width <= limit) {
                    if (used > 0) {
                        used += SPACE;
                    }
                    used += chipSize.width;
                    row = Math.max(row, chipSize.height);
                }
                else {
                    above += row + SPACE;
                    used = chipSize.width;
                    row = chipSize.height;
                }
            }
            return above + row;
        }
    }
}
