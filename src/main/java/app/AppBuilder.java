package app;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.time.Clock;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Optional;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

import entity.User;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.ViewManagerModel;
import view.CampusStyle;
import view.MainShellView;
import view.ViewManager;

/**
 * Fluent Builder assembling the entire CampusBuddy Clean Architecture engine
 * (matching CSC207 Week 8's Main Component &amp; Builder pattern).
 */
public final class AppBuilder {

    public static final ZoneId TORONTO_ZONE = ZoneId.of("America/Toronto");
    private static final int DEFAULT_WIDTH = 1280;
    private static final int MIN_WIDTH = 1040;
    private static final int MIN_HEIGHT = 640;
    private static final int DEFAULT_HEIGHT = 820;

    private final DataAccessBundle dataAccessBundle;
    private final Clock clock;
    private final ZoneId zoneId;

    private final CardLayout rootCardLayout = new CardLayout();
    private final JPanel rootCardPanel = new JPanel(rootCardLayout);
    private final ViewManagerModel viewManagerModel = new ViewManagerModel();
    private final SessionViewModel sessionViewModel = new SessionViewModel();
    private MainShellView mainShellView;
    private AccountFeature accountFeature;
    private CommunityFeature communityFeature;
    private CalendarFeature calendarFeature;
    private CourseMatchFeature courseMatchFeature;
    private RatingsFeature ratingsFeature;
    private ProfileFeature profileFeature;

    public AppBuilder(DataAccessBundle dataAccessBundle, Clock clock, ZoneId zoneId) {
        CampusStyle.install();
        new ViewManager(rootCardPanel, rootCardLayout, viewManagerModel);
        this.dataAccessBundle =
                Objects.requireNonNull(dataAccessBundle, "dataAccessBundle must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.zoneId = Objects.requireNonNull(zoneId, "zoneId must not be null");
    }

    /**
     * Creates the authentication screen and the signed-in navigation shell.
     * @return this builder
     */
    public AppBuilder addAccountAndShellViews() {
        accountFeature = new AccountFeature(rootCardPanel);
        mainShellView = new MainShellView(sessionViewModel);
        rootCardPanel.add(mainShellView, mainShellView.getViewName());
        return this;
    }

    /**
     * Registers the community feed and personal calendar tabs.
     * @return this builder
     */
    public AppBuilder addCommunityAndCalendarViews() {
        communityFeature = new CommunityFeature(mainShellView, sessionViewModel);
        calendarFeature = new CalendarFeature(mainShellView, sessionViewModel, clock.withZone(zoneId));
        communityFeature.enablePlans(calendarFeature::openActivityMonth);
        return this;
    }

    /**
     * Registers course matching and buddy ratings.
     * @return this builder
     */
    public AppBuilder addCourseMatchAndRatingViews() {
        courseMatchFeature = new CourseMatchFeature(mainShellView, sessionViewModel);
        ratingsFeature = new RatingsFeature(mainShellView, sessionViewModel);
        return this;
    }

    /**
     * Registers the profile editor and buddy recommendations.
     * @return this builder
     */
    public AppBuilder addProfileAndRecommendView() {
        profileFeature = new ProfileFeature(mainShellView, sessionViewModel);
        return this;
    }

    /**
     * Wires Track A use cases: Signup, Login, Logout.
     * @return this builder
     */
    public AppBuilder addAuthUseCases() {
        accountFeature.wire(dataAccessBundle, sessionViewModel, viewManagerModel, mainShellView);
        return this;
    }

    /**
     * Wires Track B use cases: Browse Events, Create Event, Join Event, View Calendar.
     * @return this builder
     */
    public AppBuilder addCommunityAndCalendarUseCases() {
        communityFeature.wire(dataAccessBundle, clock, zoneId);
        final var agenda = new AgendaFeature(dataAccessBundle, clock, zoneId);
        communityFeature.installAgenda(mainShellView, sessionViewModel, agenda);
        calendarFeature.wire(dataAccessBundle, zoneId, sessionViewModel, communityFeature::openActivity);
        return this;
    }

    /**
     * Wires Track C use cases: Edit Schedule, Match Course Buddies, View Rateable Buddies, Rate Buddy.
     * @return this builder
     */
    public AppBuilder addCourseMatchAndRatingUseCases() {
        courseMatchFeature.wire(dataAccessBundle, clock);
        ratingsFeature.wire(dataAccessBundle, zoneId, clock);
        return this;
    }

    /**
     * Wires profile editing and buddy recommendations.
     * @return this builder
     */
    public AppBuilder addProfileAndRecommendUseCases() {
        profileFeature.wire(dataAccessBundle, sessionViewModel, clock, zoneId);
        final var social = SocialFeature.install(mainShellView, sessionViewModel, dataAccessBundle, clock);
        profileFeature.enableMatchingProfile(social);
        if (calendarFeature != null) {
            calendarFeature.enablePublicCards(social);
        }
        if (courseMatchFeature != null) {
            courseMatchFeature.enableAvailability(social);
        }
        if (communityFeature != null) {
            communityFeature.enablePublicCards(social);
        }
        return this;
    }

    /**
     * Registers the notification center and its use cases.
     * @return this builder
     */
    public AppBuilder addNotificationUseCases() {
        NotificationFeature.install(mainShellView, sessionViewModel, dataAccessBundle, zoneId, clock, id -> {
            final boolean available = ratingsFeature != null && calendarFeature != null;
            if (available) {
                ratingsFeature.openReminder(id);
            }
            return available;
        });
        return this;
    }

    /**
     * Opens a signed-in shell for isolated UI fixtures.
     * @param username seeded demo username (ignored if null/blank or not found)
     * @return this builder
     */
    public AppBuilder preAuthenticateDevUser(String username) {
        if (username != null && !username.isBlank()) {
            final String normalized = User.normalizeUsername(username);
            final Optional<User> found = dataAccessBundle.loginDataAccess().findByUsername(normalized);
            if (found.isPresent()) {
                final User user = found.get();
                sessionViewModel.setState(
                        SessionState.loggedIn(
                                user.getUserId(), user.getUsername(), user.getDisplayName()));
                sessionViewModel.firePropertyChanged();
                viewManagerModel.setState(ViewManagerModel.MAIN_SHELL_VIEW);
            }
        }
        return this;
    }

    /**
     * Finalizes and returns the configured root {@link JFrame}.
     *
     * @return ready-to-display Swing application window
     */
    public JFrame build() {
        if (calendarFeature != null && ratingsFeature != null) {
            calendarFeature.setFeedbackAction(ratingsFeature::openEvent);
        }
        final JFrame application = new JFrame("CampusBuddy " + "\u2014" + " UofT Student Buddy Finder");
        application.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        application.setMinimumSize(new Dimension(MIN_WIDTH, MIN_HEIGHT));
        application.setPreferredSize(new Dimension(DEFAULT_WIDTH, DEFAULT_HEIGHT));
        application.add(rootCardPanel);

        viewManagerModel.firePropertyChanged();
        return application;
    }
}
