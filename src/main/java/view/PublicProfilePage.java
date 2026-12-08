package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import interface_adapter.social.PublicCardState;
import interface_adapter.social.SocialController;

/** A student's public profile, shown within the feature from which the visitor arrived. */
final class PublicProfilePage extends JPanel {
    private static final int NAME_SIZE = 40;
    private static final int INSET = 30;
    private static final int IDENTITY_PAD = INSET - 12;
    private static final int TITLE_GAP = 18;

    private PublicProfilePage() {
        super(new BorderLayout());
        setBackground(CampusStyle.PAPER);
        getAccessibleContext().setAccessibleName("Public profile");
    }

    static void open(Component source, SocialController controller, String id, String backLabel) {
        open(source, () -> controller.card(id), backLabel, () -> { });
    }

    static void open(Component source, Supplier<PublicCardState> lookup, String backLabel, Runnable restored) {
        final var page = new PublicProfilePage();
        MainShellView.containing(source).showDetail(page, backLabel, restored);
        page.load(lookup);
    }

    private void load(Supplier<PublicCardState> lookup) {
        showMessage("Loading profile...", null);
        CompletableFuture.supplyAsync(lookup).whenCompleteAsync((card, failure) -> {
            if (MainShellView.containing(this) != null && failure == null) {
                render(card.getName(), card.getBio(), card.getPhotos(), card.getInterests(), card.getGoals(),
                        card.getFormats());
            }
            else if (MainShellView.containing(this) != null) {
                loadFailed(failure.getCause(), () -> load(lookup));
            }
        }, SwingUtilities::invokeLater);
    }

    private void loadFailed(Throwable reason, Runnable retry) {
        if (reason instanceof IllegalArgumentException) {
            showMessage(reason.getMessage(), null);
        }
        else {
            showMessage("Could not load this profile.", retry);
        }
    }

    private void showMessage(String text, Runnable retry) {
        final JPanel message = CampusStyle.panel(CampusStyle.WHITE, INSET);
        message.add(CampusStyle.label(text, CampusStyle.TITLE, true), BorderLayout.NORTH);
        if (retry != null) {
            message.add(AgendaCards.actions(CampusStyle.button("Try again", retry, false)), BorderLayout.CENTER);
        }
        removeAll();
        add(message, BorderLayout.NORTH);
        revalidate();
        repaint();
    }

    private void render(String name, String bio, List<String> photos, Collection<String> interests,
            Collection<String> goals, Collection<String> formats) {
        final CampusCard hero = new CampusCard(CampusStyle.FOREST);
        hero.setBlend(CampusStyle.DEEP);
        hero.setArc(CampusStyle.HERO_ARC);
        hero.setLayout(new BorderLayout(CampusStyle.PAD, 0));
        hero.setPadding(CampusStyle.SPACE);
        hero.add(identity(name, bio));
        if (!photos.isEmpty()) {
            hero.add(new ProfileGallery(photos, name), BorderLayout.EAST);
        }
        final JPanel facts = new JPanel(new GridLayout(1, 0, CampusStyle.SPACE, 0));
        facts.setOpaque(false);
        addFact(facts, "Interests", interests);
        addFact(facts, "Looking for", goals);
        addFact(facts, "Meetup preferences", formats);
        final JPanel summary = CampusStyle.panel(CampusStyle.PAPER, 0);
        ((BorderLayout) summary.getLayout()).setVgap(CampusStyle.SPACE);
        summary.add(hero, BorderLayout.NORTH);
        summary.add(facts, BorderLayout.CENTER);
        final JPanel paper = CampusStyle.panel(CampusStyle.PAPER, 0);
        paper.add(summary, BorderLayout.NORTH);
        final JScrollPane scroll = CampusStyle.scroll(paper, CampusStyle.PAPER);
        removeAll();
        add(scroll);
        revalidate();
        repaint();
    }

    private static JPanel identity(String name, String bio) {
        final JPanel identity = new JPanel(new BorderLayout());
        identity.setOpaque(false);
        identity.setBorder(BorderFactory.createEmptyBorder(IDENTITY_PAD, IDENTITY_PAD, IDENTITY_PAD, IDENTITY_PAD));
        final JPanel words = AgendaCards.column();
        final JLabel kind = CampusStyle.label("Public profile", CampusStyle.BODY, false);
        kind.setForeground(CampusStyle.GOLD);
        kind.setFont(CampusStyle.medium(CampusStyle.SMALL));
        words.add(kind);
        words.add(Box.createVerticalStrut(TITLE_GAP));
        final var title = AgendaCards.copy(name, NAME_SIZE, CampusStyle.WHITE);
        title.setFont(CampusStyle.label("", NAME_SIZE, true).getFont());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        words.add(title);
        if (!bio.isBlank()) {
            words.add(Box.createVerticalStrut(CampusStyle.GAP));
            final var about = AgendaCards.copy(bio, CampusStyle.BODY, CampusStyle.WHITE);
            about.setAlignmentX(Component.LEFT_ALIGNMENT);
            words.add(about);
        }
        identity.add(words, BorderLayout.NORTH);
        return identity;
    }

    private static void addFact(JPanel facts, String label, Collection<String> values) {
        if (!values.isEmpty()) {
            final JPanel block = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
            block.add(CampusStyle.label(label, CampusStyle.TITLE - 1, true), BorderLayout.NORTH);
            final var text = AgendaCards.copy(String.join(", ", new TreeSet<>(values)),
                    CampusStyle.BODY, CampusStyle.MUTED);
            block.add(text);
            facts.add(block);
        }
    }
}
