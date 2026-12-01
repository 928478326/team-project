package app;

import java.time.Clock;

import data_access.gateway.GeminiIcebreakerGateway;
import data_access.gateway.GeminiTimetableGateway;
import data_access.social.CardStore;
import data_access.social.DiscoveryStore;
import data_access.social.MessageStore;
import interface_adapter.SessionViewModel;
import interface_adapter.social.DiscoveryPresenter;
import interface_adapter.social.SocialController;
import use_case.direct_messages.MessageInteractor;
import use_case.discover_people.DiscoveryInteractor;
import use_case.discover_people.IcebreakerInteractor;
import use_case.import_timetable.TimetableInteractor;
import use_case.social_profile.ProfileInteractor;
import view.MainShellView;
import view.SocialSession;

/** Composes the signed-in discovery, questionnaire and inbox routes. */
final class SocialFeature {
    private SocialFeature() {
    }

    static SocialController install(MainShellView shell, SessionViewModel session, DataAccessBundle bundle,
            Clock clock) {
        final var transactions = bundle.socialTransactions();
        final var presenter = new DiscoveryPresenter();
        final SocialController social = new SocialController(() -> session.getState().getUserId(),
                new ProfileInteractor(new CardStore(transactions)),
                new DiscoveryInteractor(new DiscoveryStore(transactions), clock, presenter),
                new MessageInteractor(new MessageStore(transactions), clock),
                new TimetableInteractor(new GeminiTimetableGateway()),
                new IcebreakerInteractor(new GeminiIcebreakerGateway()));
        new SocialSession(shell, session, social, presenter);
        return social;
    }
}
