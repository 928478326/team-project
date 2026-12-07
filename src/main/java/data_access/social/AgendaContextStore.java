package data_access.social;

import java.time.Instant;
import java.util.function.ToIntBiFunction;

import use_case.view_agenda.AgendaContextGateway;

/** Reads availability and preference evidence for a dashboard refresh. */
public final class AgendaContextStore implements AgendaContextGateway {
    private final CardStore profiles;
    private final DiscoveryStore discovery;

    public AgendaContextStore(SocialTransactions transactions) {
        profiles = new CardStore(transactions);
        discovery = new DiscoveryStore(transactions);
    }

    @Override
    public String weeklyTimes(String owner) {
        return profiles.read(owner).getAvailability().getTimes();
    }

    @Override
    public ToIntBiFunction<String, Instant> eventScorer(String owner) {
        return discovery.eventScorer(owner);
    }

}
