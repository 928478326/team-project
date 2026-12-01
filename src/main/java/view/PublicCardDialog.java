package view;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import interface_adapter.social.SocialController;

/** Displays a student's public answers and their whole photo gallery. */
final class PublicCardDialog {
    private static final String SEPARATOR = ", ";
    private static final int PHOTO_EDGE = 360;
    private static final int WIDTH = 440;
    private static final int HEIGHT = 420;

    private PublicCardDialog() {
    }

    static void show(Component parent, SocialController controller, String id) {
        show(parent, controller, id, false);
    }

    static void show(Component parent, SocialController controller, String id, boolean reserved) {
        try {
            final var card = controller.card(id);
            if (reserved) {
                controller.requireIntroduction(id);
            }
            final JPanel body = new JPanel();
            body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
            final JTextArea about = new JTextArea(card.getBio() + "\n\n"
                    + String.join(SEPARATOR, card.getGoals()) + "\n"
                    + String.join(SEPARATOR, card.getInterests()) + "\n" + String.join(SEPARATOR, card.getFormats()));
            about.setLineWrap(true);
            about.setWrapStyleWord(true);
            about.setEditable(false);
            body.add(about);
            for (String photo : card.getPhotos()) {
                final JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
                row.add(new JLabel(ProfilePhotos.icon(photo, PHOTO_EDGE)));
                body.add(row);
            }
            final JScrollPane scroll = new JScrollPane(body);
            scroll.setPreferredSize(new Dimension(WIDTH, HEIGHT));
            JOptionPane.showMessageDialog(parent, scroll, card.getName(), JOptionPane.PLAIN_MESSAGE);
        }
        catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(parent, ex.getMessage());
        }
    }
}
