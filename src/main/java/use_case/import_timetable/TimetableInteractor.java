package use_case.import_timetable;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;

import entity.WeeklyTimes;

/** Validates upload limits and extracted slots before returning a draft to the owner. */
public final class TimetableInteractor implements TimetableInputBoundary {
    public static final int SIZE_LIMIT = 8 * 1024 * 1024;
    private static final Map<String, byte[]> HEADERS = Map.of(
            "application/pdf", "%PDF-".getBytes(StandardCharsets.US_ASCII),
            "image/jpeg", new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff},
            "image/png", new byte[] {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a});
    private final TimetableGateway gateway;

    public TimetableInteractor(TimetableGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public String preview(String mimeType, byte[] timetable) {
        final byte[] header = HEADERS.get(mimeType);
        if (header == null || timetable.length < header.length || timetable.length > SIZE_LIMIT
                || !Arrays.equals(timetable, 0, header.length, header, 0, header.length)) {
            throw new IllegalArgumentException("Choose a PDF, PNG or JPEG timetable of up to 8 MB.");
        }
        final String slots = gateway.read(mimeType, timetable).strip();
        if (slots.isEmpty()) {
            throw new IllegalArgumentException("No free blocks were recognized. You can enter times manually.");
        }
        WeeklyTimes.validate(slots);
        return slots;
    }
}
