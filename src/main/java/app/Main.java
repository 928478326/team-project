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
     * @param args optional runtime flags ({@code --sqlite}, {@code --demo} or {@code --seed-demo})
     */
    public static void main(String[] args) {
        final Clock clock = Clock.systemUTC();
        final DataAccessBundle bundle = openCampus(Arrays.asList(args), DEFAULT_SQLITE_PATH, clock);
        SwingUtilities.invokeLater(() -> showApplication(bundle, clock));
    }

    static DataAccessBundle openCampus(List<String> options, String path, Clock clock) {
        final DataAccessBundle bundle;
        if (options.contains("--seed-demo")) {
            bundle = SqliteDataAccessBundle.withSampleAccounts(path);
        }
        else if (options.contains("--demo") && !options.contains("--sqlite")) {
            bundle = new InMemoryDataAccessBundle(clock);
        }
        else {
            bundle = new SqliteDataAccessBundle(path);
        }
        return bundle;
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
