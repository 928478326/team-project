package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import interface_adapter.social.PeopleIntentPresenter;
import interface_adapter.social.PersonRow;
import interface_adapter.social.SocialController;

/** Browses ranked public summaries independently of the sign-in introductions. */
final class RecommendedPeoplePanel extends JPanel {
    private static final int MAX_WIDTH = 960;
    private final SocialController controller;
    private final PeopleIntentPresenter ranking;
    private final JPanel rows = AgendaCards.column();
    private int request;

    RecommendedPeoplePanel(SocialController controller, PeopleIntentPresenter ranking) {
        this.ranking = ranking;
        setLayout(new BoxLayout(this, BoxLayout.X_AXIS));
        this.controller = controller;
        setBackground(CampusStyle.PAPER);
        setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAD, CampusStyle.PAD, CampusStyle.PAD, CampusStyle.PAD));
        final JPanel column = CampusStyle.panel(CampusStyle.PAPER, 0);
        column.setMaximumSize(new Dimension(MAX_WIDTH, Integer.MAX_VALUE));
        column.add(CampusStyle.label("Recommended people", CampusStyle.LARGE, true), BorderLayout.NORTH);
        final JPanel content = CampusStyle.panel(CampusStyle.PAPER, 0);
        content.add(rows, BorderLayout.NORTH);
        final JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(CampusStyle.PAD);
        column.add(scroll, BorderLayout.CENTER);
        column.setPreferredSize(new Dimension(MAX_WIDTH, column.getPreferredSize().height));
        add(Box.createHorizontalGlue());
        add(column);
        add(Box.createHorizontalGlue());
    }

    void clear() {
        request++;
        rows.removeAll();
        rows.revalidate();
        rows.repaint();
    }

    void refresh() {
        clear();
        final int pending = request;
        rows.add(CampusStyle.label("Finding people...", CampusStyle.BODY, false));
        CompletableFuture.supplyAsync(controller::recommendations).whenCompleteAsync((people, error) -> {
            if (pending == request) {
                complete(people, error);
                if (error == null && !people.isEmpty()) {
                    refine(people, pending);
                }
            }
        }, SwingUtilities::invokeLater);
    }

    private void refine(List<PersonRow> people, int pending) {
        ranking.refine(people, refined -> {
            if (pending == request) {
                complete(refined, null);
            }
        });
    }

    private void complete(List<PersonRow> people, Throwable error) {
        rows.removeAll();
        if (error == null) {
            display(people);
        }
        else {
            rows.add(AgendaCards.section("Could not load recommendations",
                    AgendaCards.actions(CampusStyle.button("Try again", this::refresh, false))));
        }
        rows.revalidate();
        rows.repaint();
    }

    private void display(List<PersonRow> people) {
        if (people.isEmpty()) {
            final JPanel empty = AgendaCards.section("No recommendations right now",
                    CampusStyle.label("You can review your matching preferences in your profile.", CampusStyle.BODY,
                            false));
            empty.add(AgendaCards.actions(CampusStyle.button("My profile", () -> {
                MainShellView.containing(this).showTab(CampusRoute.PROFILE.key());
            }, false)), BorderLayout.SOUTH);
            rows.add(empty);
        }
        for (PersonRow person : people) {
            rows.add(personCard(person));
            rows.add(Box.createVerticalStrut(CampusStyle.GAP));
        }
    }

    private JPanel personCard(PersonRow person) {
        final JPanel card = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(CampusStyle.LINE),
                card.getBorder()));
        card.add(new JLabel(new ChatAvatar(person.getId(), person.getName())), BorderLayout.WEST);
        final JPanel words = CampusStyle.panel(CampusStyle.WHITE, 0);
        words.add(CampusStyle.label(person.getName(), CampusStyle.PAD, true), BorderLayout.NORTH);
        if (!person.getBio().isBlank()) {
            words.add(AgendaCards.copy(person.getBio(), CampusStyle.BODY, CampusStyle.INK));
        }
        if (!person.getSharedInterest().isEmpty()) {
            final JLabel common = CampusStyle.label("Shared interest  /  " + person.getSharedInterest(),
                    CampusStyle.SMALL, false);
            common.setForeground(CampusStyle.MUTED);
            words.add(common, BorderLayout.SOUTH);
        }
        if (!person.getReason().isEmpty()) {
            final JPanel explanation = CampusStyle.panel(CampusStyle.WHITE, 0);
            explanation.add(words, BorderLayout.CENTER);
            explanation.add(AgendaCards.copy(person.getReason(), CampusStyle.SMALL, CampusStyle.MUTED),
                    BorderLayout.SOUTH);
            card.add(explanation, BorderLayout.CENTER);
        }
        else {
            card.add(words, BorderLayout.CENTER);
        }
        final var open = CampusStyle.button("View profile", () -> {
            PublicProfilePage.open(this, () -> controller.recommendedProfile(person.getId()),
                    "Back to Find people", this::refresh);
        }, false);
        open.getAccessibleContext().setAccessibleName("View profile for " + person.getName());
        card.add(AgendaCards.actions(open), BorderLayout.EAST);
        return card;
    }
}
