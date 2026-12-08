package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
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
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.Timer;

import interface_adapter.social.SocialController;

/** Match inbox with per-conversation drafts and an independently scrolling message pane. */
final class InboxPanel extends JPanel {
    private static final int LIST_WIDTH = 280;
    private static final int CONTACT_HEIGHT = 64;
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
    private final JLabel heading = CampusStyle.label("Messages", CampusStyle.TITLE, true);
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
        super(new BorderLayout(CampusStyle.SECTION, 0));
        this.controller = controller;
        setBackground(CampusStyle.PAPER);
        setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAGE_TOP, CampusStyle.PAGE, CampusStyle.PAGE_BOTTOM,
                CampusStyle.PAGE));
        send.setIcon(new CampusIcon(CampusIcon.Shape.SEND, CampusStyle.BODY));
        add(inbox(), BorderLayout.WEST);
        add(conversation(), BorderLayout.CENTER);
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
        final JPanel result = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.GAP + 2);
        result.setPreferredSize(new Dimension(LIST_WIDTH, 0));
        final JLabel title = CampusStyle.label("Messages", CampusStyle.TITLE + 2, true);
        title.setBorder(BorderFactory.createEmptyBorder(CampusStyle.TIGHT, CampusStyle.GAP - 2, 2, 0));
        result.add(title, BorderLayout.NORTH);
        people.setBackground(CampusStyle.WHITE);
        people.setFixedCellHeight(CONTACT_HEIGHT);
        people.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        people.getAccessibleContext().setAccessibleName("Conversations");
        people.setCellRenderer(this::contact);
        people.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !rebuilding) {
                showThread();
            }
        });
        result.add(CampusStyle.scroll(people, CampusStyle.WHITE));
        return result;
    }

    private Component contact(JList<? extends String> list, String name, int index, boolean selected, boolean focus) {
        final JPanel row = new ContactRow(selected);
        final String id = ids.get(index);
        row.add(new JLabel(new ChatAvatar(id, name)), BorderLayout.WEST);
        final JPanel words = new JPanel(new java.awt.GridLayout(2, 1));
        words.setOpaque(false);
        final JLabel title = CampusStyle.label(name, CampusStyle.BODY, false);
        title.setFont(CampusStyle.medium(CampusStyle.BODY));
        words.add(title);
        words.add(CampusStyle.caption(previews.getOrDefault(id, "Start a conversation")));
        row.add(words);
        return row;
    }

    private JPanel conversation() {
        final JPanel room = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.GAP + 2);
        final JPanel top = new JPanel(new BorderLayout(CampusStyle.GAP, 0));
        top.setOpaque(false);
        top.setBorder(BorderFactory.createEmptyBorder(2, CampusStyle.TIGHT, 2, 0));
        heading.setIconTextGap(CampusStyle.GAP);
        top.add(heading);
        CampusStyle.tonal(profile);
        profile.setIcon(new CampusIcon(CampusIcon.Shape.USER, CampusStyle.BODY));
        top.add(profile, BorderLayout.EAST);
        room.add(top, BorderLayout.NORTH);
        room.add(transcript);
        room.add(composer, BorderLayout.SOUTH);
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

    /** One conversation in the list; the selected one sits on a rounded mint surface. */
    private static final class ContactRow extends JPanel {
        private final boolean selected;

        ContactRow(boolean selected) {
            super(new BorderLayout(CampusStyle.GAP, 0));
            this.selected = selected;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(CampusStyle.GAP - 2, CampusStyle.GAP - 2, CampusStyle.GAP - 2,
                    CampusStyle.GAP - 2));
        }

        @Override
        protected void paintComponent(java.awt.Graphics graphics) {
            if (selected) {
                final java.awt.Graphics2D pen = (java.awt.Graphics2D) graphics.create();
                pen.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                pen.setColor(CampusStyle.MINT);
                pen.fillRoundRect(0, 1, getWidth(), getHeight() - 2, CampusStyle.ARC, CampusStyle.ARC);
                pen.dispose();
            }
            super.paintComponent(graphics);
        }
    }
}
