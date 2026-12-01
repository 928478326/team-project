package use_case.browse_events;

/**
 * Narrow Data Access Interface for browsing community events (ISP).
 */
public interface BrowseEventsDataAccessInterface extends EventCatalogGateway {

    /**
     * Checks whether the specified community ID exists.
     *
     * @param communityId canonical community ID
     * @return {@code true} if valid
     */
    boolean communityExists(String communityId);
}
