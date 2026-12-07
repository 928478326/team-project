package use_case.check_conflicts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class CheckConflictsOutputDataTest {
    @Test
    void defaultConstructorDoesNotMarkCourseTimesMissing() {
        final List<String> conflicts = List.of("Class conflict");
        final List<String> limitations = List.of("End unknown");
        final CheckConflictsOutputData output = new CheckConflictsOutputData(conflicts, limitations);
        assertEquals(conflicts, output.getConflicts());
        assertEquals(limitations, output.getLimitations());
        assertFalse(output.isMissingCourseTimes());
    }

    @Test
    void explicitMissingCourseTimesArePreserved() {
        final CheckConflictsOutputData output = new CheckConflictsOutputData(List.of(), List.of(), true);
        assertTrue(output.isMissingCourseTimes());
    }
}
