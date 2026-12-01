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

/** Exercises the signed-in reminder, survey controls and restart against the same SQLite file. */
class MeetupSurveySqliteTest {
    private static final String AUTHOR = "gracie";
    private static final String BUDDY = "henry";
    private static final String OTHER = "Quiet venues";
    private static final String FOCUS = "Matching focus";
    private static final String ATTENDANCE = "Attendance";
    private JFrame frame;

    @Test
    void completesRemindedSurveyAndRecoversAnswersAfterRestart(@TempDir Path directory) throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final String file = directory.resolve("meetup.db").toString();
        final SqliteDataAccessBundle data = new SqliteDataAccessBundle(file);
        seed(data);
        try {
            launch(data);
            awaitControl(() -> reminder().isShowing());
            onEdt(() -> {
                reminder().doClick();
                return null;
            });
            awaitControl(() -> combo(ATTENDANCE).isShowing() && combo(ATTENDANCE).isEnabled());
            onEdt(() -> {
                enterSurvey();
                return null;
            });
            awaitControl(() -> {
                return !reminder().isVisible() && !save().isEnabled()
                        && data.recommendBuddiesDataAccess().findAllRatings().size() == 1;
            });
            close();
            launch(new SqliteDataAccessBundle(file));
            onEdt(() -> {
                find(frame, JButton.class, item -> "Ratings".equals(item.getText())).doClick();
                return null;
            });
            awaitControl(() -> OTHER.equals(other().getText()) && combo(ATTENDANCE).isEnabled());
            onEdt(() -> {
                assertFalse(reminder().isVisible());
                assertEquals("Not sure", combo("Meet again").getSelectedItem().toString());
                select(ATTENDANCE, "We did not meet");
                save().doClick();
                return null;
            });
            awaitControl(() -> {
                return data.recommendBuddiesDataAccess().findAllRatings().isEmpty()
                        && !save().isEnabled() && combo(ATTENDANCE).isEnabled();
            });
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
        assertEquals(-1, combo(ATTENDANCE).getSelectedIndex());
        select(ATTENDANCE, "We met");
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

    private JButton reminder() {
        return find(frame, JButton.class, button -> "Meetup feedback reminder".equals(button.getName()));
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
