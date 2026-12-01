package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.course_match.CourseMatchState;
import interface_adapter.course_match.CourseMatchViewModel;
import interface_adapter.course_match.EditScheduleController;
import interface_adapter.course_match.MatchCourseBuddiesController;
import interface_adapter.social.SocialController;

/**
 * Swing view for managing course schedules and finding study buddies.
 */
public final class CourseMatchView extends JPanel
        implements PropertyChangeListener {
    private static final String BLANK = " ";
    private static final int GAP = 8;
    private static final int SECTION_GAP = 12;
    private static final int PADDING = 16;
    private static final int TABLE_WIDTH = 800;
    private static final int SCHEDULE_HEIGHT = 120;

    private final CourseMatchViewModel viewModel;
    private final SessionViewModel sessionViewModel;

    private EditScheduleController editScheduleController;
    private MatchCourseBuddiesController matchCourseBuddiesController;

    private final JLabel statusLabel = new JLabel(BLANK);

    private final JTextField courseCodeField = new JTextField(10);
    private final JTextField lecField = new JTextField(GAP);
    private final JTextField tutField = new JTextField(GAP);

    private final JButton addButton = new JButton("Add / Update");
    private final JButton removeButton = new JButton("Remove Selected");
    private final CourseBuddiesPanel buddies = new CourseBuddiesPanel(this::findMatches);

    private final DefaultTableModel scheduleModel =
            createReadOnlyModel(
                    "Course Code", "Title", "LEC", "TUT");

    private final JTable scheduleTable = new JTable(scheduleModel);

    private final JPanel schedulePage = CampusStyle.panel(CampusStyle.PAPER, PADDING);
    private final JLabel scheduleStatus = new JLabel(BLANK);
    private final JLabel freeTimes = new JLabel(BLANK);
    private final JButton availability = new JButton("Edit free time");
    private final JButton editCourses = new JButton("Edit my courses");
    private final JButton returnToPeople = new JButton("Find course buddies");
    private SocialController social;
    private String activeUserId = "";

    public CourseMatchView(
            CourseMatchViewModel viewModel,
            SessionViewModel sessionViewModel) {

        this.viewModel = Objects.requireNonNull(viewModel);
        this.sessionViewModel =
                Objects.requireNonNull(sessionViewModel);

        setLayout(new BorderLayout(SECTION_GAP, SECTION_GAP));
        setBorder(BorderFactory.createEmptyBorder(
                PADDING, PADDING, PADDING, PADDING));

        final JPanel heading = CampusStyle.panel(CampusStyle.PAPER, 0);
        heading.add(CampusStyle.label("Find course buddies", CampusStyle.LARGE, true), BorderLayout.WEST);
        heading.add(AgendaCards.actions(editCourses), BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);
        add(buddies, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
        schedulePage.add(CampusStyle.label("Courses & free time", CampusStyle.LARGE, true), BorderLayout.NORTH);
        schedulePage.add(createSchedulePanel(), BorderLayout.CENTER);
        final JPanel footer = CampusStyle.panel(CampusStyle.WHITE, PADDING);
        footer.add(freeTimes, BorderLayout.NORTH);
        footer.add(AgendaCards.actions(availability, returnToPeople), BorderLayout.CENTER);
        footer.add(scheduleStatus, BorderLayout.SOUTH);
        schedulePage.add(footer, BorderLayout.SOUTH);
        availability.setEnabled(false);
        registerListeners();

        this.viewModel.addPropertyChangeListener(this);
        this.sessionViewModel.addPropertyChangeListener(this);
    }

    /**
     * Connects the shared course editor and course matches.
     * @param shell active application shell
     * @return the one schedule editor
     */
    public JPanel schedulePage(MainShellView shell) {
        editCourses.addActionListener(event -> shell.showTab(CampusRoute.COURSES.key()));
        returnToPeople.addActionListener(event -> shell.showTab(CampusRoute.PEOPLE.key()));
        return schedulePage;
    }

    /**
     * Enables editing private availability with the existing questionnaire.
     * @param controller authenticated matching profile controller
     */
    public void enableAvailability(SocialController controller) {
        social = controller;
        buddies.setOpenProfile(id -> PublicCardDialog.show(this, social, id));
        availability.setEnabled(true);
        availability.addActionListener(event -> QuestionnairePanel.editTimes(schedulePage, social, this::showTimes));
    }

    /** Refreshes the shared editor and private availability. */
    public void refreshSchedule() {
        refreshData();
        showTimes();
    }

    private void showTimes() {
        if (social != null) {
            try {
                final String times = social.mine().getAvailability().getTimes();
                freeTimes.setText(times.replace("\n", "   /   "));
                if (times.isBlank()) {
                    freeTimes.setText("No weekly free time saved.");
                }
            }
            catch (IllegalStateException ex) {
                freeTimes.setText("Could not load your free time.");
            }
        }
    }

    /** Runs matching with the existing section filter when returning from the editor. */
    public void refreshMatches() {
        refreshData();
        findMatches();
    }

    private JPanel createSchedulePanel() {
        final JPanel panel = new JPanel(new BorderLayout(GAP, GAP));

        panel.setBorder(BorderFactory.createTitledBorder(
                "My Course Schedule"));

        scheduleTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        scheduleTable.setPreferredScrollableViewportSize(
                new Dimension(TABLE_WIDTH, SCHEDULE_HEIGHT));

        panel.add(new JScrollPane(scheduleTable),
                BorderLayout.CENTER);

        final JPanel controls = new JPanel(
                new FlowLayout(FlowLayout.LEFT));

        controls.add(new JLabel("Course Code:"));
        controls.add(courseCodeField);

        controls.add(new JLabel("LEC:"));
        controls.add(lecField);

        controls.add(new JLabel("TUT:"));
        controls.add(tutField);

        controls.add(addButton);
        controls.add(removeButton);

        panel.add(controls, BorderLayout.SOUTH);

        return panel;
    }

    private void registerListeners() {
        addButton.addActionListener(event -> addCourse());

        removeButton.addActionListener(event -> removeCourse());

    }

    private void addCourse() {
        syncSession();

        if (!activeUserId.isBlank() && editScheduleController != null) {
            editScheduleController.addCourse(
                    activeUserId,
                    courseCodeField.getText(),
                    lecField.getText(),
                    tutField.getText());

            if (viewModel.getState().getErrorMessage().isBlank()) {
                invalidateMatches();
            }
        }
    }

    private void removeCourse() {
        syncSession();

        if (!activeUserId.isBlank() && editScheduleController != null) {
            final int selectedRow = scheduleTable.getSelectedRow();

            if (selectedRow == -1) {
                scheduleStatus.setText("Select a course to remove.");
            }
            else {
                final int modelRow =
                        scheduleTable.convertRowIndexToModel(selectedRow);

                final String courseCode =
                        (String) scheduleModel.getValueAt(modelRow, 0);

                editScheduleController.removeCourse(
                        activeUserId, courseCode);

                if (viewModel.getState().getErrorMessage().isBlank()) {
                    invalidateMatches();
                }
            }
        }
    }

    private void findMatches() {
        syncSession();

        if (!activeUserId.isBlank() && matchCourseBuddiesController != null) {
            final String filterMode = buddies.mode();

            matchCourseBuddiesController.execute(
                    activeUserId, filterMode);
        }
    }

    public String getViewName() {
        return viewModel.getViewName();
    }

    public void setEditScheduleController(
            EditScheduleController controller) {
        this.editScheduleController = controller;
    }

    public void setMatchCourseBuddiesController(
            MatchCourseBuddiesController controller) {
        this.matchCourseBuddiesController = controller;
    }

    /**
      * Reloads the current user's schedule when
      * the Course Match tab becomes active.
      */
    public void refreshData() {
        syncSession();

        if (!activeUserId.isBlank()
                && editScheduleController != null) {

            invalidateMatches();

            editScheduleController.loadSchedule(activeUserId);
        }
    }

    private void invalidateMatches() {
        viewModel.getState().setMatches(List.of());
        buddies.display(viewModel.getState());
    }

    private void syncSession() {
        final SessionState session = sessionViewModel.getState();

        final String currentUserId;
        if (session.isLoggedIn()) {
            currentUserId = session.getUserId();
        }
        else {
            currentUserId = "";
        }

        if (!currentUserId.equals(activeUserId)) {
            activeUserId = currentUserId;

            viewModel.setState(new CourseMatchState());

            courseCodeField.setText("");
            lecField.setText("");
            tutField.setText("");

            renderState();
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        final Runnable updateTask = () -> {
            if (event.getSource() == sessionViewModel) {
                syncSession();
            }
            else if (event.getSource() == viewModel) {
                renderState();
            }
        };

        if (SwingUtilities.isEventDispatchThread()) {
            updateTask.run();
        }
        else {
            SwingUtilities.invokeLater(updateTask);
        }
    }

    private void renderState() {
        final CourseMatchState state = viewModel.getState();

        scheduleModel.setRowCount(0);
        buddies.display(viewModel.getState());

        if (activeUserId.isBlank()) {
            statusLabel.setText("Signed out.");
        }
        else {
            for (CourseMatchState.EnrollmentRow row
                    : state.getEnrollments()) {

                scheduleModel.addRow(new Object[]{
                        row.getCourseCode(),
                        row.getCourseTitle(),
                        row.getLecSection(),
                        row.getTutSection(),
                });
            }

            if (!state.getErrorMessage().isBlank()) {
                statusLabel.setText(
                        "Error: " + state.getErrorMessage());
            }
            else {
                statusLabel.setText(state.getStatusMessage());
            }
        }
        scheduleStatus.setText(statusLabel.getText());
    }

    private static DefaultTableModel createReadOnlyModel(
            String... columns) {

        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
