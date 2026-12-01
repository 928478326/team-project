package use_case.import_timetable;

/** Previews free weekly time blocks from an explicitly selected timetable. */
public interface TimetableInputBoundary {
    /**
     * Proposes editable free time from a timetable.
     * @param mimeType declared document format
     * @param timetable selected timetable bytes
     * @return proposed weekly free intervals
     */
    String preview(String mimeType, byte[] timetable);
}
