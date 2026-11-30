package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.nio.file.Path;

import javax.swing.AbstractButton;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import app.SqliteDataAccessBundle;
import entity.CommonUserFactory;
import entity.User;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.recommendation.EditProfileController;
import interface_adapter.recommendation.EditProfilePresenter;
import interface_adapter.recommendation.RecommendationViewModel;
import use_case.edit_profile.EditProfileInteractor;

/** Checks the form's optimistic save against independent SQLite sessions. */
class ProfileEditorSqliteTest {
    private static final String SAVE = "Save Profile";
    private final SessionViewModel session = new SessionViewModel();
    private final RecommendationViewModel model = new RecommendationViewModel();
    private ProfileAndRecommendView view;

    @Test
    void staleSwingDraftPreservesContactOptOutInSqlite(@TempDir Path directory) throws Exception {
        final String path = directory.resolve("profiles.db").toString();
        final SqliteDataAccessBundle first = new SqliteDataAccessBundle(path);
        final SqliteDataAccessBundle second = new SqliteDataAccessBundle(path);
        final User student = new CommonUserFactory().create("Rowan", "rowan", "hash");
        assertTrue(first.signupDataAccess().saveUser(student));
        onEdt(() -> {
            view = new ProfileAndRecommendView(model, session);
            final EditProfilePresenter presenter = new EditProfilePresenter(model, session, SwingUtilities::invokeLater);
            view.setEditProfileController(new EditProfileController(
                    new EditProfileInteractor(first.editProfileDataAccess(), presenter)));
            session.setState(SessionState.loggedIn("Rowan", "rowan", "rowan"));
            session.firePropertyChanged();
            view.refreshData();
            return null;
        });
        awaitControl(() -> button(SAVE).isEnabled());
        final User current = second.editProfileDataAccess().findUserById("Rowan").orElseThrow();
        second.editProfileDataAccess().updateUserProfile(
                current.withPrivateProfile(current.getPrivateProfile().withUserInput("", false)));
        onEdt(() -> {
            find(view, JTextArea.class, area -> "Bio".equals(area.getAccessibleContext().getAccessibleName()))
                    .setText("Stale bio edit");
            button(SAVE).doClick();
            return null;
        });
        awaitControl(() -> button(SAVE).isEnabled());
        final User saved = second.editProfileDataAccess().findUserById("Rowan").orElseThrow();
        assertFalse(saved.getPrivateProfile().isShareContactInfo());
        assertEquals("", saved.getBio());
        onEdt(() -> {
            assertTrue(button("Discard edits and reload").isVisible());
            button("Discard edits and reload").doClick();
            return null;
        });
        awaitControl(() -> button(SAVE).isEnabled());
        assertFalse(onEdt(() -> button("Share my contact info on match cards").isSelected()));
    }

    private AbstractButton button(String caption) {
        return find(view, AbstractButton.class, item -> caption.equals(item.getText()));
    }
}
