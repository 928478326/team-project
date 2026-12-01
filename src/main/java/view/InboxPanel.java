package view;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Timer;

import interface_adapter.social.SocialController;

/** Match list, private thread and composer with periodic refresh while visible. */
final class InboxPanel extends JPanel {
    private static final double LIST_PROPORTION = 0.25;
    private static final int REFRESH_MILLIS = 3000;
    private final DefaultListModel<String> names = new DefaultListModel<>();
    private final JList<String> people = new JList<>(names);
    private final List<String> ids = new ArrayList<>();
    private final JButton send = new JButton("Send");
    private final JButton profile = new JButton("View profile");
    private final JLabel heading = CampusStyle.label("Messages", CampusStyle.LARGE, true);
    private final JTextArea history = new JTextArea();
    private final JTextField draft = new JTextField();
    private final SocialController controller;
    private final Timer refresh;
    private boolean rebuilding;

    InboxPanel(SocialController controller) {
        super(new BorderLayout());
        this.controller = controller;
        setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAD, CampusStyle.PAD, CampusStyle.PAD, CampusStyle.PAD));
        add(heading, BorderLayout.NORTH);
        history.setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAD, CampusStyle.PAD,
                CampusStyle.PAD, CampusStyle.PAD));
        people.setFixedCellHeight(CampusStyle.LARGE);
        CampusStyle.select(send, true);
        history.setEditable(false);
        history.setLineWrap(true);
        history.setWrapStyleWord(true);
        people.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !rebuilding) {
                draft.setText("");
                showThread();
            }
        });
        final JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(people), new JScrollPane(history));
        split.setResizeWeight(LIST_PROPORTION);
        split.setDividerLocation(CampusStyle.PAD * CampusStyle.GAP);
        add(split, BorderLayout.CENTER);
        final JPanel composer = new JPanel(new BorderLayout());

        profile.addActionListener(event -> {
            if (peer() != null) {
                PublicProfilePage.open(this, controller, peer(), "Back to conversation");
            }
        });
        send.addActionListener(event -> send());
        draft.addActionListener(event -> send());
        composer.add(profile, BorderLayout.WEST);
        composer.add(draft, BorderLayout.CENTER);
        composer.add(send, BorderLayout.EAST);
        add(composer, BorderLayout.SOUTH);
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

    private String peer() {
        String result = null;
        final int index = people.getSelectedIndex();
        if (index >= 0 && index < ids.size()) {
            result = ids.get(index);
        }
        return result;
    }

    private void reload() {
        try {
            final String selected = peer();
            final Map<String, String> contacts = controller.inbox();
            rebuilding = true;
            ids.clear();
            ids.addAll(contacts.keySet());
            names.clear();
            contacts.values().forEach(names::addElement);
            if (!ids.isEmpty()) {
                people.setSelectedIndex(Math.max(0, ids.indexOf(selected)));
            }
            rebuilding = false;
            showThread();
        }
        catch (IllegalStateException ex) {
            history.setText(ex.getMessage());
        }
    }

    private void showThread() {
        final boolean selected = peer() != null;
        profile.setEnabled(selected);
        send.setEnabled(selected);
        draft.setEnabled(selected);
        heading.setText("Messages");
        if (selected) {
            heading.setText("Messages  /  " + people.getSelectedValue());
        }
        if (peer() == null) {
            history.setText("When you both like each other, your conversation appears here.");
        }
        else {
            final String text = String.join("\n\n", controller.thread(peer()));
            if (!history.getText().equals(text)) {
                history.setText(text);
                history.setCaretPosition(history.getDocument().getLength());
            }
        }
    }

    private void send() {
        if (peer() != null) {
            try {
                controller.send(peer(), draft.getText());
                draft.setText("");
                showThread();
            }
            catch (IllegalArgumentException | IllegalStateException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        }
    }
}
