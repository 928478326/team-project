package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.TreeSet;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;

import interface_adapter.recommendation.RecommendationState;

/** A saved match-card preview and the empty recommendations area. */
final class ProfilePreviewPanel extends JPanel {
    private static final int FACE = 42;
    private static final int SIDE = ProfileLayout.GAP - 4;
    private final JLabel name = ProfileLayout.heading("", ProfileLayout.TITLE - 4);
    private final JTextArea bio = ProfileLayout.wrappingText();
    private final JTextArea weekend = ProfileLayout.wrappingText();
    private final JTextArea interests = ProfileLayout.wrappingText();
    private final JTextArea contact = ProfileLayout.wrappingText();

    ProfilePreviewPanel() {
        super(new BorderLayout());
        setOpaque(false);
        final JPanel stack = ProfileLayout.column();
        ProfileLayout.append(stack, profileCard());
        final JTextArea empty = ProfileLayout.wrappingText();
        empty.setText("Eligible introductions open when you sign in with buddy matching enabled.");
        ProfileLayout.append(stack, ProfileLayout.card("Buddy recommendations", empty));
        add(stack, BorderLayout.NORTH);
    }

    private JPanel profileCard() {
        final CampusCard top = new CampusCard(CampusStyle.FOREST);
        top.setBlend(CampusStyle.DEEP);
        top.setLayout(new BorderLayout(0, ProfileLayout.GAP - 2));
        top.setPadding(ProfileLayout.PAD - 2, ProfileLayout.PAD);
        final JLabel heading = new JLabel("Match card preview");
        heading.setFont(CampusStyle.medium(CampusStyle.FINE));
        heading.setForeground(CampusStyle.GOLD);
        name.setForeground(Color.WHITE);
        name.setIconTextGap(ProfileLayout.GAP);
        name.setPreferredSize(new Dimension(0, Math.max(FACE, name.getFontMetrics(name.getFont()).getHeight())));
        top.add(heading, BorderLayout.NORTH);
        top.add(name, BorderLayout.CENTER);
        final JPanel details = ProfileLayout.column();
        details.setBorder(BorderFactory.createEmptyBorder(ProfileLayout.GAP, SIDE, 0, SIDE));
        ProfileLayout.append(details, bio);
        ProfileLayout.append(details, ProfileLayout.field("Weekend style", weekend));
        ProfileLayout.append(details, ProfileLayout.field("Communities", interests));
        ProfileLayout.append(details, ProfileLayout.field("Contact", contact));
        final JPanel card = CampusStyle.panel(CampusStyle.WHITE, ProfileLayout.GAP - 2);
        card.add(top, BorderLayout.NORTH);
        card.add(details, BorderLayout.CENTER);
        return card;
    }

    void populate(RecommendationState state) {
        name.setText(state.getDisplayName());
        name.setIcon(new AvatarIcon(state.getDisplayName(), FACE));
        bio.setText(state.getBio());
        bio.setVisible(!state.getBio().isBlank());
        weekend.setText(ProfileEditorPanel.styleLabel(state.getWeekendStyleCode()));
        interests.setText(String.join(", ", new TreeSet<>(state.getInterestedCommunityIds())));
        String visibleContact = "Hidden on match cards";
        if (state.isShareContactInfo()) {
            visibleContact = state.getContactInfo();
            if (visibleContact.isBlank()) {
                visibleContact = "No contact added";
            }
        }
        contact.setText(visibleContact);
    }

    void clear() {
        name.setText("");
        name.setIcon(null);
        bio.setText("");
        weekend.setText("");
        interests.setText("");
        contact.setText("");
    }
}
