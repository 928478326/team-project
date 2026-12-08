package app;

import java.time.Clock;

import data_access.gateway.GeminiTimetableGateway;
import data_access.social.CardStore;
import data_access.social.MessageStore;
import interface_adapter.SessionViewModel;
import interface_adapter.recommendation_history.VisibleImpressionController;
import interface_adapter.social.DiscoveryPresenter;
import interface_adapter.social.PeopleIntentPresenter;
import interface_adapter.social.SocialController;
import use_case.direct_messages.MessageInteractor;
import use_case.discover_people.DiscoveryInteractor;
import use_case.import_timetable.TimetableInteractor;
import use_case.recommendation_history.ImpressionInputBoundary.Surface;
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
        final var introductions = BuddyDiscoveryFeature.store(bundle);
        final var discovery = new DiscoveryInteractor(introductions, clock, presenter);
        final SocialController social = new SocialController(() -> session.getState().getUserId(),
                new ProfileInteractor(new CardStore(transactions, clock)),
                discovery,
                new MessageInteractor(new MessageStore(transactions), clock),
                new TimetableInteractor(new GeminiTimetableGateway()));
        final var impressions = new RecommendationHistoryFeature(bundle, clock).impressions();
        final var recorder = new VisibleImpressionController(impressions, Surface.BUDDY);
        new SocialSession(shell, session, social, presenter, recorder,
                BuddyDiscoveryFeature.openers(() -> session.getState().getUserId(), introductions, clock),
                new PeopleIntentPresenter(session, discovery, IntentRankingFeature.create(session)));
        return social;
    }
}
