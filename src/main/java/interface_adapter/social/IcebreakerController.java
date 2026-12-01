package interface_adapter.social;

import java.util.function.Supplier;

import use_case.suggest_icebreaker.IntroductionOpenerInputBoundary;

/** Captures the account used by an asynchronous introduction request. */
public final class IcebreakerController {
    private final Supplier<String> user;
    private final IntroductionOpenerInputBoundary openers;

    public IcebreakerController(Supplier<String> user, IntroductionOpenerInputBoundary openers) {
        this.user = user;
        this.openers = openers;
    }

    /**
     * Captures a request for the current account.
     * @param peer offered card
     * @return task for the background worker
     */
    public Supplier<String> forPeer(String peer) {
        final String actor = user.get();
        return () -> {
            checkActor(actor);
            final String result = openers.suggest(actor, peer);
            checkActor(actor);
            return result;
        };
    }

    private void checkActor(String actor) {
        if (actor.isBlank() || !actor.equals(user.get())) {
            throw new IllegalArgumentException("The signed-in student has changed.");
        }
    }
}
