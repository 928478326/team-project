package use_case.edit_class_times;

/** Boundary for maintaining confirmed course times independently of course matching. */
public interface ClassTimesInputBoundary {
    /**
     * Loads class times for the current account.
     * @param userId current account ID
     */
    void load(String userId);

    /**
     * Validates and saves a complete timetable.
     * @param userId current account ID
     * @param text edited timetable text
     */
    void save(String userId, String text);
}
