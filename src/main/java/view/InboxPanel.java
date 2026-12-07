package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.Timer;

import interface_adapter.social.SocialController;

/** Match inbox with per-conversation drafts and an independently scrolling message pane. */
final class InboxPanel extends JPanel {
    private static final int MIN_LIST_WIDTH = 155;
    private static final int LIST_WIDTH = 255;
    private static final int CONTACT_HEIGHT = 72;
    private static final int REFRESH_MILLIS = 3000;
    private final DefaultListModel<String> names = new DefaultListModel<>();
    private final JList<String> people = new JList<>(names) {
        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }
    };
    private final List<String> ids = new ArrayList<>();
    private final Map<String, String> drafts = new HashMap<>();
    private Map<String, String> previews = Map.of();
    private final JLabel heading = CampusStyle.label("Messages", CampusStyle.PAD, false);
    private final JButton send = CampusStyle.button("Send", this::send, true);
    private final ChatComposer composer = new ChatComposer(send);
    private final JTextField draft = composer.field();
    private final JButton profile = CampusStyle.button("View profile", this::profile, false);
    private final ChatTranscript transcript = new ChatTranscript();
    private final SocialController controller;
    private final Timer refresh;
    private boolean rebuilding;
    private String active;

    InboxPanel(SocialController controller) {
        super(new BorderLayout());
        this.controller = controller;
        final JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, inbox(), conversation());
        split.setDividerSize(1);
        split.setDividerLocation(LIST_WIDTH);
        split.setBorder(BorderFactory.createLineBorder(CampusStyle.LINE));
        split.setContinuousLayout(true);
        setBackground(CampusStyle.PAPER);
        setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAD, CampusStyle.PAD, CampusStyle.PAD, CampusStyle.PAD));
        add(split);
        refresh = new Timer(REFRESH_MILLIS, event -> reload());
        addHierarchyListener(event -> {
            if (isShowing()) {
                reload();
                refresh.start();
            }
            else {
                refresh.stop();
            }
        });
    }

    private JPanel inbox() {
        final JPanel result = CampusStyle.panel(CampusStyle.PAPER, 0);
        result.setMinimumSize(new Dimension(MIN_LIST_WIDTH, 0));
        final JLabel title = CampusStyle.label("Messages", CampusStyle.LARGE, true);
        title.setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAD, CampusStyle.PAD, 0, 0));
        result.add(title, BorderLayout.NORTH);
        people.setBackground(CampusStyle.PAPER);
        people.setFixedCellHeight(CONTACT_HEIGHT);
        people.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        people.getAccessibleContext().setAccessibleName("Conversations");
        people.setCellRenderer(this::contact);
        people.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !rebuilding) {
                showThread();
            }
        });
        final JScrollPane list = new JScrollPane(people);
        list.setBorder(BorderFactory.createEmptyBorder());
        list.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        result.add(list);
        return result;
    }

    private Component contact(JList<? extends String> list, String name, int index, boolean selected, boolean focus) {
        final JPanel row = CampusStyle.panel(CampusStyle.PAPER, CampusStyle.GAP);
        if (selected) {
            row.setBackground(CampusStyle.MINT);
        }
        final String id = ids.get(index);
        row.add(new JLabel(new ChatAvatar(id, name)), BorderLayout.WEST);
        final JPanel words = new JPanel(new java.awt.GridLayout(2, 1));
        words.setOpaque(false);
        final JLabel title = CampusStyle.label(name, CampusStyle.BODY, false);
        title.setFont(title.getFont().deriveFont(Font.BOLD));
        words.add(title);
        final JLabel preview = CampusStyle.label(previews.getOrDefault(id, "Start a conversation"), CampusStyle.SMALL,
                false);
        preview.setForeground(CampusStyle.MUTED);
        words.add(preview);
        row.add(words);
        return row;
    }

    private JPanel conversation() {
        final JPanel room = CampusStyle.panel(CampusStyle.WHITE, 0);
        final JPanel top = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        heading.setIconTextGap(CampusStyle.GAP);
        top.add(heading);
        top.add(profile, BorderLayout.EAST);
        room.add(top, BorderLayout.NORTH);
        room.add(transcript);
        final JPanel footer = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.GAP);
        footer.add(composer);
        room.add(footer, BorderLayout.SOUTH);
        return room;
    }

    private void reload() {
        try {
            final Map<String, String> contacts = controller.inbox();
            previews = controller.previews();
            if (!ids.equals(new ArrayList<>(contacts.keySet())) || !new ArrayList<>(contacts.values())
                    .equals(java.util.Collections.list(names.elements()))) {
                rebuilding = true;
                ids.clear();
                ids.addAll(contacts.keySet());
                names.clear();
                contacts.values().forEach(names::addElement);
                if (!ids.isEmpty()) {
                    people.setSelectedIndex(Math.max(0, ids.indexOf(active)));
                }
            }
            people.repaint();
            showThread();
        }
        catch (IllegalStateException | IllegalArgumentException ex) {
            heading.setText(ex.getMessage());
        }
        finally {
            rebuilding = false;
        }
    }

    private void showThread() {
        final int index = people.getSelectedIndex();
        String peer = null;
        String name = "Your conversations";
        if (index >= 0) {
            peer = ids.get(index);
            name = names.get(index);
        }
        if (!Objects.equals(active, peer)) {
            if (active != null) {
                drafts.put(active, draft.getText());
            }
            active = peer;
            draft.setText(drafts.getOrDefault(active, ""));
        }
        heading.setText(name);
        heading.setIcon(null);
        profile.setVisible(active != null);
        send.setEnabled(active != null);
        draft.setEnabled(active != null);
        if (active == null) {
            transcript.display("", "", List.of());
        }
        else {
            heading.setIcon(new ChatAvatar(active, name));
            transcript.display(active, name, controller.chat(active));
        }
    }

    private void profile() {
        if (active != null) {
            PublicProfilePage.open(this, controller, active, "Back to conversation");
        }
    }

    private void send() {
        if (active != null && !draft.getText().isBlank()) {
            try {
                controller.send(active, draft.getText());
                draft.setText("");
                reload();
                draft.requestFocusInWindow();
            }
            catch (IllegalArgumentException | IllegalStateException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        }
    }
}
