package app;

import data_access.gateway.GeminiIcebreakerGateway;
import data_access.social.CardStore;
import interface_adapter.SessionViewModel;
import interface_adapter.social.IcebreakerController;
import use_case.suggest_icebreaker.IcebreakerInteractor;
import use_case.suggest_icebreaker.IntroductionOpenerInteractor;

/** Wires the question provider to the current account and offered card. */
final class IcebreakerFeature {
    private IcebreakerFeature() {
    }

    static IcebreakerController controller(SessionViewModel session, CardStore cards) {
        final var opener = new IntroductionOpenerInteractor(cards::offeredTopics,
                new IcebreakerInteractor(new GeminiIcebreakerGateway()));
        return new IcebreakerController(() -> session.getState().getUserId(), opener);
    }
}
