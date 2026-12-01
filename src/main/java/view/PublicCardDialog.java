package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.Collection;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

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
        try {
            final var card = controller.card(id);
            final JPanel body = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
            final JPanel answers = AgendaCards.column();
            answers.add(CampusStyle.label(card.getName(), CampusStyle.LARGE, true));
            if (!card.getBio().isBlank()) {
                final var bio = AgendaCards.copy(card.getBio(), CampusStyle.BODY, CampusStyle.INK);
                bio.setAlignmentX(Component.LEFT_ALIGNMENT);
                answers.add(bio);
            }
            addAnswers(answers, "Interests", card.getInterests());
            addAnswers(answers, "Looking for", card.getGoals());
            addAnswers(answers, "Meetup preferences", card.getFormats());
            for (String photo : card.getPhotos()) {
                answers.add(Box.createVerticalStrut(CampusStyle.GAP));
                answers.add(new JLabel(ProfilePhotos.icon(photo, PHOTO_EDGE)));
            }
            body.add(answers, BorderLayout.NORTH);
            final JScrollPane scroll = new JScrollPane(body);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.getVerticalScrollBar().setUnitIncrement(CampusStyle.PAD);
            scroll.setPreferredSize(new Dimension(WIDTH, HEIGHT));
            JOptionPane.showMessageDialog(parent, scroll, card.getName(), JOptionPane.PLAIN_MESSAGE);
        }
        catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(parent, ex.getMessage());
        }
    }

    private static void addAnswers(JPanel answers, String name, Collection<String> values) {
        if (!values.isEmpty()) {
            answers.add(Box.createVerticalStrut(CampusStyle.GAP));
            final var label = CampusStyle.label(name, CampusStyle.SMALL, false);
            label.setForeground(CampusStyle.MUTED);
            answers.add(label);
            final var text = AgendaCards.copy(String.join(SEPARATOR, values), CampusStyle.BODY, CampusStyle.INK);
            text.setAlignmentX(Component.LEFT_ALIGNMENT);
            answers.add(text);
        }
    }
}
