package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import interface_adapter.SessionViewModel;
import interface_adapter.recommendation.EditProfileController;
import interface_adapter.recommendation.RecommendBuddiesController;
import interface_adapter.recommendation.RecommendationState;
import interface_adapter.recommendation.RecommendationViewModel;
import interface_adapter.social.SocialController;

/** Signed-in profile editor with an owner-only settings section and a saved match card preview. */
public final class ProfileAndRecommendView extends JPanel implements PropertyChangeListener {
    private static final String RETRY_LOAD = "Retry load";
    private static final Color ERROR = CampusStyle.ERROR;
    private static final double EDITOR_WEIGHT = 0.62;
    private final RecommendationViewModel viewModel;
    private final SessionViewModel sessionViewModel;
    private final ProfileEditorPanel editor = new ProfileEditorPanel();
    private final ProfilePreviewPanel preview = new ProfilePreviewPanel();
    private final JButton save = new JButton("Save Profile");
    private final JButton matching = new JButton("Edit matching profile");
    private final JButton retry = new JButton(RETRY_LOAD);
    private final JLabel feedback = new JLabel(" ");
    private final Set<String> busyOwners = new HashSet<>();
    private EditProfileController editProfileController;
    private RecommendBuddiesController recommendBuddiesController;
    private String owner = "";
    private boolean loaded;

    public ProfileAndRecommendView(RecommendationViewModel viewModel, SessionViewModel sessionViewModel) {
        super(new BorderLayout(0, CampusStyle.SPACE));
        this.viewModel = Objects.requireNonNull(viewModel);
        this.sessionViewModel = Objects.requireNonNull(sessionViewModel);
        viewModel.addPropertyChangeListener(this);
        sessionViewModel.addPropertyChangeListener(this);
        setBackground(ProfileLayout.CANVAS);
        setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAGE_TOP, CampusStyle.PAGE, CampusStyle.SECTION,
                CampusStyle.PAGE));
        final JPanel heading = new JPanel(new Stack(4));
        heading.setOpaque(false);
        heading.add(CampusStyle.label("My profile", CampusStyle.LARGE, true));
        heading.add(CampusStyle.caption("Choose what classmates see, and keep the private details private."));
        add(heading, BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        add(buildActions(), BorderLayout.SOUTH);
        clearProfile();
    }

    private JScrollPane buildBody() {
        final JPanel columns = new JPanel(new Split(EDITOR_WEIGHT, ProfileLayout.PAD - 4));
        columns.setOpaque(false);
        columns.add(editor);
        columns.add(preview);
        final JPanel top = new JPanel(new BorderLayout());
        top.setBackground(ProfileLayout.CANVAS);
        top.add(columns, BorderLayout.NORTH);
        return CampusStyle.scroll(top, ProfileLayout.CANVAS);
    }

    private JPanel buildActions() {
        final JPanel actions = new JPanel(new BorderLayout(ProfileLayout.GAP, 0));
        actions.setOpaque(false);
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, CampusStyle.GAP - 2, 0));
        buttons.setOpaque(false);
        buttons.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 2 - CampusStyle.GAP));
        retry.addActionListener(event -> reloadProfile());
        save.addActionListener(event -> saveProfile());
        CampusStyle.select(save, true);
        CampusStyle.select(retry, false);
        CampusStyle.select(matching, false);
        matching.setIcon(new CampusIcon(CampusIcon.Shape.EDIT, CampusStyle.BODY));
        matching.setVisible(false);
        buttons.add(matching);
        buttons.add(retry);
        buttons.add(save);
        feedback.putClientProperty("html.disable", true);
        feedback.setFont(CampusStyle.medium(CampusStyle.SMALL));
        actions.add(feedback, BorderLayout.CENTER);
        actions.add(buttons, BorderLayout.EAST);
        return actions;
    }

    public String getViewName() {
        return viewModel.getViewName();
    }

    /**
     * Opens the matching questionnaire from the profile actions.
     * @param social signed-in profile controller
     */
    public void enableMatchingProfile(SocialController social) {
        matching.setVisible(true);
        matching.addActionListener(event -> {
            QuestionnairePanel.edit(this, social, form -> {
                final RecommendationState state = viewModel.getState();
                editor.applyMatchingChanges(state, form.getBio(), form.getInterests());
                preview.populate(state);
            });
        });
    }

    public void setEditProfileController(EditProfileController controller) {
        editProfileController = controller;
    }

    public void setRecommendBuddiesController(RecommendBuddiesController controller) {
        recommendBuddiesController = controller;
    }

    /** Loads the active account on tab entry and keeps unsaved edits when switching between tabs. */
    public void refreshData() {
        syncOwner();
        if (!loaded) {
            reloadProfile();
        }
    }

    private void reloadProfile() {
        syncOwner();
        if (!owner.isEmpty() && !busyOwners.contains(owner) && editProfileController != null) {
            final String requestedOwner = owner;
            final EditProfileController controller = editProfileController;
            runProfileTask(() -> controller.loadProfile(requestedOwner), false);
        }
    }

    private void syncOwner() {
        final String current = sessionViewModel.getState().getUserId();
        if (!owner.equals(current)) {
            owner = current;
            clearProfile();
        }
    }

    private void clearProfile() {
        loaded = false;
        editor.clear();
        preview.clear();
        retry.setVisible(false);
        message(" ", false);
        updateControls();
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        if (SwingUtilities.isEventDispatchThread()) {
            applyEvent(event);
        }
        else {
            SwingUtilities.invokeLater(() -> applyEvent(event));
        }
    }

    private void applyEvent(PropertyChangeEvent event) {
        syncOwner();
        if (event.getSource() == viewModel && !owner.isEmpty() && event.getNewValue() == viewModel.getState()) {
            final RecommendationState state = viewModel.getState();
            if (!state.getErrorMessage().isEmpty()) {
                message(state.getErrorMessage(), true);
                retry.setText(RETRY_LOAD);
                if (loaded) {
                    retry.setText("Discard edits and reload");
                }
                retry.setVisible(true);
            }
            else if (!state.getDisplayName().isEmpty()) {
                editor.populate(state);
                preview.populate(state);
                loaded = true;
                retry.setVisible(false);
                message(state.getStatusMessage(), false);
            }
            updateControls();
        }
    }

    private void updateControls() {
        final boolean editable = loaded && !busyOwners.contains(owner);
        editor.allowEditing(editable);
        save.setEnabled(editable);
        matching.setEnabled(editable);
        retry.setEnabled(!owner.isEmpty() && !busyOwners.contains(owner));
    }

    private void message(String text, boolean error) {
        feedback.setText(text);
        if (error) {
            feedback.setForeground(ERROR);
        }
        else {
            feedback.setForeground(ProfileLayout.TEAL);
        }
    }

    private void saveProfile() {
        runProfileTask(editor.captureSave(editProfileController, owner, viewModel.getState()), true);
    }

    private void runProfileTask(Runnable operation, boolean saving) {
        final String submittedOwner = owner;
        busyOwners.add(submittedOwner);
        updateControls();
        if (saving) {
            message("Saving profile...", false);
        }
        else {
            message("Loading profile...", false);
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                operation.run();
                return null;
            }

            @Override
            protected void done() {
                busyOwners.remove(submittedOwner);
                if (submittedOwner.equals(owner)) {
                    try {
                        get();
                        if (saving && !loaded) {
                            refreshData();
                        }
                    }
                    catch (ExecutionException ex) {
                        message("Could not access the profile. Please try again.", true);
                        retry.setVisible(true);
                    }
                    catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        message("Profile request interrupted. Please try again.", true);
                        retry.setVisible(true);
                    }
                    updateControls();
                }
            }
        }.execute();
    }
}
