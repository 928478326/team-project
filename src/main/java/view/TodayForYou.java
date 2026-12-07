package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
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
    private final JLabel title = CampusStyle.label("", CampusStyle.PAD, true);
    private final JLabel time = CampusStyle.label("", CampusStyle.SMALL, false);
    private final JButton viewPick;
    private EventRow pick;

    TodayForYou(CommunityEventsViewModel model, SessionViewModel session, Consumer<String> open, Runnable seeAll) {
        super(new BorderLayout(CampusStyle.PAD, 0));
        setBackground(CampusStyle.MINT);
        setBorder(BorderFactory.createEmptyBorder(CampusStyle.GAP, CampusStyle.PAD,
                CampusStyle.GAP, CampusStyle.PAD));
        add(CampusStyle.label("For you", CampusStyle.PAD, true), BorderLayout.WEST);
        final JPanel event = CampusStyle.panel(CampusStyle.MINT, 0);
        event.add(title, BorderLayout.NORTH);
        event.add(time, BorderLayout.CENTER);
        add(event, BorderLayout.CENTER);
        viewPick = CampusStyle.button("View pick", () -> open.accept(pick.getEventId()), true);
        final var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, CampusStyle.GAP, 0));
        actions.setOpaque(false);
        actions.add(viewPick);
        actions.add(CampusStyle.button("See all picks", seeAll, false));
        add(actions, BorderLayout.EAST);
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
