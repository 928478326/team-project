package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import interface_adapter.social.PeopleIntentPresenter;
import interface_adapter.social.PersonRow;
import interface_adapter.social.SocialController;

/** Browses ranked public summaries independently of the sign-in introductions. */
final class RecommendedPeoplePanel extends JPanel {
    private static final int MAX_WIDTH = 960;
    private static final int ROW_GAP = CampusStyle.GAP + 2;
    private static final int NAME_SIZE = CampusStyle.TITLE - 1;
    private final SocialController controller;
    private final PeopleIntentPresenter ranking;
    private final JPanel rows = new JPanel(new Stack(ROW_GAP)) {
        @Override
        public Dimension getPreferredSize() {
            // Cards stop growing at a readable width and shrink with a narrower page.
            int width = MAX_WIDTH;
            if (getParent() != null && getParent().getWidth() > 0) {
                width = Math.min(width, getParent().getWidth());
            }
            return new Dimension(width, super.getPreferredSize().height);
        }
    };
    private int request;

    RecommendedPeoplePanel(SocialController controller, PeopleIntentPresenter ranking) {
        super(new BorderLayout(0, CampusStyle.PAD));
        this.ranking = ranking;
        this.controller = controller;
        setBackground(CampusStyle.PAPER);
        setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAGE_TOP, CampusStyle.PAGE, CampusStyle.PAGE_BOTTOM,
                CampusStyle.PAGE));
        add(CampusStyle.heading("Recommended people",
                "Classmates with public profiles, ranked by what you have in common."), BorderLayout.NORTH);
        rows.setOpaque(false);
        final JPanel content = CampusStyle.panel(CampusStyle.PAPER, 0);
        content.add(rows, BorderLayout.WEST);
        add(CampusStyle.scroll(content, CampusStyle.PAPER), BorderLayout.CENTER);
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
        final JLabel loading = CampusStyle.label("Finding people...", CampusStyle.BODY, false);
        loading.setForeground(CampusStyle.MUTED);
        rows.add(loading);
        CompletableFuture.supplyAsync(controller::recommendations).whenCompleteAsync((people, error) -> {
            if (pending == request) {
                complete(people, error);
                if (error == null && !people.isEmpty()) {
                    refine(pending);
                }
            }
        }, SwingUtilities::invokeLater);
    }

    private void refine(int pending) {
        ranking.refine(refined -> {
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
            final JLabel hint = CampusStyle.label("You can review your matching preferences in your profile.",
                    CampusStyle.BODY, false);
            hint.setForeground(CampusStyle.MUTED);
            final JPanel empty = AgendaCards.section("No recommendations right now", hint);
            empty.add(AgendaCards.actions(CampusStyle.button("My profile", () -> {
                MainShellView.containing(this).showTab(CampusRoute.PROFILE.key());
            }, false)), BorderLayout.SOUTH);
            rows.add(empty);
        }
        for (PersonRow person : people) {
            rows.add(personCard(person));
        }
    }

    private JPanel personCard(PersonRow person) {
        final CampusCard card = new CampusCard(CampusStyle.WHITE);
        card.setLayout(new BorderLayout(CampusStyle.SPACE, 0));
        final JLabel face = new JLabel("", new ChatAvatar(person.getId(), person.getName()), SwingConstants.LEADING);
        face.setVerticalAlignment(SwingConstants.TOP);
        card.add(face, BorderLayout.WEST);
        final JPanel words = new JPanel(new Stack(CampusStyle.TIGHT));
        words.setOpaque(false);
        words.add(CampusStyle.label(person.getName(), NAME_SIZE, true));
        if (!person.getBio().isBlank()) {
            words.add(AgendaCards.copy(person.getBio(), CampusStyle.BODY, CampusStyle.INK));
        }
        if (!person.getSharedInterest().isEmpty()) {
            final JPanel common = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            common.setOpaque(false);
            common.add(Tag.fresh("Shared interest  /  " + person.getSharedInterest()));
            words.add(common);
        }
        if (!person.getReason().isEmpty()) {
            words.add(AgendaCards.copy(person.getReason(), CampusStyle.SMALL, CampusStyle.MUTED));
        }
        card.add(words, BorderLayout.CENTER);
        final var open = CampusStyle.tonal(CampusStyle.button("View profile", () -> {
            PublicProfilePage.open(this, () -> controller.recommendedProfile(person.getId()),
                    "Back to Find people", this::refresh);
        }, false));
        open.getAccessibleContext().setAccessibleName("View profile for " + person.getName());
        final JPanel side = new JPanel(new GridBagLayout());
        side.setOpaque(false);
        side.add(open);
        card.add(side, BorderLayout.EAST);
        return card;
    }
}
