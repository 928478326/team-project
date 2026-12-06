package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import app.SqliteDataAccessBundle;
import data_access.social.CardStore;
import entity.CommonUserFactory;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.recommendation.EditProfileController;
import interface_adapter.recommendation.EditProfilePresenter;
import interface_adapter.recommendation.RecommendationViewModel;
import interface_adapter.social.SocialController;
import use_case.edit_profile.EditProfileInteractor;
import use_case.social_profile.ProfileForm;
import use_case.social_profile.ProfileInteractor;

/** Checks saves from two questionnaire windows and from two editors in one session. */
class MatchingProfileEditsTest {
    private static final String ID = "student";
    private static final String SAVE = "Save matching profile";
    private static final String PROFILE_SAVE = "Save Profile";
    private static final String BIO = "New matching bio";

    @Test
    void olderQuestionnaireCannotRestoreMatchingAfterOptOut(@TempDir Path directory) throws Exception {
        final String path = directory.resolve("profiles.db").toString();
        final var first = account(path);
        final var second = new SqliteDataAccessBundle(path);
        final var otherSession = social(second);
        final AtomicBoolean accepted = new AtomicBoolean();
        final var stale = onEdt(() -> new QuestionnairePanel(social(first), form -> accepted.set(true)));
        onEdt(() -> {
            final var current = new QuestionnairePanel(otherSession, form -> { });
            find(current, JComboBox.class, box -> true).setSelectedItem(ProfileForm.PRIVATE);
            button(current, SAVE).doClick();
            return null;
        });
        assertEquals(ProfileForm.PRIVATE, otherSession.mine().getVisibility());
        onEdt(() -> {
            find(stale, JTextField.class, field -> true).setText("Library");
            button(stale, SAVE).doClick();
            assertEquals(ProfileForm.PRIVATE, otherSession.mine().getVisibility());
            assertEquals("", otherSession.mine().getPlace());
            assertFalse(accepted.get());
            assertTrue(find(stale, JLabel.class, label -> label.getText().contains("changed")).isVisible());
            return null;
        });
        onEdt(() -> {
            button(stale, "Reload saved answers").doClick();
            find(stale, JTextField.class, field -> true).setText("Library");
            button(stale, SAVE).doClick();
            assertTrue(accepted.get());
            return null;
        });
        final var reopened = social(new SqliteDataAccessBundle(path)).mine();
        assertEquals(ProfileForm.PRIVATE, reopened.getVisibility());
        assertEquals("Library", reopened.getPlace());
    }

    @Test
    void matchingBioThenDisplayNameBothSaveWithTheContactDraft(@TempDir Path directory) throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final var bundle = account(directory.resolve("profile.db").toString());
        final JFrame frame = onEdt(() -> openProfile(bundle));
        try {
            awaitControl(() -> button(frame, PROFILE_SAVE).isEnabled());
            onEdt(() -> {
                namedField(frame, "Contact Info").setText("keep this draft");
                SwingUtilities.invokeLater(() -> button(frame, "Edit matching profile").doClick());
                return null;
            });
            awaitControl(() -> matchingWindow(frame) != null);
            onEdt(() -> {
                final QuestionnairePanel dialog = matchingWindow(frame);
                find(dialog, JTextArea.class, area -> area.getRows() == 2).setText(BIO);
                button(dialog, SAVE).doClick();
                return null;
            });
            awaitControl(() -> matchingWindow(frame) == null);
            onEdt(() -> {
                assertEquals("keep this draft", namedField(frame, "Contact Info").getText());
                namedField(frame, "Display Name").setText("New name");
                button(frame, PROFILE_SAVE).doClick();
                return null;
            });
            awaitControl(() -> button(frame, PROFILE_SAVE).isEnabled());
            final var saved = bundle.editProfileDataAccess().findUserById(ID).orElseThrow();
            assertEquals("New name", saved.getDisplayName());
            assertEquals("keep this draft", saved.getContactInfo());
            assertEquals(BIO, saved.getBio());
        }
        finally {
            onEdt(() -> {
                frame.dispose();
                return null;
            });
        }
    }

    private static JFrame openProfile(SqliteDataAccessBundle bundle) {
        final var session = new SessionViewModel();
        final var model = new RecommendationViewModel();
        final var view = new ProfileAndRecommendView(model, session);
        final var presenter = new EditProfilePresenter(model, session, SwingUtilities::invokeLater);
        view.setEditProfileController(new EditProfileController(
                new EditProfileInteractor(bundle.editProfileDataAccess(), presenter)));
        view.enableMatchingProfile(social(bundle));
        session.setState(SessionState.loggedIn(ID, ID, ID));
        session.firePropertyChanged();
        final var frame = new JFrame();
        final var shell = new MainShellView(session);
        shell.addFeatureTab(CampusRoute.PROFILE.key(), "Profile", view, view::refreshData);
        shell.showTab(CampusRoute.PROFILE.key());
        frame.setContentPane(shell);
        frame.pack();
        frame.setVisible(true);
        view.refreshData();
        return frame;
    }

    private static SqliteDataAccessBundle account(String path) throws Exception {
        final var bundle = new SqliteDataAccessBundle(path);
        assertTrue(bundle.signupDataAccess().saveUser(new CommonUserFactory().create(ID, ID, "hash")));
        onEdt(() -> {
            final var form = new QuestionnairePanel(social(bundle), saved -> { });
            for (String choice : List.of("Study together", "study", "One on one")) {
                find(form, JCheckBox.class, item -> choice.equals(item.getText())).setSelected(true);
            }
            find(form, JComboBox.class, box -> true).setSelectedItem(ProfileForm.MATCH);
            button(form, SAVE).doClick();
            return null;
        });
        return bundle;
    }

    private static SocialController social(SqliteDataAccessBundle bundle) {
        return new SocialController(() -> ID, new ProfileInteractor(new CardStore(bundle.socialTransactions())),
                null, null, null);
    }

    private static QuestionnairePanel matchingWindow(JFrame frame) {
        return SwingTestSupport.search(frame, QuestionnairePanel.class, Component::isShowing);
    }

    private static JTextField namedField(Container parent, String label) {
        return (JTextField) find(parent, JLabel.class, item -> label.equals(item.getText())).getLabelFor();
    }

    private static JButton button(Container parent, String title) {
        return find(parent, JButton.class, item -> title.equals(item.getText()));
    }
}
