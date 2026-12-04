package use_case.discover_people;

import java.util.function.Supplier;

/** Generates an opening question for a reserved buddy introduction. */
public interface IcebreakerInputBoundary {
    /**
     * Selects a question using the currently eligible topics.
     * @param viewer requesting student
     * @param peer student on the offered card
     * @return a reader that rechecks the offer and its topics immediately before display
     */
    Supplier<String> prepare(String viewer, String peer);
}
