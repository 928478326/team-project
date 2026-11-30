package use_case.edit_schedule;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import entity.CourseEnrollment;

/**
 * Interactor implementing schedule loading,
 * adding/updating, and deletion.
 */
public final class EditScheduleInteractor
    implements EditScheduleInputBoundary {

    private final EditScheduleDataAccessInterface dataAccess;
    private final CourseCatalogGateway catalogGateway;
    private final EditScheduleOutputBoundary outputBoundary;

    public EditScheduleInteractor(
        EditScheduleDataAccessInterface dataAccess,
        CourseCatalogGateway catalogGateway,
        EditScheduleOutputBoundary outputBoundary) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.catalogGateway = Objects.requireNonNull(catalogGateway);
        this.outputBoundary = Objects.requireNonNull(outputBoundary);
    }

    @Override
    public void execute(EditScheduleInputData inputData) {
        final String userId = inputData.getUserId();

        if (userId.isBlank()) {
            outputBoundary.prepareFailView(
                "User ID must not be blank.");
        }
        else {
            updateSchedule(inputData, userId);
        }
    }

    private void updateSchedule(EditScheduleInputData inputData, String userId) {
        final String statusMessage;

        try {
            switch (inputData.getAction()) {
                case LOAD:
                    statusMessage = "Schedule loaded.";
                    break;

                case ADD:
                    final CourseEnrollment enrollment = new CourseEnrollment(
                        userId,
                        inputData.getCourseCode(),
                        inputData.getLecSection(),
                        inputData.getTutSection());

                    dataAccess.saveEnrollment(enrollment);
                    statusMessage = "Course saved successfully.";
                    break;

                case REMOVE:
                    final String courseCode =
                        CourseEnrollment.normalizeCourseCode(
                            inputData.getCourseCode());

                    dataAccess.deleteEnrollment(userId, courseCode);
                    statusMessage = "Course removed successfully.";
                    break;

                default:
                    throw new IllegalArgumentException("Unsupported action.");
            }

            final List<CourseEnrollment> enrollments =
                dataAccess.findEnrollmentsByUser(userId);

            final List<EditScheduleOutputData.EnrollmentItem> items =
                new ArrayList<>();

            for (CourseEnrollment enrollment : enrollments) {
                final String courseTitle = catalogGateway
                    .findCourseTitle(enrollment.getCourseCode())
                    .orElse("");

                items.add(new EditScheduleOutputData.EnrollmentItem(
                    enrollment.getCourseCode(),
                    courseTitle,
                    enrollment.getLecSection(),
                    enrollment.getTutSection()));
            }

            outputBoundary.prepareSuccessView(
                new EditScheduleOutputData(items, statusMessage));

        }
        catch (IllegalArgumentException exception) {
            outputBoundary.prepareFailView(exception.getMessage());
        }
        catch (UnsupportedOperationException | IllegalStateException exception) {
            outputBoundary.prepareFailView(
                "Schedule storage is unavailable. Please try again.");
        }
    }
}
