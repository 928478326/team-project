package use_case.import_timetable;

/** External timetable reader returning editable Toronto-time weekly slots. */
public interface TimetableGateway {
    /**
     * Extracts free Toronto-time intervals from the supplied timetable.
     * @param mimeType declared document format
     * @param document selected document bytes
     * @return weekly free intervals for the owner to review
     */
    String read(String mimeType, byte[] document);
}
