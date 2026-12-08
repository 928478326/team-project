package view;

import java.util.Objects;

import javax.swing.JButton;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.calendar.CalendarRosterLoader;
import interface_adapter.community.CommunityEventsState.EventRow;
import interface_adapter.social.SocialController;

/**
 * The icon on an activity's details that opens who is going.
 *
 * <p>It shows to the organizer and to students who joined, and opens the same guest list as the
 * calendar, with each person's profile one click away once profiles are wired.
 *
 * <p><b>Owner: Track B (Community &amp; Calendar Lead)</b>
 */
public final class ActivityPeopleButton extends JButton {
    private static final String CAPTION = "See who's going";
    private final SessionViewModel session;
    private final CalendarRosterLoader loader;
    private SocialController social;
    private EventRow shown;

    /**
     * Creates the button, hidden until {@link #display(EventRow)} shows an activity the student is going to.
     *
     * @param session signed-in student
     * @param loader loads the organizer and participants
     */
    public ActivityPeopleButton(SessionViewModel session, CalendarRosterLoader loader) {
        super(new PeopleIcon());
        this.session = Objects.requireNonNull(session);
        this.loader = Objects.requireNonNull(loader);
        setName("activityPeople");
        setToolTipText(CAPTION);
        getAccessibleContext().setAccessibleName(CAPTION);
        setVisible(false);
        addActionListener(event -> openShown());
    }

    /**
     * Shows the button for an activity the signed-in student joined or organizes.
     *
     * @param row activity on the details, or {@code null} when none is
     */
    public void display(EventRow row) {
        shown = row;
        final SessionState state = session.getState();
        final boolean going = row != null && state.isLoggedIn()
                && (row.isJoinedByCurrentUser() || state.getUserId().equals(row.getCreatorId()));
        setVisible(going);
        setEnabled(going);
    }

    /**
     * Lets the guest list open each person's public profile.
     *
     * @param controller opens public profiles
     */
    public void enableProfiles(SocialController controller) {
        social = controller;
    }

    private void openShown() {
        final EventRow row = shown;
        if (row != null && isVisible()) {
            CalendarActivityPage.openFromActivity(this, session.getState().getUserId(), row.getEventId(),
                    row.getTitle(), row.getStartsAtDisplay() + " (Toronto)", social, loader);
        }
    }
}
