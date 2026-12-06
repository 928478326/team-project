package data_access.social;

import java.time.Instant;
import java.util.function.ToIntBiFunction;

import use_case.view_agenda.AgendaContextGateway;
import use_case.view_rateable_buddies.ViewRateableBuddiesDataAccessInterface;

/** Reads availability, preference evidence and submitted feedback for a dashboard refresh. */
public final class AgendaContextStore implements AgendaContextGateway {
    private final CardStore profiles;
    private final DiscoveryStore discovery;
    private final ViewRateableBuddiesDataAccessInterface feedback;

    public AgendaContextStore(SocialTransactions transactions, ViewRateableBuddiesDataAccessInterface feedback) {
        profiles = new CardStore(transactions);
        discovery = new DiscoveryStore(transactions);
        this.feedback = feedback;
    }

    @Override
    public String weeklyTimes(String owner) {
        return profiles.read(owner).getAvailability().getTimes();
    }

    @Override
    public ToIntBiFunction<String, Instant> eventScorer(String owner) {
        return discovery.eventScorer(owner);
    }

    @Override
    public long unanswered(String owner, Instant now) {
        return feedback.findRateableBuddies(owner, now).stream().filter(item -> !item.isAnswered()).count();
    }
}
