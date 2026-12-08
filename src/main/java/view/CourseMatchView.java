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
    private static final String PLACEHOLDER = "JTextField.placeholderText";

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

    private final JTable scheduleTable = styled(new JTable(scheduleModel));

    private final JPanel schedulePage = CampusStyle.panel(CampusStyle.PAPER, PADDING);
    private final JLabel scheduleStatus = new JLabel(BLANK);
    private final JLabel freeTimes = new JLabel(BLANK);
    private final JButton availability = new JButton("Edit free time");
    private SocialController social;
    private String activeUserId = "";

    public CourseMatchView(
            CourseMatchViewModel viewModel,
            SessionViewModel sessionViewModel) {

        this.viewModel = Objects.requireNonNull(viewModel);
        this.sessionViewModel =
                Objects.requireNonNull(sessionViewModel);

        setLayout(new BorderLayout(SECTION_GAP, PADDING));
        setBackground(CampusStyle.PAPER);
        setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAGE_TOP, CampusStyle.PAGE, SECTION_GAP,
                CampusStyle.PAGE));

        add(heading("Find course buddies", "Classmates who share your lectures and tutorials."),
                BorderLayout.NORTH);
        add(buddies, BorderLayout.CENTER);
        statusLabel.setFont(CampusStyle.medium(CampusStyle.SMALL));
        statusLabel.setForeground(CampusStyle.MUTED);
        scheduleStatus.setFont(CampusStyle.medium(CampusStyle.SMALL));
        scheduleStatus.setForeground(CampusStyle.MUTED);
        add(statusLabel, BorderLayout.SOUTH);
        schedulePage.setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAGE_TOP, CampusStyle.PAGE,
                CampusStyle.PAD, CampusStyle.PAGE));
        ((BorderLayout) schedulePage.getLayout()).setVgap(PADDING);
        schedulePage.add(heading("Courses & free time", "Keep your timetable current so matches stay accurate."),
                BorderLayout.NORTH);
        schedulePage.add(createSchedulePanel(), BorderLayout.CENTER);
        schedulePage.add(freeTimeCard(), BorderLayout.SOUTH);
        availability.setEnabled(false);
        registerListeners();

        this.viewModel.addPropertyChangeListener(this);
        this.sessionViewModel.addPropertyChangeListener(this);
    }

    private JPanel freeTimeCard() {
        final JPanel footer = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        final JPanel free = new JPanel(new Stack(GAP - 2));
        free.setOpaque(false);
        free.add(CampusStyle.label("Weekly free time", CampusStyle.TITLE - 1, true));
        freeTimes.setForeground(CampusStyle.MUTED);
        free.add(freeTimes);
        footer.add(free, BorderLayout.CENTER);
        CampusStyle.select(availability, false);
        availability.setIcon(new CampusIcon(CampusIcon.Shape.CLOCK, CampusStyle.BODY));
        final JPanel edit = new JPanel(new java.awt.GridBagLayout());
        edit.setOpaque(false);
        edit.add(availability);
        footer.add(edit, BorderLayout.EAST);
        footer.add(scheduleStatus, BorderLayout.SOUTH);
        return footer;
    }

    private static JPanel heading(String title, String hint) {
        final JPanel heading = new JPanel(new Stack(2));
        heading.setOpaque(false);
        heading.add(CampusStyle.label(title, CampusStyle.LARGE, true));
        heading.add(CampusStyle.caption(hint));
        return heading;
    }

    public JPanel getSchedulePage() {
        return schedulePage;
    }

    /**
     * Enables editing private availability with the existing questionnaire.
     * @param controller authenticated matching profile controller
     */
    public void enableAvailability(SocialController controller) {
        social = controller;
        buddies.setOpenProfile(id -> PublicProfilePage.open(this, social, id, "Back to course buddies"));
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
                final String times = social.mine().getTimes();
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
        final JPanel panel = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD);
        ((BorderLayout) panel.getLayout()).setVgap(SECTION_GAP + 2);
        panel.add(CampusStyle.label("My Course Schedule", CampusStyle.TITLE - 1, true), BorderLayout.NORTH);

        scheduleTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        scheduleTable.setPreferredScrollableViewportSize(
                new Dimension(TABLE_WIDTH, SCHEDULE_HEIGHT));

        panel.add(new JScrollPane(scheduleTable),
                BorderLayout.CENTER);

        final JPanel controls = new JPanel(
                new FlowLayout(FlowLayout.LEFT, GAP, 0));
        controls.setOpaque(false);
        controls.setBorder(BorderFactory.createEmptyBorder(0, -GAP, 0, 0));

        controls.add(fieldLabel("Course Code:"));
        courseCodeField.putClientProperty(PLACEHOLDER, "CSC207");
        controls.add(courseCodeField);

        controls.add(fieldLabel("LEC:"));
        lecField.putClientProperty(PLACEHOLDER, "LEC0101");
        controls.add(lecField);

        controls.add(fieldLabel("TUT:"));
        tutField.putClientProperty(PLACEHOLDER, "TUT0101");
        controls.add(tutField);

        CampusStyle.select(addButton, true);
        CampusStyle.select(removeButton, false);
        controls.add(addButton);
        controls.add(removeButton);

        panel.add(controls, BorderLayout.SOUTH);

        return panel;
    }

    private static JLabel fieldLabel(String text) {
        final JLabel label = new JLabel(text);
        label.setFont(CampusStyle.medium(CampusStyle.SMALL));
        label.setForeground(CampusStyle.MUTED);
        label.setBorder(BorderFactory.createEmptyBorder(0, GAP / 2, 0, 0));
        return label;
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

    private static JTable styled(JTable table) {
        CampusStyle.table(table);
        return table;
    }
}
