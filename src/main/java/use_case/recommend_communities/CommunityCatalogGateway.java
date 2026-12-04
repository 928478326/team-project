package use_case.recommend_communities;

import java.time.Instant;

/** Read port for the accessible directory and the requesting student's matching choices. */
public interface CommunityCatalogGateway {
    /**
     * Loads the same communities the account can browse in the event feed.
     * @param actor signed-in account
     * @param asOf latest eligible survey time
     * @return available communities, declared interests and the most recent explicit focus
     */
    CommunityCatalog read(String actor, Instant asOf);
}
