package use_case.create_event;

import java.util.Objects;

/**
 * Immutable input data for creating a community event.
 * Keeps raw strings for capacity and date-time so business validation remains inside the Interactor.
 */
public final class CreateEventInputData {

    private final String creatorId;
    private final String communityId;
    private final String title;
    private final String description;
    private final String capacityText;
    private final String startsAtLocalText;

    public CreateEventInputData(
            String creatorId,
            String communityId,
            String title,
            String description,
            String capacityText,
            String startsAtLocalText) {
        this.creatorId = Objects.toString(creatorId, "").trim();
        this.communityId = Objects.toString(communityId, "").trim();
        this.title = Objects.toString(title, "");
        this.description = Objects.toString(description, "");
        this.capacityText = Objects.toString(capacityText, "").trim();
        this.startsAtLocalText = Objects.toString(startsAtLocalText, "").trim();
    }

    public String getCreatorId() {
        return creatorId;
    }

    public String getCommunityId() {
        return communityId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getCapacityText() {
        return capacityText;
    }

    public String getStartsAtLocalText() {
        return startsAtLocalText;
    }
}
