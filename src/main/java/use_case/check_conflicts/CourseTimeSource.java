package use_case.check_conflicts;

/** Read-only port for the student's confirmed weekly course times. */
public interface CourseTimeSource {
    /**
     * Reads the validated timetable text for one account.
     * @param userId active account ID
     * @return stored class times, or empty text when not entered
     */
    String loadClassTimes(String userId);
}
