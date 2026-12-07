package interface_adapter.class_times;

import java.util.Objects;

import use_case.edit_class_times.ClassTimesInputBoundary;

/** Sends timetable editing actions to the input boundary. */
public final class ClassTimesController {
    private final ClassTimesInputBoundary interactor;

    public ClassTimesController(ClassTimesInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor);
    }

    /**
     * Loads the signed-in student's saved class times.
     * @param userId active account
     */
    public void load(String userId) {
        interactor.load(userId);
    }

    /**
     * Sends the edited class times for validation and persistence.
     * @param userId active account
     * @param text edited timetable
     */
    public void save(String userId, String text) {
        interactor.save(userId, text);
    }
}
