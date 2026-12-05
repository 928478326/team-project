package app;

import java.time.Clock;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * Application entry point assembling CampusBuddy via {@link AppBuilder}.
 *
 * <p>Supported optional CLI flags for independent parallel development:
 * <ul>
 *   <li>Normal launch and {@code --sqlite} use the persistent campus database.</li>
 *   <li>{@code --demo} starts a temporary seeded campus.</li>
 *   <li>{@code --dev-user=<username>} — in memory only, sign in immediately as a seeded demo user
 *       (e.g., {@code --dev-user=henry}, {@code james}, {@code herry}, {@code gracie}) so Tracks
 *       B/C/D can preview their Swing tabs before Login/Signup is implemented</li>
 * </ul>
 */
public final class Main {

    public static final String DEFAULT_SQLITE_PATH = "data/campusbuddy.db";

    private Main() {
    }

    /**
     * Launches the CampusBuddy desktop UI on the Swing Event Dispatch Thread.
     *
     * @param args optional runtime flags ({@code --sqlite}, {@code --dev-user=...})
     */
    public static void main(String[] args) {
        boolean explicitSqlite = false;
        boolean demo = false;
        String devUser = null;
        for (String arg : args) {
            if ("--sqlite".equals(arg)) {
                explicitSqlite = true;
            }
            else if ("--demo".equals(arg)) {
                demo = true;
            }
            else if (arg.startsWith("--dev-user=")) {
                devUser = arg.substring("--dev-user=".length());
            }
        }

        final Clock clock = Clock.systemUTC();
        final DataAccessBundle bundle;
        final String preAuthUser;
        if (explicitSqlite || !demo && devUser == null) {
            bundle = new SqliteDataAccessBundle(DEFAULT_SQLITE_PATH);
            preAuthUser = null;
        }
        else {
            bundle = new InMemoryDataAccessBundle(clock);
            preAuthUser = devUser;
        }
        SwingUtilities.invokeLater(() -> showApplication(bundle, preAuthUser, clock));
    }

    private static void showApplication(DataAccessBundle bundle, String preAuthUser, Clock clock) {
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
                .preAuthenticateDevUser(preAuthUser)
                .build();
        application.pack();
        application.setLocationRelativeTo(null);
        application.setVisible(true);
    }
}
