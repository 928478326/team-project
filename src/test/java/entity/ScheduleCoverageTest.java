package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

/** Verifies boundary conditions for confirmed class times and event intervals. */
class ScheduleCoverageTest {
    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final String LECTURE = "CSC207H1F LEC0101 | TUESDAY | 10:00 | 11:00 | 2026-09-01 | 2026-12-07";
    private static final Instant BEFORE_TERM = Instant.parse("2026-08-31T14:00:00Z");
    private static final Instant CLASS_START = Instant.parse("2026-09-01T14:00:00Z");
    private static final Instant DURING_CLASS = Instant.parse("2026-09-01T14:30:00Z");

    @Test
    void rejectsZeroLengthWindow() {
        final IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> {
            new TimeWindow(CLASS_START, CLASS_START);
        });
        assertEquals("End must be after start.", error.getMessage());
    }

    @Test
    void rejectsWindowEndingBeforeItsStart() {
        assertThrows(IllegalArgumentException.class, () -> {
            new TimeWindow(CLASS_START, BEFORE_TERM);
        });
    }

    @Test
    void eventStartingBeforeTermCanOverlapFirstClass() {
        final WeeklyClassTime meeting = ClassTimes.parse(LECTURE).get(0);
        final TimeWindow event = new TimeWindow(BEFORE_TERM, DURING_CLASS);
        assertTrue(meeting.overlaps(event, TORONTO));
    }

    @Test
    void eventEndingAtFirstClassStartDoesNotOverlap() {
        final WeeklyClassTime meeting = ClassTimes.parse(LECTURE).get(0);
        final TimeWindow event = new TimeWindow(BEFORE_TERM, CLASS_START);
        assertFalse(meeting.overlaps(event, TORONTO));
    }

    @Test
    void incompleteSecondMeetingIdentifiesTheRowToFix() {
        final IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> {
            ClassTimes.parse(LECTURE + "\nCSC207H1F TUT0201 | THURSDAY | 12:00");
        });
        assertEquals("Line 2: expected six fields separated by |.", error.getMessage());
    }

    @Test
    void missingSectionIsRejectedEvenWhenOtherFieldsAreValid() {
        final String incomplete = LECTURE.replace(" LEC0101", "");
        final IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> {
            ClassTimes.parse(incomplete);
        });
        assertEquals("Invalid course, section, day, time or dates on line 1", error.getMessage());
        assertEquals("Expected course code and section.", error.getCause().getMessage());
    }
}
