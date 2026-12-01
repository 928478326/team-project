package use_case.discover_people;

import java.util.List;

/** Receives the newly claimed session deck in display order. */
public interface DiscoveryOutputBoundary {
    /**
     * Presents the results of entering the application.
     * @param peers displayable photo profile IDs
     */
    void present(List<String> peers);
}
