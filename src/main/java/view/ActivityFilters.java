package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;

import interface_adapter.community.CommunityEventsState.CommunityOption;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.community.CommunityFeedController;

/** Community shortcuts and date range shared by the discovery and return-to-feed flow. */
final class ActivityFilters extends JPanel {
    static final String ALL = "ALL";
    private final JPanel topics = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
    private final JComboBox<String> dates = new JComboBox<>(new String[]{"Upcoming", "Any date", "Past"});
    private final Map<String, JButton> buttons = new LinkedHashMap<>();
    private final Runnable changed;
    private String selected = CommunityFeedController.RECOMMENDED;

    ActivityFilters(Runnable changed, Runnable dateChanged, Runnable refresh) {
        super(new BorderLayout());
        this.changed = changed;
        add(topics, BorderLayout.CENTER);
        dates.getAccessibleContext().setAccessibleName("Activity date range");
        dates.addActionListener(event -> dateChanged.run());
        final JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, CampusStyle.GAP, 0));
        tools.add(dates);
        tools.add(CampusStyle.button("Refresh", refresh, false));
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
}
