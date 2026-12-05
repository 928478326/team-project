package use_case.edit_class_times;

import java.util.Objects;

import entity.ClassTimes;

/** Validates class times before replacing a user's stored timetable. */
public final class ClassTimesInteractor implements ClassTimesInputBoundary {
    private final ClassTimesDataAccessInterface dataAccess;
    private final ClassTimesOutputBoundary output;

    public ClassTimesInteractor(ClassTimesDataAccessInterface dataAccess, ClassTimesOutputBoundary output) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.output = Objects.requireNonNull(output);
    }

    @Override
    public void load(String userId) {
        if (!userId.isBlank()) {
            try {
                output.present(userId, dataAccess.load(userId), "", false);
            }
            catch (IllegalStateException exception) {
                output.present(userId, null, "Could not load your class times. Reload before saving.", true);
            }
        }
    }

    @Override
    public void save(String userId, String text) {
        if (!userId.isBlank()) {
            try {
                ClassTimes.parse(text);
                dataAccess.save(userId, text.strip());
                output.present(userId, text.strip(), "Class times saved.", false);
            }
            catch (IllegalArgumentException exception) {
                output.present(userId, text, exception.getMessage(), true);
            }
            catch (IllegalStateException exception) {
                output.present(userId, text, "Could not save your class times.", true);
            }
        }
    }
}
