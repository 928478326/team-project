package use_case.edit_class_times;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import data_access.in_memory.InMemoryClassTimesDataAccess;

class ClassTimesInteractorTest {
    private static final String OWNER = "u-herry";
    private static final String VALID = "CSC207H1F LEC0101 | MONDAY | 10:00 | 11:00 | 2026-09-01 | 2026-12-07";
    private final InMemoryClassTimesDataAccess store = new InMemoryClassTimesDataAccess();
    private final RecordingOutput output = new RecordingOutput();
    private final ClassTimesInteractor interactor = new ClassTimesInteractor(store, output);

    @Test
    void validScheduleSavesAndLoadsOnlyForOwner() {
        interactor.save(OWNER, VALID);
        assertFalse(output.failed);
        assertEquals(VALID, store.load(OWNER));
        assertEquals("", store.load("u-james"));
        interactor.load(OWNER);
        assertEquals(VALID, output.content);
    }

    @Test
    void invalidTimeDoesNotOverwriteSavedSchedule() {
        interactor.save(OWNER, VALID);
        final String invalid = VALID.replace("11:00", "09:00");
        interactor.save(OWNER, invalid);
        assertTrue(output.failed);
        assertEquals(invalid, output.content);
        assertEquals(VALID, store.load(OWNER));
    }

    @Test
    void invalidSectionOrDateIsRejected() {
        interactor.save(OWNER, VALID.replace("LEC0101", "XYZ0101"));
        assertTrue(output.failed);
        interactor.save(OWNER, VALID.replace("2026-12-07", "2026-08-01"));
        assertTrue(output.failed);
        assertEquals("", store.load(OWNER));
    }

    @Test
    void blankScheduleClearsOnlyCurrentOwner() {
        interactor.save(OWNER, VALID);
        interactor.save("u-james", VALID);
        interactor.save(OWNER, "");
        assertFalse(output.failed);
        assertEquals("", store.load(OWNER));
        assertEquals(VALID, store.load("u-james"));
    }

    @Test
    void signedOutRequestDoesNotWrite() {
        interactor.save("", VALID);
        assertEquals("", store.load(""));
    }

    private static final class RecordingOutput implements ClassTimesOutputBoundary {
        private boolean failed;
        private String content;

        @Override
        public void present(String userId, String text, String message, boolean error) {
            content = text;
            failed = error;
        }
    }
}
