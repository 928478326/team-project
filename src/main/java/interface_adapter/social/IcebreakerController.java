package interface_adapter.social;

import java.util.Optional;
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
     * @return a display-time reader, empty while the current consent snapshot is busy
     */
    public Supplier<Optional<String>> prepare(String viewer, String peer) {
        requireViewer(viewer);
        final var question = openers.prepare(viewer, peer);
        return () -> readForDisplay(viewer, question);
    }

    private Optional<String> readForDisplay(String viewer, Supplier<String> question) {
        requireViewer(viewer);
        Optional<String> result;
        try {
            result = Optional.of(question.get());
        }
        catch (IcebreakerInputBoundary.OfferBusyException ex) {
            result = Optional.empty();
        }
        return result;
    }

    private void requireViewer(String viewer) {
        if (!viewer.equals(currentStudent.get())) {
            throw new IllegalArgumentException("The signed-in student has changed.");
        }
    }
}
