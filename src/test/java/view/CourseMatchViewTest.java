package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import data_access.gateway.LocalUoftCourseCatalogGateway;
import data_access.in_memory.InMemoryCampusBuddyStore;
import data_access.in_memory.InMemoryScheduleDataAccess;
import entity.CourseEnrollment;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.course_match.CourseMatchState;
import interface_adapter.course_match.CourseMatchViewModel;
import interface_adapter.course_match.EditScheduleController;
import interface_adapter.course_match.EditSchedulePresenter;
import use_case.edit_schedule.EditScheduleInteractor;

class CourseMatchViewTest {

    private CourseMatchViewModel viewModel;
    private CourseMatchView view;
    private CourseMatchState.MatchRow match;

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "Rejected edit, '', '', '', LEC0101, 1, true",
        "Successful edit, CSC207H1F, LEC0201, TUT0301, LEC0201, 0, false"
    })
    void testMatchInvalidation(
        String scenario,
        String courseCode,
        String lecSection,
        String tutSection,
        String expectedLecture,
        int expectedMatchCount,
        boolean expectedError) throws Exception {

        SwingUtilities.invokeAndWait(() -> {
            setUpView();
            submitEdit(courseCode, lecSection, tutSection);
            verifyResults(expectedLecture,
                expectedMatchCount, expectedError);
        });
    }

    private void setUpView() {
        final InMemoryCampusBuddyStore store =
            new InMemoryCampusBuddyStore();

        store.putEnrollment(new CourseEnrollment(
            "u-test", "CSC207H1F", "LEC0101", "TUT0201"));

        viewModel = new CourseMatchViewModel();

        final SessionViewModel sessionViewModel =
            new SessionViewModel();

        sessionViewModel.setState(
            SessionState.loggedIn(
                "u-test", "test", "Test User"));

        view = new CourseMatchView(
            viewModel, sessionViewModel);

        final EditScheduleInteractor interactor =
            new EditScheduleInteractor(
                new InMemoryScheduleDataAccess(store),
                new LocalUoftCourseCatalogGateway(),
                new EditSchedulePresenter(viewModel));

        view.setEditScheduleController(
            new EditScheduleController(interactor));

        view.refreshData();

        match = new CourseMatchState.MatchRow(
            "u-buddy",
            "Test Buddy",
            "Study Focus",
            "test-contact",
            60,
            List.of("CSC207H1F"));

        viewModel.getState().setMatches(List.of(match));
        viewModel.firePropertyChanged();

        assertEquals(1, findMatchTable().getRowCount());
    }

    private void submitEdit(
        String courseCode,
        String lecSection,
        String tutSection) {

        final List<JTextField> fields =
            findComponents(view, JTextField.class);

        assertEquals(3, fields.size());

        fields.get(0).setText(courseCode);
        fields.get(1).setText(lecSection);
        fields.get(2).setText(tutSection);

        findAddButton().doClick(0);
    }

    private void verifyResults(
        String expectedLecture,
        int expectedMatchCount,
        boolean expectedError) {

        final CourseMatchState state = viewModel.getState();
        final JTable matchTable = findMatchTable();

        assertEquals(expectedError,
            !state.getErrorMessage().isBlank());

        assertEquals(1, state.getEnrollments().size());

        assertEquals(expectedLecture,
            state.getEnrollments().get(0).getLecSection());

        if (expectedMatchCount == 0) {
            assertEquals(List.of(), state.getMatches());
        }
        else {
            assertEquals(List.of(match), state.getMatches());
            assertEquals("Test Buddy",
                matchTable.getValueAt(0, 0));
        }

        assertEquals(expectedMatchCount,
            matchTable.getRowCount());
    }

    private JButton findAddButton() {
        return findComponents(view, JButton.class).stream()
            .filter(button -> {
                return "Add / Update".equals(button.getText());
            })
            .findFirst()
            .orElseThrow();
    }

    private JTable findMatchTable() {
        return findComponents(view, JTable.class).stream()
            .filter(table -> {
                return "Buddy".equals(table.getColumnName(0));
            })
            .findFirst()
            .orElseThrow();
    }

    private static <T extends Component> List<T> findComponents(
        Container container, Class<T> type) {

        final List<T> matches = new ArrayList<>();

        for (Component component : container.getComponents()) {
            if (type.isInstance(component)) {
                matches.add(type.cast(component));
            }

            if (component instanceof Container) {
                matches.addAll(findComponents(
                    (Container) component, type));
            }
        }

        return matches;
    }
}
