package app;

import java.time.Clock;
import java.util.Arrays;
import java.util.List;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * Application entry point assembling CampusBuddy via {@link AppBuilder}.
 */
public final class Main {

    public static final String DEFAULT_SQLITE_PATH = "data/campusbuddy.db";

    private Main() {
    }

    /**
     * Launches the CampusBuddy desktop UI on the Swing Event Dispatch Thread.
     *
     * @param args optional runtime flags ({@code --sqlite} or {@code --demo})
     */
    public static void main(String[] args) {
        final Clock clock = Clock.systemUTC();
        final List<String> options = Arrays.asList(args);
        final DataAccessBundle bundle;
        if (options.contains("--demo") && !options.contains("--sqlite")) {
            bundle = new InMemoryDataAccessBundle(clock);
        }
        else {
            bundle = SqliteDataAccessBundle.withSampleAccounts(DEFAULT_SQLITE_PATH);
        }
        SwingUtilities.invokeLater(() -> showApplication(bundle, clock));
    }

    static JFrame showApplication(DataAccessBundle bundle, Clock clock) {
        final JFrame application = new AppBuilder(bundle, clock, AppBuilder.TORONTO_ZONE)
                .addAccountAndShellViews()
                .addCommunityAndCalendarViews()
                .addCourseMatchAndRatingViews()
                .addProfileAndRecommendView()
                .addAuthUseCases()
                .addCommunityAndCalendarUseCases()
                .addCourseMatchAndRatingUseCases()
                .addProfileAndRecommendUseCases()
                .addNotificationUseCases()
                .build();
        application.pack();
        application.setLocationRelativeTo(null);
        application.setVisible(true);
        return application;
    }
}
