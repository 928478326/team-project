package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import interface_adapter.SessionViewModel;
import interface_adapter.community.CommunityEventsState;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.community.CommunityEventsViewModel;

/** The first personalized activity and a direct route to the full feed. */
final class TodayForYou extends JPanel {
    private static final int TITLE_SIZE = CampusStyle.TITLE - 1;
    private static final Color EDGE = new Color(0xCDE3D6);
    private final JLabel title = CampusStyle.label("", TITLE_SIZE, true);
    private final JLabel time = CampusStyle.caption("");
    private final JButton viewPick;
    private EventRow pick;

    TodayForYou(CommunityEventsViewModel model, SessionViewModel session, Consumer<String> open, Runnable seeAll) {
        super(new BorderLayout());
        setOpaque(false);
        final CampusCard card = new CampusCard(CampusStyle.MINT);
        card.setLayout(new BorderLayout(CampusStyle.PAD, 0));
        card.setPadding(CampusStyle.SPACE, CampusStyle.PAD);
        card.setEdge(EDGE);
        final JLabel badge = CampusStyle.label("For you", CampusStyle.SMALL, true);
        badge.setForeground(CampusStyle.FOREST);
        badge.setIcon(new CampusIcon(CampusIcon.Shape.SPARK, CampusStyle.BODY));
        final JPanel event = new JPanel(new Stack(2));
        event.setOpaque(false);
        event.add(badge);
        event.add(title);
        event.add(time);
        card.add(event, BorderLayout.CENTER);
        viewPick = CampusStyle.button("View pick", () -> open.accept(pick.getEventId()), true);
        final var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, CampusStyle.GAP, 0));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, -CampusStyle.GAP));
        actions.add(viewPick);
        actions.add(CampusStyle.button("See all picks", seeAll, false));
        final JPanel side = new JPanel(new GridBagLayout());
        side.setOpaque(false);
        side.add(actions);
        card.add(side, BorderLayout.EAST);
        add(card);
        model.addPropertyChangeListener(change -> {
            render(model.getState(), session.getState().getUserId(),
                    CommunityEventsViewModel.LOADING_PICKS.equals(change.getPropertyName()));
        });
        render(model.getState(), session.getState().getUserId(), false);
    }

    private void render(CommunityEventsState state, String owner, boolean loading) {
        pick = state.getEvents().stream().filter(row -> owner.equals(row.getRecommendationOwner()))
                .findFirst().orElse(null);
        viewPick.setVisible(pick != null);
        time.setVisible(pick != null);
        if (pick != null) {
            title.setText(pick.getTitle());
            time.setText(pick.getCommunityName() + "    /    " + pick.getStartsAtDisplay());
        }
        else if (state.hasRecommendationLoadError()) {
            title.setText("Could not load your picks.");
        }
        else if (loading) {
            title.setText("Finding activities for you...");
        }
        else {
            title.setText("No new activities to join right now.");
        }
    }
}
