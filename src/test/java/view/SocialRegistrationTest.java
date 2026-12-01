package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Objects;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import app.AppBuilder;
import app.SqliteDataAccessBundle;
import data_access.social.CardStore;

/** Runs registration through the actual Swing buttons and reopens the stored questionnaire. */
class SocialRegistrationTest {
    @Test
    void requiredQuestionsGateTheSignedInShell(@TempDir Path directory) throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final String file = directory.resolve("social.db").toString();
        final var bundle = new SqliteDataAccessBundle(file);
        final JFrame frame = onEdt(() -> {
            return new AppBuilder(bundle, Clock.systemUTC(), AppBuilder.TORONTO_ZONE)
                .addAccountAndShellViews().addCommunityAndCalendarViews().addProfileAndRecommendView()
                .addAuthUseCases().addCommunityAndCalendarUseCases().addProfileAndRecommendUseCases().build();
        });
        try {
            onEdt(() -> {
                register(frame);
                return null;
            });
            awaitControl(() -> {
                return !find(frame, JButton.class, item -> "Activities".equals(item.getText())).getParent().isVisible();
            });
            onEdt(() -> {
                answerQuestions(frame);
                return null;
            });
            awaitControl(() -> {
                final var today = find(frame, CampusAgendaView.class, item -> "today".equals(item.getViewName()));
                return !today.isLoading();
            });
            final var reopened = new SqliteDataAccessBundle(file);
            final String id = reopened.loginDataAccess().findByUsername("student").orElseThrow().getUserId();
            assertEquals("Private card", new CardStore(reopened.socialTransactions()).read(id).getVisibility());
        }
        finally {
            onEdt(() -> {
                frame.dispose();
                return null;
            });
        }
    }

    private static void register(JFrame frame) {
        final JTabbedPane tabs = find(frame, JTabbedPane.class, item -> item.indexOfTab("Sign Up") >= 0);
        tabs.setSelectedIndex(tabs.indexOfTab("Sign Up"));
        final Container form = (Container) tabs.getSelectedComponent();
        find(form, JTextField.class, item -> !(item instanceof JPasswordField)).setText("student");
        final JPasswordField password = find(form, JPasswordField.class, item -> true);
        password.setText("university");
        find(form, JPasswordField.class, item -> item != password).setText("university");
        find(form, JButton.class, item -> "Create Account".equals(item.getText())).doClick();
    }

    private static void answerQuestions(JFrame frame) {
        final var panel = find(frame, QuestionnairePanel.class, item -> true);
        final JButton save = find(panel, JButton.class, item -> "Save matching profile".equals(item.getText()));
        save.doClick();
        final var navigation = find(frame, JButton.class, item -> "Activities".equals(item.getText())).getParent();
        assertFalse(navigation.isVisible());
        for (String answer : List.of("Study together", "study", "One on one")) {
            find(panel, JCheckBox.class, box -> answer.equals(box.getText())).doClick();
        }
        find(panel, JComboBox.class, box -> true).setSelectedItem("Private card");
        save.doClick();
        assertTrue(navigation.isVisible());
    }

    @Test
    void importedGalleryOwnsTheImageAfterOriginalIsRemoved(@TempDir Path folder) throws Exception {
        final Path original = folder.resolve("portrait.jpg");
        try (var stream = getClass().getResourceAsStream("/demo-profiles/camera.jpg")) {
            Files.copy(Objects.requireNonNull(stream), original);
        }
        final String copied = ProfilePhotos.importFile(original.toFile());
        Files.delete(original);
        assertTrue(ProfilePhotos.icon(copied, 60).getIconWidth() > 0);
        Files.writeString(original, "not an image");
        assertThrows(IOException.class, () -> ProfilePhotos.importFile(original.toFile()));
    }
}
