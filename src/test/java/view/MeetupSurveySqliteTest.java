package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JTextField;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import app.AppBuilder;
import app.SqliteDataAccessBundle;
import entity.CommonUserFactory;
import entity.Event;

/** Exercises the finish action, survey controls and restart against the same SQLite file. */
class MeetupSurveySqliteTest {
    private static final String AUTHOR = "gracie";
    private static final String BUDDY = "henry";
    private static final String OTHER = "Quiet venues";
    private static final String FOCUS = "Matching focus";
    private JFrame frame;

    @Test
    void finishesSelectedMeetupAndRecoversAnswersAfterRestart(@TempDir Path directory) throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final String file = directory.resolve("meetup.db").toString();
        final SqliteDataAccessBundle data = new SqliteDataAccessBundle(file);
        seed(data);
        try {
            launch(data);
            openRatings();
            awaitControl(() -> finish().isShowing() && finish().isEnabled());
            onEdt(() -> {
                enterSurvey();
                return null;
            });
            awaitControl(() -> {
                return !finish().isVisible() && !save().isEnabled()
                        && data.recommendBuddiesDataAccess().findAllRatings().size() == 1;
            });
            close();
            launch(new SqliteDataAccessBundle(file));
            openRatings();
            awaitControl(() -> OTHER.equals(other().getText()) && combo(FOCUS).isEnabled());
            onEdt(() -> {
                assertFalse(finish().isVisible());
                assertEquals("Not sure", combo("Meet again").getSelectedItem().toString());
                select("Recommendation score", "4");
                save().doClick();
                return null;
            });
            awaitControl(() -> data.recommendBuddiesDataAccess().findAllRatings().get(0).getScore() == 4);
            assertTrue(data.viewRateableBuddiesDataAccess().findRateableBuddies(AUTHOR, Instant.now())
                    .get(0).isAnswered());
            assertFalse(data.viewRateableBuddiesDataAccess().findRateableBuddies(BUDDY, Instant.now())
                    .get(0).isAnswered());
        }
        finally {
            close();
        }
    }

    private void enterSurvey() {
        assertFalse(combo(FOCUS).isShowing());
        finish().doClick();
        assertTrue(combo(FOCUS).isShowing());
        select("Recommendation score", "5");
        select(FOCUS, "Other");
        other().setText(OTHER);
        select("Meet again", "Not sure");
        assertTrue(save().isEnabled());
        save().doClick();
    }

    private void seed(SqliteDataAccessBundle data) {
        for (String user : List.of(AUTHOR, BUDDY)) {
            assertTrue(data.signupDataAccess().saveUser(new CommonUserFactory().create(user, user, "demo-hash")));
        }
        final Instant start = Instant.EPOCH;
        final Event meetup = new Event("study-1", "study", AUTHOR, "Study meetup", "", 2, start);
        data.createEventDataAccess().saveEvent(meetup);
        for (String user : List.of(AUTHOR, BUDDY)) {
            data.joinEventDataAccess().joinAtomically(user, meetup.getEventId(), start.minusSeconds(1));
        }
    }

    private void launch(SqliteDataAccessBundle data) throws Exception {
        frame = onEdt(() -> {
            final JFrame window = new AppBuilder(data, Clock.systemUTC(), AppBuilder.TORONTO_ZONE)
                    .addAccountAndShellViews().addCourseMatchAndRatingViews()
                    .addAuthUseCases().addCourseMatchAndRatingUseCases().preAuthenticateDevUser(AUTHOR).build();
            window.pack();
            window.setVisible(true);
            return window;
        });
    }

    private void openRatings() throws Exception {
        onEdt(() -> {
            find(frame, MainShellView.class, shell -> true).showTab(CampusRoute.RATINGS.key());
            return null;
        });
    }

    private JButton finish() {
        return find(frame, JButton.class, button -> "Finish meetup".equals(button.getText()));
    }

    private JButton save() {
        return find(frame, JButton.class, button -> "Save feedback".equals(button.getText()));
    }

    private JTextField other() {
        return find(frame, JTextField.class, field -> "Other focus".equals(field.getName()));
    }

    private JComboBox<?> combo(String name) {
        return find(frame, JComboBox.class, choice -> name.equals(choice.getName()));
    }

    private void select(String name, String value) {
        final JComboBox<?> choice = combo(name);
        int index = 0;
        while (index < choice.getItemCount() && !value.equals(choice.getItemAt(index).toString())) {
            index++;
        }
        assertTrue(index < choice.getItemCount(), "Missing choice " + value);
        choice.setSelectedIndex(index);
    }

    private void close() throws Exception {
        if (frame != null) {
            onEdt(() -> {
                frame.dispose();
                frame = null;
                return null;
            });
        }
    }
}
