package use_case.recommend_communities;

import java.util.List;
import java.util.Set;

import entity.Community;
import entity.MeetupFeedback.Focus;

/** Read-only inputs for one community recommendation request. */
public final class CommunityCatalog {
    private final List<Community> accessible;
    private final Set<String> interests;
    private final Focus focus;

    public CommunityCatalog(List<Community> accessible, Set<String> interests, Focus focus) {
        this.accessible = List.copyOf(accessible);
        this.interests = Set.copyOf(interests);
        this.focus = focus;
    }

    List<Community> getAccessible() {
        return accessible;
    }

    Set<String> getInterests() {
        return interests;
    }

    Focus getFocus() {
        return focus;
    }
}
