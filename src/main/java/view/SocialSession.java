package view;

import java.awt.BorderLayout;
import java.util.concurrent.ForkJoinPool;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import interface_adapter.SessionViewModel;
import interface_adapter.recommendation_history.VisibleImpressionController;
import interface_adapter.social.DiscoveryPresenter;
import interface_adapter.social.IcebreakerController;
import interface_adapter.social.PeopleIntentPresenter;
import interface_adapter.social.SocialController;

/** Coordinates registration, the sign-in invitation and the resumable introduction deck. */
public final class SocialSession {
    private final MainShellView shell;
    private final SessionViewModel session;
    private final SocialController controller;
    private final JPanel messages = new JPanel(new BorderLayout());
    private final JButton resume = new JButton("Continue introductions");
    private final JLabel introStatus = CampusStyle.label("", CampusStyle.BODY, false);
    private final RecommendedPeoplePanel people;
    private String owner = "";
    private DiscoveryDeck deck;

    public SocialSession(MainShellView shell, SessionViewModel session, SocialController controller,
            DiscoveryPresenter presenter, VisibleImpressionController impressions, IcebreakerController openers,
            PeopleIntentPresenter recommendations) {
        this.shell = shell;
        this.session = session;
        this.controller = controller;
        shell.addFeatureTab("messages", "Messages", messages, null);
        shell.addFeatureTab(CampusRoute.INTRO.key(), "Introductions",
                introPage("Introductions", introStatus, resume, "Back to introductions"), this::updateIntroductions);
        people = new RecommendedPeoplePanel(controller, recommendations);
        shell.addFeatureTab(CampusRoute.ADD_PEOPLE.key(), "Recommended people", people, people::refresh);
        presenter.addPropertyChangeListener(event -> {
            deck = new DiscoveryDeck(controller, presenter.getState(), this::updateIntroductions,
                    session, impressions, openers, ForkJoinPool.commonPool());
            updateIntroductions();
        });
        controller.addMatchingListener(event -> {
            if (Boolean.FALSE.equals(event.getNewValue())) {
                deck = null;
                people.clear();
                updateIntroductions();
            }
        });
        session.addPropertyChangeListener(event -> {
            if (SwingUtilities.isEventDispatchThread()) {
                sessionChanged();
            }
            else {
                SwingUtilities.invokeLater(this::sessionChanged);
            }
        });
    }

    private JPanel introPage(String title, JLabel status, JButton button, String back) {
        final JPanel introPage = CampusStyle.panel(CampusStyle.PAPER, CampusStyle.PAD);
        introPage.add(CampusStyle.label(title, CampusStyle.LARGE, true), BorderLayout.NORTH);
        final JPanel card = AgendaCards.section("Your introductions", status);
        button.addActionListener(event -> showDeck(back));
        card.add(AgendaCards.actions(button,
                CampusStyle.button("Open messages", () -> shell.showTab(CampusRoute.MESSAGES.key()), false)),
                BorderLayout.SOUTH);
        final JPanel body = CampusStyle.panel(CampusStyle.PAPER, 0);
        body.add(card, BorderLayout.NORTH);
        introPage.add(body, BorderLayout.CENTER);
        return introPage;
    }

    private void sessionChanged() {
        final String id = session.getState().getUserId();
        if (!owner.equals(id)) {
            owner = id;
            people.clear();
            deck = null;
            updateIntroductions();
            messages.removeAll();
            shell.setRegistration(null);
            if (session.getState().isLoggedIn()) {
                messages.add(new InboxPanel(controller));
                enterOrRegister();
            }
            messages.revalidate();
            messages.repaint();
        }
    }

    private void enterOrRegister() {
        try {
            if (controller.mine().getVisibility().isEmpty()) {
                shell.setRegistration(new QuestionnairePanel(controller, form -> finishRegistration()));
            }
            else {
                finishRegistration();
            }
        }
        catch (IllegalStateException ex) {
            final JPanel error = new JPanel();
            error.add(new JLabel(ex.getMessage()));
            final JButton retry = new JButton("Retry loading profile");
            retry.addActionListener(event -> enterOrRegister());
            error.add(retry);
            shell.setRegistration(error);
        }
    }

    private void finishRegistration() {
        controller.enter();
        shell.setRegistration(null);
    }

    private void updateIntroductions() {
        int count = 0;
        if (deck != null) {
            count = deck.remainingCount();
        }
        resume.setEnabled(count > 0);
        if (count == 0) {
            introStatus.setText("No introductions waiting. New eligible cards appear at sign-in when matching is on.");
            shell.setTodayNotice(null);
        }
        else {
            String waiting = count + " introductions waiting";
            if (count == 1) {
                waiting = "1 introduction waiting";
            }
            introStatus.setText(waiting);
            final JPanel notice = CampusStyle.panel(CampusStyle.MINT, CampusStyle.GAP);
            notice.add(CampusStyle.label(waiting, CampusStyle.BODY, false));
            notice.add(CampusStyle.button("View introductions", () -> showDeck("Back to Today"), false),
                    BorderLayout.EAST);
            shell.setTodayNotice(notice);
        }
    }

    private void showDeck(String back) {
        if (deck != null && deck.remainingCount() > 0 && owner.equals(session.getState().getUserId())) {
            shell.showDetail(deck, back);
            deck.render();
        }
    }
}
