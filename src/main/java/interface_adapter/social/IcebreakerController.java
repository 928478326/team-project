package interface_adapter.social;

import java.util.function.Supplier;

import use_case.discover_people.IcebreakerInputBoundary;

/** Binds a deferred suggestion to the account that clicked the button. */
public final class IcebreakerController {
    private final Supplier<String> currentStudent;
    private final IcebreakerInputBoundary openers;

    public IcebreakerController(Supplier<String> currentStudent, IcebreakerInputBoundary openers) {
        this.currentStudent = currentStudent;
        this.openers = openers;
    }

    /**
     * Invokes the provider from the worker and returns the final consent check for the view.
     * @param viewer account that opened the deck
     * @param peer student on the selected card
     * @return the question reader for the display callback
     */
    public Supplier<String> prepare(String viewer, String peer) {
        requireViewer(viewer);
        final var question = openers.prepare(viewer, peer);
        return () -> {
            requireViewer(viewer);
            return question.get();
        };
    }

    private void requireViewer(String viewer) {
        if (!viewer.equals(currentStudent.get())) {
            throw new IllegalArgumentException("The signed-in student has changed.");
        }
    }
}
