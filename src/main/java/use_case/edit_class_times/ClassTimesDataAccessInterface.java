package use_case.edit_class_times;

/** User-scoped storage for the manually confirmed class timetable. */
public interface ClassTimesDataAccessInterface {
    /**
     * Loads the timetable for the supplied owner.
     * @param userId account ID
     * @return saved text, or empty text if no timetable exists
     */
    String load(String userId);

    /**
     * Replaces the owner's timetable atomically.
     * @param userId account ID
     * @param text validated timetable text
     */
    void save(String userId, String text);
}
