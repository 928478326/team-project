package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.ListCellRenderer;

import interface_adapter.community.CommunityEventsState.EventRow;

/** One accessible invitation row in the activity directory. */
final class ActivityRowRenderer extends JPanel implements ListCellRenderer<EventRow> {
    private static final double SPLIT = 0.5;
    private static final int DIRECTORY_WIDTH = 425;
    private static final int MIN_PANE = 225;
    private static final int LINE_GAP = 3;
    private final JLabel name = CampusStyle.label("", CampusStyle.BODY, false);
    private final JLabel meta = CampusStyle.label("", CampusStyle.SMALL, false);

    ActivityRowRenderer() {
        super(new BorderLayout(0, LINE_GAP));
        name.setFont(name.getFont().deriveFont(Font.BOLD));
        add(name, BorderLayout.NORTH);
        add(meta, BorderLayout.CENTER);
    }

    static JSplitPane directory(JList<?> list, JPanel details) {
        final JScrollPane directory = new JScrollPane(list);
        directory.setMinimumSize(new Dimension(MIN_PANE, 0));
        details.setMinimumSize(new Dimension(MIN_PANE, 0));
        final JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, directory, details);
        split.setResizeWeight(SPLIT);
        split.setDividerLocation(DIRECTORY_WIDTH);
        return split;
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends EventRow> list, EventRow value, int index,
            boolean selected, boolean focus) {
        name.setText(value.getTitle());
        String status = value.getJoinedCount() + "/" + value.getCapacity() + " going";
        if (value.isJoinedByCurrentUser()) {
            status += " / Joined";
        }
        meta.setText(value.getStartsAtDisplay() + "   /   " + value.getCommunityName() + "   /   " + status);
        setBackground(CampusStyle.WHITE);
        if (selected) {
            setBackground(CampusStyle.MINT);
        }
        Color outline = CampusStyle.LINE;
        if (focus) {
            outline = CampusStyle.FOREST;
        }
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(
                outline),
                BorderFactory.createEmptyBorder(CampusStyle.GAP, CampusStyle.PAD, CampusStyle.GAP, CampusStyle.GAP)));
        getAccessibleContext().setAccessibleName(value.getTitle() + ", " + meta.getText());
        return this;
    }
}
